package com.transit.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import reactor.netty.http.client.HttpClient;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Locale;
import java.util.Set;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

@Component
public class ChannelUrlPolicy {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("https");
    private final boolean allowPrivateAddresses;

    public ChannelUrlPolicy(@Value("${gateway.allow-private-upstreams:false}") boolean allowPrivateAddresses) {
        this.allowPrivateAddresses = allowPrivateAddresses;
    }

    public void validate(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            boolean localDevelopmentHttp = allowPrivateAddresses && "http".equals(scheme);
            if ((!ALLOWED_SCHEMES.contains(scheme) && !localDevelopmentHttp) || uri.getHost() == null || uri.getUserInfo() != null) {
                throw rejected();
            }
            if (allowPrivateAddresses) {
                return;
            }
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (isBlockedAddress(address)) {
                    throw rejected();
                }
            }
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw rejected();
        }
    }

    public HttpClient guardConnections(HttpClient client) {
        if (allowPrivateAddresses) return client;
        return client.resolvedAddressesSelector((config, addresses) -> {
            for (var target : addresses) {
                if (!(target instanceof InetSocketAddress socket) || socket.isUnresolved()
                        || isBlockedAddress(socket.getAddress())) throw rejected();
            }
            return addresses;
        });
    }

    static boolean isBlockedAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        byte[] raw = address.getAddress();
        if (raw.length == 4) {
            return isBlockedIpv4(raw);
        }
        if (raw.length == 16) {
            // IPv6 Unique Local Addresses (fc00::/7) are not caught by isSiteLocalAddress()
            int first = raw[0] & 0xFF;
            if ((first & 0xFE) == 0xFC) {
                return true;
            }
            // IPv4-mapped IPv6 (::ffff:a.b.c.d)
            boolean ipv4Mapped = true;
            for (int i = 0; i < 10; i++) {
                if (raw[i] != 0) {
                    ipv4Mapped = false;
                    break;
                }
            }
            if (ipv4Mapped && (raw[10] & 0xFF) == 0xFF && (raw[11] & 0xFF) == 0xFF) {
                return isBlockedIpv4(new byte[]{raw[12], raw[13], raw[14], raw[15]});
            }
        }
        return false;
    }

    private static boolean isBlockedIpv4(byte[] b) {
        int b0 = b[0] & 0xFF;
        int b1 = b[1] & 0xFF;
        int b2 = b[2] & 0xFF;
        // 0.0.0.0/8 (this network)
        if (b0 == 0) return true;
        // 10.0.0.0/8, 127.0.0.0/8
        if (b0 == 10 || b0 == 127) return true;
        // 100.64.0.0/10 (RFC 6598 CGNAT / Alibaba Cloud internal metadata & Tailscale)
        if (b0 == 100 && b1 >= 64 && b1 <= 127) return true;
        // 169.254.0.0/16 (link-local / cloud metadata)
        if (b0 == 169 && b1 == 254) return true;
        // 172.16.0.0/12
        if (b0 == 172 && b1 >= 16 && b1 <= 31) return true;
        // 192.0.0.0/24 (IETF protocol assignments) & 192.168.0.0/16
        if (b0 == 192 && ((b1 == 0 && b2 == 0) || b1 == 168)) return true;
        // 198.18.0.0/15 (benchmarking / internal)
        if (b0 == 198 && (b1 == 18 || b1 == 19)) return true;
        // 224.0.0.0/4 multicast, 240.0.0.0/4 reserved & 255.255.255.255 broadcast
        return b0 >= 224;
    }

    private static ResponseStatusException rejected() {
        return new ResponseStatusException(BAD_GATEWAY, "Upstream channel URL is not allowed");
    }
}
