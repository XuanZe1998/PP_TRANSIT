package com.transit.provider;

import com.transit.dto.ChatRequest;
import com.transit.dto.ChatResponse;
import com.transit.model.Channel;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProviderGateway {
    boolean supports(String providerType);

    Mono<ChatResponse> chatCompletions(Channel channel, ChatRequest request, String publicModel, String providerModel);

    default boolean supportsNativeStream(Channel channel) {
        return false;
    }

    default Flux<String> chatCompletionsStream(Channel channel, ChatRequest request, String publicModel, String providerModel) {
        return Flux.error(new UnsupportedOperationException("Native streaming is not supported for this provider"));
    }
}
