package com.transit.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChannelUrlPolicyTests {

    @Test
    void productionPolicyRejectsPlainHttpAndLoopback() {
        ChannelUrlPolicy policy = new ChannelUrlPolicy(false);
        assertThrows(ResponseStatusException.class, () -> policy.validate("http://example.com"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://127.0.0.1"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://100.64.0.1"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://100.100.100.200"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://169.254.169.254"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://[fd00::1]"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://[::ffff:127.0.0.1]"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://0.0.0.0"));
        assertThrows(ResponseStatusException.class, () -> policy.validate("https://198.18.0.1"));
    }

    @Test
    void connectionGuardRejectsResolvedPrivateDestination() {
        var client = new ChannelUrlPolicy(false).guardConnections(reactor.netty.http.client.HttpClient.create());
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> client.get().uri(java.net.URI.create("http://127.0.0.1:18080/"))
                .response().block(java.time.Duration.ofSeconds(5)))
                .hasMessageContaining("Upstream channel URL is not allowed");
    }

    @Test
    void explicitPrivateDevelopmentModeAllowsLocalHttpMock() {
        ChannelUrlPolicy policy = new ChannelUrlPolicy(true);
        assertDoesNotThrow(() -> policy.validate("http://127.0.0.1:8099"));
    }
}
