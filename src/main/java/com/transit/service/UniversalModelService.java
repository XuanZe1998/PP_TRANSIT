package com.transit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.transit.mapper.ChannelMapper;
import com.transit.mapper.LogMapper;
import com.transit.mapper.ModelMappingMapper;
import com.transit.mapper.UserMapper;
import com.transit.model.Channel;
import com.transit.model.Log;
import com.transit.model.ModelMapping;
import com.transit.model.ModelPriceTier;
import com.transit.model.Token;
import com.transit.model.User;
import com.transit.provider.HaoeeProtocolClient;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class UniversalModelService {
    private final ApiKeyService apiKeys;
    private final UserMapper users;
    private final ModelMappingMapper mappings;
    private final ChannelMapper channels;
    private final ProviderCredentialService credentials;
    private final HaoeeProtocolClient haoee;
    private final GatewayRateLimiter rateLimiter;
    private final GatewaySettlementService settlement;
    private final LogMapper logs;
    private final IdempotencyService idempotency;
    private final ObjectMapper objectMapper;
    private final SensitiveWordService sensitiveWords;
    @Autowired(required = false)
    private ModelPriceTierService modelPriceTierService;
    @Autowired(required = false)
    private AiApiBankPricingService aiApiBankPricingService;
    @Autowired(required = false)
    private MoneyService moneyService;

    @Value("${billing.amount-scale:10000}") private long amountScale;
    @Value("${billing.default-max-output-tokens:4096}") private int defaultMaxOutputTokens;

    public Mono<JsonNode> invoke(String authorization, String clientIp, String protocol,
                                 String defaultPath, JsonNode request, String idempotencyKey) {
        requireObjectRequest(request);
        rejectUnsupportedResponsesLifecycle(protocol, request);
        AuthContext auth = authorize(authorization, clientIp, request);
        IdempotencyService.Claim claim = idempotency.claim("API_KEY", auth.token().getId(),
                "model.invoke:" + protocol, idempotencyKey, request, false);
        if (claim.replay()) return Mono.just(claim.response());
        String traceId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        sensitiveWords.scanJson(traceId, auth.token().getOrganizationId(), auth.user().getId(),
                auth.token().getId(), auth.model(), request);
        Route route = route(auth.model(), protocol, sessionKey(request), false);
        ObjectNode payload = (ObjectNode) request.deepCopy();
        payload.put("model", route.mapping().getChannelModelName());
        int estimatedInput = estimateInput(payload);
        int estimatedOutput = estimatedOutput(payload, protocol);
        BigDecimal exchangeRate = money().usdCnyRate();
        PricingQuote reservedQuote = quote(route.mapping(), payload, estimatedInput, estimatedOutput, 0, 0);
        long reservedAmount = money().usdToCnyAmount(reservedQuote.saleAmount(), exchangeRate);
        GatewaySettlementService.Reservation reservation = settlement.reserve(auth.token(), auth.user(),
                Math.max(1, estimatedInput + estimatedOutput), reservedAmount, traceId, auth.model());
        String path = route.mapping().getEndpointPath() == null || route.mapping().getEndpointPath().isBlank()
                ? defaultPath : route.mapping().getEndpointPath();
        long started = System.currentTimeMillis();
        AtomicBoolean settlementHandled = new AtomicBoolean(false);
        return haoee.invoke(route.channel(), route.mapping().getChannelModelName(), path, HttpMethod.POST, payload)
                .publishOn(Schedulers.boundedElastic())
                .map(response -> {
                    if ("responses".equals(protocol) && "failed".equalsIgnoreCase(response.path("status").asText())) {
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, responseFailureMessage(response));
                    }
                    Usage usage = usage(response, estimatedInput);
                    PricingQuote actualQuote = quote(route.mapping(), payload, usage.input(), usage.output(), usage.cacheRead(), usage.cacheWrite());
                    long actualAmount = money().usdToCnyAmount(actualQuote.saleAmount(), exchangeRate);
                    long actualCostCny = money().usdToCnyAmount(actualQuote.costAmount(), exchangeRate);
                    try {
                        settleUsage(reservation, Math.max(1, usage.input() + usage.output()), actualAmount, actualCostCny,
                                "API usage " + auth.model() + " (" + traceId + ")");
                    } catch (RuntimeException settlementError) {
                        settlementHandled.set(true);
                        settlement.markUnknown(reservation, safe(settlementError));
                        writeLog(auth, route, usage, actualQuote, actualAmount, exchangeRate, traceId, started, "UNKNOWN", safe(settlementError));
                        idempotency.unknown(claim, settlementError, "MODEL_RESPONSE", traceId);
                        credentials.releaseUnknown(route.credentialId());
                        throw settlementError;
                    }
                    writeLog(auth, route, usage, actualQuote, actualAmount, exchangeRate, traceId, started, "SUCCESS", null);
                    idempotency.complete(claim, 200, response, "MODEL_RESPONSE", traceId);
                    credentials.recordSuccess(route.credentialId(), System.currentTimeMillis() - started);
                    return response;
                })
                .onErrorResume(error -> {
                    if (settlementHandled.get()) {
                        return Mono.error(error);
                    }
                    boolean unknown = ambiguousTimeout(error);
                    if (unknown) settlement.markUnknown(reservation, safe(error));
                    else settlement.release(reservation, safe(error));
                    writeLog(auth, route, Usage.zero(), PricingQuote.zero(route.mapping()), 0, exchangeRate, traceId, started, unknown ? "UNKNOWN" : "FAILED", safe(error));
                    if (unknown) idempotency.unknown(claim, error, "MODEL_RESPONSE", traceId);
                    else idempotency.fail(claim, error);
                    if (unknown) credentials.releaseUnknown(route.credentialId());
                    else credentials.recordFailure(route.credentialId(), error);
                    return Mono.error(error);
                });
    }

    /**
     * Streams OpenAI Responses SSE frames without rewriting their event names or data.
     * Terminal accounting is intentionally driven by response.completed/incomplete/failed,
     * not by transport completion, because a broken connection may already have incurred cost.
     */
    public Flux<ServerSentEvent<String>> streamResponses(
            String authorization, String clientIp, JsonNode request) {
        requireObjectRequest(request);
        rejectUnsupportedResponsesLifecycle("responses", request);
        AuthContext auth = authorize(authorization, clientIp, request);
        String traceId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        sensitiveWords.scanJson(traceId, auth.token().getOrganizationId(), auth.user().getId(),
                auth.token().getId(), auth.model(), request);
        Route route = route(auth.model(), "responses", sessionKey(request), false);
        ObjectNode payload = (ObjectNode) request.deepCopy();
        payload.put("model", route.mapping().getChannelModelName());
        payload.put("stream", true);
        int estimatedInput = estimateInput(payload);
        int estimatedOutput = estimatedOutput(payload, "responses");
        BigDecimal exchangeRate = money().usdCnyRate();
        PricingQuote reservedQuote = quote(route.mapping(), payload, estimatedInput, estimatedOutput, 0, 0);
        long reservedCny = money().usdToCnyAmount(reservedQuote.saleAmount(), exchangeRate);
        GatewaySettlementService.Reservation reservation = settlement.reserve(auth.token(), auth.user(),
                Math.max(1, estimatedInput + estimatedOutput), reservedCny, traceId, auth.model());
        String path = route.mapping().getEndpointPath() == null || route.mapping().getEndpointPath().isBlank()
                ? "/v1/responses" : route.mapping().getEndpointPath();
        long started = System.currentTimeMillis();
        AtomicBoolean finalized = new AtomicBoolean();
        AtomicBoolean receivedEvent = new AtomicBoolean();

        return haoee.streamEvents(route.channel(), route.mapping().getChannelModelName(), path, payload)
                .publishOn(Schedulers.boundedElastic())
                .doOnNext(event -> {
                    receivedEvent.set(true);
                    String type = responseEventType(event);
                    if ("response.completed".equals(type) || "response.incomplete".equals(type)) {
                        if (!finalized.compareAndSet(false, true)) return;
                        JsonNode eventData = responseEventData(event);
                        Usage actual = responseUsage(eventData, estimatedInput);
                        PricingQuote actualQuote = quote(route.mapping(), payload,
                                actual.input(), actual.output(), actual.cacheRead(), actual.cacheWrite());
                        long actualCny = money().usdToCnyAmount(actualQuote.saleAmount(), exchangeRate);
                        long actualCostCny = money().usdToCnyAmount(actualQuote.costAmount(), exchangeRate);
                        try {
                            settleUsage(reservation, Math.max(1, actual.input() + actual.output()),
                                    actualCny, actualCostCny, "Responses streaming API usage " + auth.model()
                                            + " (" + traceId + ")");
                            writeLog(auth, route, actual, actualQuote, actualCny, exchangeRate, traceId, started,
                                    "SUCCESS", "response.incomplete".equals(type)
                                            ? "Upstream response completed with incomplete status" : null);
                            credentials.recordSuccess(route.credentialId(), System.currentTimeMillis() - started);
                        } catch (RuntimeException settlementError) {
                            settlement.markUnknown(reservation, safe(settlementError));
                            writeLog(auth, route, actual, reservedQuote, reservedCny, exchangeRate, traceId, started,
                                    "UNKNOWN", safe(settlementError));
                            credentials.releaseUnknown(route.credentialId());
                            throw settlementError;
                        }
                    } else if ("response.failed".equals(type) && finalized.compareAndSet(false, true)) {
                        String reason = responseFailureMessage(responseEventData(event));
                        settlement.release(reservation, reason);
                        writeLog(auth, route, Usage.zero(), PricingQuote.zero(route.mapping()), 0, exchangeRate, traceId,
                                started, "FAILED", reason);
                        credentials.recordFailure(route.credentialId(), new IllegalStateException(reason));
                    }
                })
                .doOnError(error -> {
                    if (!finalized.compareAndSet(false, true)) return;
                    boolean unknown = receivedEvent.get() || ambiguousTimeout(error);
                    if (unknown) settlement.markUnknown(reservation, safe(error));
                    else settlement.release(reservation, safe(error));
                    writeLog(auth, route, Usage.zero(), unknown ? reservedQuote : PricingQuote.zero(route.mapping()),
                            unknown ? reservedCny : 0, exchangeRate,
                            traceId, started, unknown ? "UNKNOWN" : "FAILED", safe(error));
                    if (unknown) credentials.releaseUnknown(route.credentialId());
                    else credentials.recordFailure(route.credentialId(), error);
                })
                .doFinally(signal -> {
                    if (!finalized.compareAndSet(false, true)) return;
                    Schedulers.boundedElastic().schedule(() -> {
                        String reason = "Responses stream ended without a terminal event: " + signal;
                        settlement.markUnknown(reservation, reason);
                        writeLog(auth, route, Usage.zero(), reservedQuote, reservedCny, exchangeRate, traceId, started,
                                "UNKNOWN", reason);
                        credentials.releaseUnknown(route.credentialId());
                    });
                });
    }

    public Mono<JsonNode> transcribe(String authorization, String clientIp, String model,
                                     byte[] file, String fileName, String contentType,
                                     java.util.Map<String, String> fields, String idempotencyKey) {
        return multipartInvoke(authorization, clientIp, model, "audio-transcriptions", "/v1/audio/transcriptions",
                "file", file, fileName, contentType, fields, idempotencyKey);
    }

    public Mono<JsonNode> multipartInvoke(String authorization, String clientIp, String model, String protocol,
                                     String defaultPath, String partName, byte[] file, String fileName, String contentType,
                                     java.util.Map<String, String> fields, String idempotencyKey) {
        ObjectNode authBody = objectMapper.createObjectNode().put("model", model);
        authBody.put("file_name", fileName == null ? "audio.bin" : fileName);
        authBody.put("file_size", file == null ? 0 : file.length);
        authBody.put("file_sha256", sha256(file == null ? new byte[0] : file));
        AuthContext auth = authorize(authorization, clientIp, authBody);
        IdempotencyService.Claim claim = idempotency.claim("API_KEY", auth.token().getId(),
                "model.invoke:" + protocol, idempotencyKey, authBody, false);
        if (claim.replay()) return Mono.just(claim.response());
        Route route = route(model, protocol, sessionKey(authBody), false);
        int estimatedInput = Math.max(1, (file == null ? 0 : file.length) / 3);
        ObjectNode billingPayload = authBody.deepCopy();
        fields.forEach(billingPayload::put);
        BigDecimal exchangeRate = money().usdCnyRate();
        PricingQuote reservedQuote = quote(route.mapping(), billingPayload, estimatedInput, 0, 0, 0);
        long reservedAmount = money().usdToCnyAmount(reservedQuote.saleAmount(), exchangeRate);
        String traceId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        GatewaySettlementService.Reservation reservation = settlement.reserve(auth.token(), auth.user(),
                estimatedInput, reservedAmount, traceId, model);
        String path = route.mapping().getEndpointPath() == null || route.mapping().getEndpointPath().isBlank()
                ? defaultPath : route.mapping().getEndpointPath();
        long started = System.currentTimeMillis();
        AtomicBoolean settlementHandled = new AtomicBoolean(false);
        java.util.Map<String, String> upstreamFields = new java.util.HashMap<>(fields);
        upstreamFields.put("model", route.mapping().getChannelModelName());
        return haoee.multipart(route.channel(), route.mapping().getChannelModelName(), path, partName,
                        fileName, contentType, file, upstreamFields)
                .publishOn(Schedulers.boundedElastic())
                .map(response -> {
                    Usage usage = usage(response, estimatedInput);
                    PricingQuote actualQuote = quote(route.mapping(), billingPayload, usage.input(), usage.output(), usage.cacheRead(), usage.cacheWrite());
                    long actualCny = money().usdToCnyAmount(actualQuote.saleAmount(), exchangeRate);
                    long actualCostCny = money().usdToCnyAmount(actualQuote.costAmount(), exchangeRate);
                    try {
                        settleUsage(reservation, Math.max(1, usage.input() + usage.output()), actualCny, actualCostCny,
                                protocol + " " + model + " (" + traceId + ")");
                    } catch (RuntimeException settlementError) {
                        settlementHandled.set(true);
                        settlement.markUnknown(reservation, safe(settlementError));
                        writeLog(auth, route, usage, actualQuote, actualCny, exchangeRate, traceId, started, "UNKNOWN", safe(settlementError));
                        idempotency.unknown(claim, settlementError, "MODEL_RESPONSE", traceId);
                        credentials.releaseUnknown(route.credentialId());
                        throw settlementError;
                    }
                    writeLog(auth, route, usage, actualQuote, actualCny, exchangeRate, traceId, started, "SUCCESS", null);
                    idempotency.complete(claim, 200, response, "MODEL_RESPONSE", traceId);
                    credentials.recordSuccess(route.credentialId(), System.currentTimeMillis() - started);
                    return response;
                })
                .onErrorResume(error -> {
                    if (settlementHandled.get()) {
                        return Mono.error(error);
                    }
                    boolean unknown = ambiguousTimeout(error);
                    if (unknown) settlement.markUnknown(reservation, safe(error));
                    else settlement.release(reservation, safe(error));
                    if (unknown) idempotency.unknown(claim, error, "MODEL_RESPONSE", traceId);
                    else idempotency.fail(claim, error);
                    if (unknown) credentials.releaseUnknown(route.credentialId());
                    else credentials.recordFailure(route.credentialId(), error);
                    return Mono.error(error);
                });
    }

    public boolean hasHaoeeRoute(String publicModel, String protocol) {
        if (publicModel == null || publicModel.isBlank()) return false;
        return candidateMappings(publicModel, protocol).stream().anyMatch(mapping -> {
            Channel channel = channels.selectById(mapping.getChannelId());
            return isUniversalChannel(channel, protocol);
        });
    }

    public reactor.core.publisher.Flux<ServerSentEvent<String>> streamChat(
            String authorization, String clientIp, Object requestObject) {
        JsonNode request = objectMapper.valueToTree(requestObject);
        AuthContext auth = authorize(authorization, clientIp, request);
        String traceId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        sensitiveWords.scanJson(traceId, auth.token().getOrganizationId(), auth.user().getId(),
                auth.token().getId(), auth.model(), request);
        Route route = route(auth.model(), "chat-completions", sessionKey(request), false);
        ObjectNode payload = (ObjectNode) request.deepCopy();
        payload.put("model", route.mapping().getChannelModelName());
        payload.put("stream", true);
        ObjectNode streamOptions = payload.with("stream_options");
        streamOptions.put("include_usage", true);
        int estimatedInput = estimateInput(payload);
        int estimatedOutput = estimatedOutput(payload, "chat-completions");
        BigDecimal exchangeRate = money().usdCnyRate();
        PricingQuote reservedQuote = quote(route.mapping(), payload, estimatedInput, estimatedOutput, 0, 0);
        long reservedAmount = money().usdToCnyAmount(reservedQuote.saleAmount(), exchangeRate);
        GatewaySettlementService.Reservation reservation = settlement.reserve(auth.token(), auth.user(),
                estimatedInput + estimatedOutput, reservedAmount, traceId, auth.model());
        AtomicReference<Usage> observed = new AtomicReference<>(Usage.zero());
        AtomicInteger streamedBytes = new AtomicInteger();
        AtomicBoolean receivedChunk = new AtomicBoolean();
        AtomicBoolean uncertainFailure = new AtomicBoolean();
        AtomicBoolean finished = new AtomicBoolean();
        long started = System.currentTimeMillis();
        String path = route.mapping().getEndpointPath() == null || route.mapping().getEndpointPath().isBlank()
                ? "/v1/chat/completions" : route.mapping().getEndpointPath();
        return haoee.stream(route.channel(), route.mapping().getChannelModelName(), path, payload)
                .map(data -> {
                    receivedChunk.set(true);
                    if (data != null) streamedBytes.addAndGet(data.getBytes(StandardCharsets.UTF_8).length);
                    Usage parsed = streamUsage(data);
                    if (parsed.input() > 0 || parsed.output() > 0) observed.set(parsed);
                    return ServerSentEvent.builder(data).build();
                })
                .doOnError(error -> uncertainFailure.set(ambiguousTimeout(error)))
                .doFinally(signal -> Schedulers.boundedElastic().schedule(() -> {
                    if (!finished.compareAndSet(false, true)) return;
                    boolean complete = signal == reactor.core.publisher.SignalType.ON_COMPLETE;
                    if (signal == reactor.core.publisher.SignalType.ON_ERROR && !receivedChunk.get() && !uncertainFailure.get()) {
                        settlement.release(reservation, "Streaming request failed before any data was emitted");
                        writeLog(auth, route, Usage.zero(), PricingQuote.zero(route.mapping()), 0, exchangeRate,
                                traceId, started, "FAILED", "Streaming request failed before any data was emitted");
                        credentials.recordFailure(route.credentialId(), new IllegalStateException("Streaming failed before first chunk"));
                        return;
                    }
                    Usage actual = observed.get();
                    if (!complete) {
                        String reason = "Streaming request ended with signal: " + signal;
                        settlement.markUnknown(reservation, reason);
                        writeLog(auth, route, actual, PricingQuote.zero(route.mapping()), 0, exchangeRate,
                                traceId, started, "UNKNOWN", reason);
                        credentials.releaseUnknown(route.credentialId());
                        return;
                    }
                    if (actual.input() == 0 && actual.output() == 0) {
                        actual = new Usage(estimatedInput, Math.max(1, streamedBytes.get() / 3), 0, 0);
                    }
                    PricingQuote finalQuote = quote(route.mapping(), payload, actual.input(), actual.output(),
                            actual.cacheRead(), actual.cacheWrite());
                    long chargeCny = money().usdToCnyAmount(finalQuote.saleAmount(), exchangeRate);
                    long costCny = money().usdToCnyAmount(finalQuote.costAmount(), exchangeRate);
                    try {
                        settleUsage(reservation, Math.max(1, actual.input() + actual.output()), chargeCny, costCny,
                                "Streaming API usage " + auth.model() + " (" + traceId + ")");
                        writeLog(auth, route, actual, finalQuote, chargeCny, exchangeRate, traceId, started,
                                "SUCCESS", null);
                        credentials.recordSuccess(route.credentialId(), System.currentTimeMillis() - started);
                    } catch (RuntimeException settlementError) {
                        settlement.markUnknown(reservation, safe(settlementError));
                        writeLog(auth, route, actual, finalQuote, chargeCny, exchangeRate, traceId, started,
                                "UNKNOWN", safe(settlementError));
                        credentials.releaseUnknown(route.credentialId());
                    }
                }));
    }

    /** Raw SSE bridge for managed provider-native protocols (Messages, Gemini and Codex aliases). */
    public Flux<ServerSentEvent<String>> streamProtocol(String authorization, String clientIp, String protocol,
                                                         String path, JsonNode request) {
        requireObjectRequest(request);
        AuthContext auth = authorize(authorization, clientIp, request);
        String traceId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        sensitiveWords.scanJson(traceId, auth.token().getOrganizationId(), auth.user().getId(), auth.token().getId(), auth.model(), request);
        Route route = route(auth.model(), protocol, sessionKey(request), false);
        ObjectNode payload = (ObjectNode) request.deepCopy(); payload.put("model", route.mapping().getChannelModelName());
        int input = estimateInput(payload), output = estimatedOutput(payload, protocol);
        BigDecimal exchangeRate = money().usdCnyRate();
        PricingQuote quote = quote(route.mapping(), payload, input, output, 0, 0);
        long quoteCny = money().usdToCnyAmount(quote.saleAmount(), exchangeRate);
        long costCny = money().usdToCnyAmount(quote.costAmount(), exchangeRate);
        GatewaySettlementService.Reservation reservation = settlement.reserve(auth.token(), auth.user(), Math.max(1, input + output), quoteCny, traceId, auth.model());
        long started = System.currentTimeMillis();
        AtomicBoolean completed = new AtomicBoolean(false);
        return haoee.streamEvents(route.channel(), route.mapping().getChannelModelName(), path, payload)
                .doOnComplete(() -> {
                    if (completed.compareAndSet(false, true)) {
                        try {
                            settleUsage(reservation, Math.max(1, input + output), quoteCny, costCny, "Streaming " + protocol + " " + auth.model());
                            writeLog(auth, route, new Usage(input, output, 0, 0), quote, quoteCny, exchangeRate, traceId, started, "SUCCESS", null);
                            credentials.recordSuccess(route.credentialId(), System.currentTimeMillis() - started);
                        } catch (RuntimeException settlementError) {
                            settlement.markUnknown(reservation, safe(settlementError));
                            writeLog(auth, route, new Usage(input, output, 0, 0), quote, quoteCny, exchangeRate, traceId, started, "UNKNOWN", safe(settlementError));
                            credentials.releaseUnknown(route.credentialId());
                        }
                    }
                }).doOnError(error -> {
                    if (completed.compareAndSet(false, true)) {
                        boolean unknown = ambiguousTimeout(error);
                        if (unknown) settlement.markUnknown(reservation, safe(error)); else settlement.release(reservation, safe(error));
                        if (unknown) credentials.releaseUnknown(route.credentialId()); else credentials.recordFailure(route.credentialId(), error);
                    }
                });
    }

    private Usage streamUsage(String data) {
        if (data == null || data.isBlank() || "[DONE]".equals(data.trim())) return Usage.zero();
        String json = data.startsWith("data:") ? data.substring(5).trim() : data.trim();
        try { return usage(objectMapper.readTree(json), 0); }
        catch (Exception ignored) { return Usage.zero(); }
    }

    private String responseEventType(ServerSentEvent<String> event) {
        if (event != null && event.event() != null && !event.event().isBlank()) return event.event().trim();
        return responseEventData(event).path("type").asText("").trim();
    }

    private JsonNode responseEventData(ServerSentEvent<String> event) {
        if (event == null || event.data() == null || event.data().isBlank()) return objectMapper.createObjectNode();
        try { return objectMapper.readTree(event.data()); }
        catch (Exception ignored) { return objectMapper.createObjectNode(); }
    }

    private Usage responseUsage(JsonNode eventData, int estimatedInput) {
        JsonNode response = eventData.path("response");
        return usage(response.isObject() ? response : eventData, estimatedInput);
    }

    private String responseFailureMessage(JsonNode node) {
        JsonNode response = node.path("response");
        JsonNode error = response.isObject() ? response.path("error") : node.path("error");
        String message = error.path("message").asText("").trim();
        if (message.isBlank()) message = node.path("message").asText("").trim();
        return message.isBlank() ? "Upstream Responses request failed" : message;
    }

    private void requireObjectRequest(JsonNode request) {
        if (request == null || !request.isObject()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "JSON object body is required");
        }
    }

    private void rejectUnsupportedResponsesLifecycle(String protocol, JsonNode request) {
        if ("responses".equals(protocol) && request.path("background").asBoolean(false)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "background Responses are not supported; use a synchronous or streaming request");
        }
    }

    public long estimateAmount(ModelMapping mapping, JsonNode request) {
        return quote(mapping, request, estimateInput(request), estimatedOutput(request,
                Objects.toString(mapping.getProtocols(), "tasks")), 0, 0).saleAmount();
    }

    public PricingQuote estimateQuote(ModelMapping mapping, JsonNode request) {
        return quote(mapping, request, estimateInput(request), estimatedOutput(request,
                Objects.toString(mapping.getProtocols(), "tasks")), 0, 0);
    }

    public AuthContext authorize(String authorization, String clientIp, JsonNode request) {
        String secret = bearer(authorization);
        Token token = apiKeys.findBySecret(secret);
        if (token == null || !token.isEnabled()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid API Key");
        if (token.getExpiredAt() != null && token.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "API Key expired");
        }
        String model = request == null ? "" : request.path("model").asText("").trim();
        if (model.isBlank() || !model.matches("[A-Za-z0-9._:/-]{1,160}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "model is required");
        }
        if (!apiKeys.modelAllowed(token, model)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Model is not allowed for this API Key");
        }
        User user = users.selectById(token.getUserId());
        if (user == null || !"ACTIVE".equalsIgnoreCase(Objects.toString(user.getStatus(), "ACTIVE"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "API Key owner is unavailable");
        }
        rateLimiter.checkToken(token);
        return new AuthContext(token, user, model);
    }

    public Route route(String publicModel, String protocol) {
        return route(publicModel, protocol, null);
    }

    public Route route(String publicModel, String protocol, String sessionId) {
        return route(publicModel, protocol, sessionId, false);
    }

    public Route route(String publicModel, String protocol, String sessionId, boolean requireReliableCost) {
        List<ModelMapping> candidates = candidateMappings(publicModel, protocol);
        for (ModelMapping mapping : candidates) {
            Channel channel = channels.selectById(mapping.getChannelId());
            if (!isUniversalChannel(channel, protocol)) continue;
            ProviderCredentialService.SelectedCredential selected = null;
            try {
                selected = credentials.select(channel, publicModel, sessionId, requireReliableCost);
                // Keep constructor-level unit tests and older credential adapters compatible while
                // all production implementations use the richer selector above.
                if (selected == null && !requireReliableCost) selected = credentials.select(channel);
                channel.setApiKey(selected.secret());
                channel.setAuthContext(selected.authContext());
                channel.setSelectedCredentialId(selected.id());
                rateLimiter.checkChannel(channel);
                return new Route(mapping, channel, selected.id());
            } catch (ResponseStatusException unavailable) {
                if (selected != null) credentials.releaseUnknown(selected.id());
                if (unavailable.getStatusCode().value() != 503 && unavailable.getStatusCode().value() != 429) throw unavailable;
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "No compatible Haoee route, AiAPIBank route or managed OAuth route for model: " + publicModel);
    }

    private List<ModelMapping> candidateMappings(String publicModel, String protocol) {
        return mappings.selectList(new LambdaQueryWrapper<ModelMapping>()
                        .eq(ModelMapping::getPublicModelName, publicModel)
                        .eq(ModelMapping::isEnabled, true)
                        .eq(ModelMapping::isBillingEnabled, true)
                        .orderByDesc(ModelMapping::getPriority))
                .stream().filter(PublicPricingPolicy::hasRequiredSale)
                .filter(mapping -> supports(mapping, protocol)).toList();
    }

    private boolean isUniversalChannel(Channel channel, String protocol) {
        if (channel == null || !channel.isEnabled()) return false;
        String health = Objects.toString(channel.getHealthStatus(), "UNTESTED").toUpperCase(Locale.ROOT);
        boolean healthy = List.of("HEALTHY", "DEGRADED").contains(health)
                || ("COOLDOWN".equals(health) && channel.getCooldownUntil() != null
                && channel.getCooldownUntil().isBefore(LocalDateTime.now()));
        return healthy && (("new-api".equalsIgnoreCase(channel.getSourceCode())
                && "images".equalsIgnoreCase(protocol))
                || channel.isManaged()
                || "haoee".equalsIgnoreCase(channel.getType())
                || "haoee-openai".equalsIgnoreCase(channel.getType())
                || "aiapibank".equalsIgnoreCase(channel.getSourceCode())
                || "sub2api".equalsIgnoreCase(channel.getSourceCode()));
    }

    private boolean supports(ModelMapping mapping, String protocol) {
        String configured = Objects.toString(mapping.getProtocols(), "chat-completions").toLowerCase(Locale.ROOT);
        return configured.lines().flatMap(line -> java.util.Arrays.stream(line.split(",")))
                .map(String::trim).anyMatch(protocol::equalsIgnoreCase);
    }

    private Usage usage(JsonNode response, int estimatedInput) {
        JsonNode usage = response.path("usage");
        int output = integer(usage, "completion_tokens", integer(usage, "output_tokens", 0));
        int cacheRead = integer(usage.path("prompt_tokens_details"), "cached_tokens",
                integer(usage.path("input_tokens_details"), "cached_tokens",
                        integer(usage, "cache_read_input_tokens", 0)));
        int cacheWrite = integer(usage, "cache_creation_input_tokens", 0);
        int input = integer(usage, "prompt_tokens", integer(usage, "input_tokens", estimatedInput));
        return new Usage(Math.max(0, input), Math.max(0, output), Math.max(0, cacheRead), Math.max(0, cacheWrite));
    }

    private int integer(JsonNode node, String field, int fallback) {
        JsonNode value = node.path(field);
        return value.isIntegralNumber() ? value.asInt() : fallback;
    }

    private int estimateInput(JsonNode payload) {
        return Math.max(1, payload.toString().getBytes(StandardCharsets.UTF_8).length / 3);
    }

    private int estimatedOutput(JsonNode payload, String protocol) {
        if (List.of("embeddings", "reranks").contains(protocol)) return 0;
        int configured = payload.path("max_output_tokens").asInt(payload.path("max_tokens").asInt(defaultMaxOutputTokens));
        return Math.max(1, Math.min(131_072, configured));
    }

    private PricingQuote quote(ModelMapping mapping, JsonNode request, int input, int output, int cacheRead, int cacheWrite) {
        String unit = Objects.toString(mapping.getPricingUnit(), "TOKEN").toUpperCase(Locale.ROOT);
        if ("FREE_PREVIEW".equalsIgnoreCase(mapping.getBillingMode())) {
            return new PricingQuote(unit, billableQuantity(unit, request), BigDecimal.ZERO, BigDecimal.ZERO, 0, 0);
        }
        if (!mapping.isBillingEnabled()) return PricingQuote.zero(mapping);
        if (!"TOKEN".equals(unit)) {
            BigDecimal quantity = billableQuantity(unit, request);
            BigDecimal salePrice = nonNegative(mapping.getSaleUnitPrice());
            BigDecimal costPrice = nonNegative(mapping.getCostUnitPrice());
            if ("IMAGE".equals(unit) && aiApiBankPricingService != null) {
                AiApiBankPricingService.UnitQuote variant = aiApiBankPricingService.imageQuote(mapping, request);
                if (variant != null) {
                    salePrice = variant.salePrice();
                    costPrice = variant.sourcePrice();
                }
            }
            return new PricingQuote(unit, quantity, salePrice, costPrice,
                    scaled(salePrice.multiply(quantity)), scaled(costPrice.multiply(quantity)));
        }
        ModelPriceTier tier = modelPriceTierService == null ? null : modelPriceTierService.select(mapping, input, request.path("service_tier").asText("base"));
        if (tier != null && aiApiBankPricingService != null) tier = aiApiBankPricingService.applyActivePeak(mapping, tier);
        int uncached = Math.max(0, input - cacheRead - cacheWrite);
        BigDecimal saleInput = tier == null ? nonNegative(mapping.getInputPricePerMillion()) : nonNegative(tier.getSaleInputPrice());
        BigDecimal saleOutput = tier == null ? nonNegative(mapping.getOutputPricePerMillion()) : nonNegative(tier.getSaleOutputPrice());
        BigDecimal saleRead = tier == null ? nonNegative(mapping.getCachedPricePerMillion()) : nonNegative(tier.getSaleCacheReadPrice());
        BigDecimal saleWrite = tier == null ? BigDecimal.ZERO : cacheWriteSalePrice(tier, request);
        BigDecimal salePerRequest = tier == null ? BigDecimal.ZERO : nonNegative(tier.getSalePerRequestPrice());
        BigDecimal costInput = tier == null ? nonNegative(mapping.getInputCostPerMillion()) : nonNegative(tier.getCostInputPrice());
        BigDecimal costOutput = tier == null ? nonNegative(mapping.getOutputCostPerMillion()) : nonNegative(tier.getCostOutputPrice());
        BigDecimal costRead = tier == null ? nonNegative(mapping.getCachedCostPerMillion()) : nonNegative(tier.getCostCacheReadPrice());
        BigDecimal costWrite = tier == null ? BigDecimal.ZERO : cacheWriteCostPrice(tier, request);
        BigDecimal costPerRequest = tier == null ? BigDecimal.ZERO : nonNegative(tier.getCostPerRequestPrice());
        BigDecimal sale = saleInput.multiply(BigDecimal.valueOf(uncached))
                .add(saleOutput.multiply(BigDecimal.valueOf(output)))
                .add(saleRead.multiply(BigDecimal.valueOf(cacheRead)))
                .add(saleWrite.multiply(BigDecimal.valueOf(cacheWrite)))
                .add(salePerRequest);
        BigDecimal cost = costInput.multiply(BigDecimal.valueOf(uncached))
                .add(costOutput.multiply(BigDecimal.valueOf(output)))
                .add(costRead.multiply(BigDecimal.valueOf(cacheRead)))
                .add(costWrite.multiply(BigDecimal.valueOf(cacheWrite)))
                .add(costPerRequest);
        return new PricingQuote(unit, BigDecimal.valueOf(Math.max(0, input + output)), BigDecimal.ZERO, BigDecimal.ZERO,
                scaled(sale.divide(BigDecimal.valueOf(1_000_000), 18, RoundingMode.HALF_UP)),
                scaled(cost.divide(BigDecimal.valueOf(1_000_000), 18, RoundingMode.HALF_UP)));
    }

    private BigDecimal billableQuantity(String unit, JsonNode request) {
        JsonNode body = request == null ? objectMapper.createObjectNode() : request;
        return switch (unit) {
            case "SECOND" -> requiredPositive(body, "duration", "duration_seconds");
            case "IMAGE" -> BigDecimal.valueOf(Math.max(1, body.path("n").asInt(1)));
            case "MINUTE" -> requiredPositive(body, "duration_seconds", "duration")
                    .divide(BigDecimal.valueOf(60), 6, RoundingMode.CEILING);
            case "CHARACTER" -> {
                String text = body.path("input").asText(body.path("text").asText(body.path("prompt").asText("")));
                int characters = text.codePointCount(0, text.length());
                if (characters <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Billable text is required");
                yield BigDecimal.valueOf(characters).divide(BigDecimal.valueOf(1_000), 6, RoundingMode.CEILING);
            }
            case "TASK" -> BigDecimal.ONE;
            default -> BigDecimal.ZERO;
        };
    }

    private BigDecimal cacheWriteSalePrice(ModelPriceTier tier, JsonNode request) {
        if (hasOneHourCacheTtl(request) && nonNegative(tier.getSaleCacheWrite1hPrice()).signum() > 0) {
            return nonNegative(tier.getSaleCacheWrite1hPrice());
        }
        return nonNegative(tier.getSaleCacheWritePrice());
    }

    private BigDecimal cacheWriteCostPrice(ModelPriceTier tier, JsonNode request) {
        if (hasOneHourCacheTtl(request) && nonNegative(tier.getCostCacheWrite1hPrice()).signum() > 0) {
            return nonNegative(tier.getCostCacheWrite1hPrice());
        }
        return nonNegative(tier.getCostCacheWritePrice());
    }

    /** Accept the cache TTL spellings used by OpenAI and Anthropic clients. */
    private boolean hasOneHourCacheTtl(JsonNode node) {
        if (node == null || node.isNull()) return false;
        if (node.isObject()) {
            var fields = node.fields();
            while (fields.hasNext()) {
                var entry = fields.next();
                String name = entry.getKey().toLowerCase(Locale.ROOT);
                JsonNode value = entry.getValue();
                if (name.contains("ttl") && ("1h".equalsIgnoreCase(value.asText())
                        || "3600".equals(value.asText()) || "3600s".equalsIgnoreCase(value.asText()))) return true;
                if (hasOneHourCacheTtl(value)) return true;
            }
        } else if (node.isArray()) {
            for (JsonNode child : node) if (hasOneHourCacheTtl(child)) return true;
        }
        return false;
    }

    private BigDecimal requiredPositive(JsonNode body, String primary, String fallback) {
        JsonNode value = body.path(primary);
        if (!value.isNumber() && fallback != null) value = body.path(fallback);
        BigDecimal quantity = value.isNumber() ? value.decimalValue() : BigDecimal.ZERO;
        if (quantity.signum() <= 0 || quantity.compareTo(BigDecimal.valueOf(86_400)) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, primary + " must be a positive number");
        }
        return quantity.setScale(6, RoundingMode.CEILING);
    }

    private long scaled(BigDecimal usd) {
        return nonNegative(usd).multiply(BigDecimal.valueOf(amountScale)).setScale(0, RoundingMode.CEILING).longValueExact();
    }

    private BigDecimal nonNegative(BigDecimal value) {
        return value == null || value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    private void settleUsage(GatewaySettlementService.Reservation reservation, int actualTokens,
                             long actualAmountCny, long actualCostCny, String remark) {
        if (actualCostCny > 0) {
            settlement.settle(reservation, actualTokens, actualAmountCny, actualCostCny, remark);
        } else {
            settlement.settle(reservation, actualTokens, actualAmountCny, remark);
        }
    }

    private MoneyService money() {
        return moneyService == null ? new MoneyService(new BigDecimal("6.76693506")) : moneyService;
    }

    private void writeLog(AuthContext auth, Route route, Usage usage, PricingQuote quote,
                          long settlementAmountCny, BigDecimal exchangeRate, String traceId,
                          long started, String status, String error) {
        Log row = Log.builder().organizationId(auth.token().getOrganizationId()).userId(auth.user().getId())
                .tokenId(auth.token().getId()).tokenKey(apiKeys.keyPreview(auth.token())).model(auth.model())
                .channelId(route.channel().getId()).credentialId(route.credentialId())
                .sourceCode(route.channel().getSourceCode()).promptTokens(usage.input())
                .completionTokens(usage.output()).cacheReadTokens(usage.cacheRead())
                .cacheWriteTokens(usage.cacheWrite()).cachedTokens(usage.cacheRead() + usage.cacheWrite())
                .cacheMissTokens(Math.max(0, usage.input() - usage.cacheRead()))
                .totalTokens(usage.input() + usage.output()).cost(quote.saleAmount()).saleAmount(quote.saleAmount())
                .costAmount(quote.costAmount()).totalAmount(quote.saleAmount())
                .grossProfit(quote.saleAmount() - quote.costAmount()).billingUnit(quote.unit())
                .billableQuantity(quote.quantity()).unitSalePrice(quote.saleUnitPrice()).unitCostPrice(quote.costUnitPrice())
                .modelCurrency("USD").modelAmountScale(amountScale)
                .settlementAmount(settlementAmountCny).settlementCurrency("CNY").exchangeRate(exchangeRate)
                .status(status)
                .traceId(traceId).latencyMs(System.currentTimeMillis() - started).errorMessage(error)
                .createdAt(LocalDateTime.now()).build();
        logs.insert(row);
    }

    private String bearer(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authorization must use Bearer authentication");
        }
        String value = authorization.substring(7).trim();
        if (value.isBlank() || value.length() > 255) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid API Key");
        return value;
    }

    private String sessionKey(JsonNode request) {
        if (request == null) return null;
        String previous = request.path("previous_response_id").asText("").trim();
        if (!previous.isBlank()) return previous.substring(0, Math.min(256, previous.length()));
        String session = request.path("session_id").asText("").trim();
        return session.isBlank() ? null : session.substring(0, Math.min(256, session.length()));
    }

    private String safe(Throwable error) {
        String value = error == null ? "Unknown error" : Objects.toString(error.getMessage(), error.getClass().getSimpleName());
        return value.substring(0, Math.min(500, value.length()));
    }

    public boolean ambiguousTimeout(Throwable error) {
        Throwable cursor = error;
        while (cursor != null) {
            if (cursor instanceof java.util.concurrent.TimeoutException
                    || cursor instanceof java.net.SocketTimeoutException
                    || cursor.getClass().getSimpleName().contains("ReadTimeout")) return true;
            cursor = cursor.getCause();
        }
        return false;
    }

    private String sha256(byte[] value) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public record AuthContext(Token token, User user, String model) {}
    public record Route(ModelMapping mapping, Channel channel, Long credentialId) {}
    public record PricingQuote(String unit, BigDecimal quantity, BigDecimal saleUnitPrice,
                               BigDecimal costUnitPrice, long saleAmount, long costAmount) {
        static PricingQuote zero(ModelMapping mapping) {
            return new PricingQuote(Objects.toString(mapping == null ? null : mapping.getPricingUnit(), "TOKEN"),
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0);
        }
    }
    private record Usage(int input, int output, int cacheRead, int cacheWrite) {
        static Usage zero() { return new Usage(0, 0, 0, 0); }
    }
}
