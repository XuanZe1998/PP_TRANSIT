package com.transit.service;

import com.transit.mapper.ChannelMapper;
import com.transit.mapper.ProviderCredentialMapper;
import com.transit.model.Channel;
import com.transit.model.ProviderCredential;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ProviderCredentialRetirementIntegrationTests {
    @Autowired ProviderCredentialService credentials;
    @Autowired ProviderCredentialMapper credentialMapper;
    @Autowired ChannelMapper channelMapper;
    @Autowired ChannelSecretService secrets;

    @Test
    void historicalSubscriptionAccountsCannotBeListedOrRoutedAlongsideChannelKeys() {
        Channel channel = Channel.builder().name("credential retirement test").type("openai-compatible")
                .baseUrl("https://api.example.com").apiKey("").build();
        channelMapper.insert(channel);
        ProviderCredential retired = ProviderCredential.builder().channelId(channel.getId()).name("old account")
                .authType("OAUTH").enabled(true).priority(99).build();
        credentialMapper.insert(retired);
        assertThat(credentials.hasAvailable(channel)).isFalse();
        assertThatThrownBy(() -> credentials.select(channel, retired.getId())).isInstanceOf(ResponseStatusException.class);

        ProviderCredential key = ProviderCredential.builder().channelId(channel.getId()).name("channel key")
                .secret(secrets.encrypt("test-channel-key")).costReliable(true).build();
        credentialMapper.insert(key);
        assertThat(credentials.hasAvailable(channel)).isTrue();
        assertThat(credentials.list(channel.getId())).extracting(ProviderCredential::getId).containsExactly(key.getId());
        assertThat(credentials.select(channel).id()).isEqualTo(key.getId());
        assertThat(credentials.select(channel, "test-model", null, true).id()).isEqualTo(key.getId());
    }
}
