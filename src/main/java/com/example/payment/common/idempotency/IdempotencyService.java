package com.example.payment.common.idempotency;

import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Generic idempotency guard for mutating endpoints.
 *
 * Flow:
 *  1. If a record exists for (user, key, endpoint) -> return the stored response.
 *     If the request body differs (hash mismatch) -> reject as a conflict.
 *  2. Otherwise execute the operation, persist the response, and return it.
 *
 * A unique DB constraint protects against two concurrent first-time requests
 * racing with the same key.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final long TTL_HOURS = 24;

    private final IdempotencyKeyRepository repository;
    private final ObjectMapper objectMapper;

    public <T> IdempotentResult<T> execute(Long userId, String key, String endpoint,
                                           Object requestBody, Class<T> responseType,
                                           Supplier<T> operation) {
        if (key == null || key.isBlank()) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_REQUIRED,
                    "Idempotency-Key header is required for this operation");
        }

        String requestHash = hash(serialize(requestBody));

        Optional<IdempotencyKey> existing =
                repository.findByUserIdAndIdempotencyKeyAndEndpoint(userId, key, endpoint);
        if (existing.isPresent()) {
            return replay(existing.get(), requestHash, responseType);
        }

        // First time we see this key: run the real operation.
        T result = operation.get();

        IdempotencyKey record = IdempotencyKey.builder()
                .userId(userId)
                .idempotencyKey(key)
                .endpoint(endpoint)
                .requestHash(requestHash)
                .responseBody(serialize(result))
                .statusCode(200)
                .expiredAt(Instant.now().plus(TTL_HOURS, ChronoUnit.HOURS))
                .build();
        try {
            repository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            // A concurrent request inserted the same key first; replay theirs.
            IdempotencyKey concurrent = repository
                    .findByUserIdAndIdempotencyKeyAndEndpoint(userId, key, endpoint)
                    .orElseThrow(() -> new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT,
                            "Idempotency conflict"));
            return replay(concurrent, requestHash, responseType);
        }
        return new IdempotentResult<>(result, false);
    }

    private <T> IdempotentResult<T> replay(IdempotencyKey record, String requestHash, Class<T> responseType) {
        if (!record.getRequestHash().equals(requestHash)) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT,
                    "Idempotency-Key already used with a different request payload");
        }
        try {
            T cached = objectMapper.readValue(record.getResponseBody(), responseType);
            return new IdempotentResult<>(cached, true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to read cached response");
        }
    }

    private String serialize(Object obj) {
        try {
            return obj == null ? "" : objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(value.hashCode());
        }
    }

    public record IdempotentResult<T>(T value, boolean replayed) {
    }
}
