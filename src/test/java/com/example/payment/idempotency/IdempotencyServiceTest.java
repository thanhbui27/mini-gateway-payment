package com.example.payment.idempotency;

import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.common.idempotency.IdempotencyKey;
import com.example.payment.common.idempotency.IdempotencyKeyRepository;
import com.example.payment.common.idempotency.IdempotencyService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    @Mock IdempotencyKeyRepository repository;

    IdempotencyService service;

    record Dummy(String value) {
    }

    @BeforeEach
    void setUp() {
        service = new IdempotencyService(repository, new ObjectMapper());
    }

    @Test
    void firstCall_runsOperation_andPersists() {
        when(repository.findByUserIdAndIdempotencyKeyAndEndpoint(1L, "k1", "ep"))
                .thenReturn(Optional.empty());

        AtomicInteger calls = new AtomicInteger();
        var result = service.execute(1L, "k1", "ep", new Dummy("req"), Dummy.class, () -> {
            calls.incrementAndGet();
            return new Dummy("created");
        });

        assertThat(calls.get()).isEqualTo(1);
        assertThat(result.replayed()).isFalse();
        assertThat(result.value().value()).isEqualTo("created");
    }

    @Test
    void duplicateCall_returnsCachedResponse_withoutRunningOperation() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        IdempotencyKey existing = IdempotencyKey.builder()
                .userId(1L).idempotencyKey("k1").endpoint("ep")
                .requestHash(sha256(mapper.writeValueAsString(new Dummy("req"))))
                .responseBody(mapper.writeValueAsString(new Dummy("cached")))
                .statusCode(200)
                .build();
        when(repository.findByUserIdAndIdempotencyKeyAndEndpoint(1L, "k1", "ep"))
                .thenReturn(Optional.of(existing));

        AtomicInteger calls = new AtomicInteger();
        var result = service.execute(1L, "k1", "ep", new Dummy("req"), Dummy.class, () -> {
            calls.incrementAndGet();
            return new Dummy("created");
        });

        assertThat(calls.get()).isZero();
        assertThat(result.replayed()).isTrue();
        assertThat(result.value().value()).isEqualTo("cached");
    }

    @Test
    void missingKey_isRejected() {
        assertThatThrownBy(() -> service.execute(1L, null, "ep", new Dummy("r"), Dummy.class,
                () -> new Dummy("x")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.IDEMPOTENCY_KEY_REQUIRED);
    }

    @Test
    void sameKeyDifferentPayload_isConflict() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        IdempotencyKey existing = IdempotencyKey.builder()
                .userId(1L).idempotencyKey("k1").endpoint("ep")
                .requestHash(sha256(mapper.writeValueAsString(new Dummy("original"))))
                .responseBody(mapper.writeValueAsString(new Dummy("cached")))
                .statusCode(200)
                .build();
        when(repository.findByUserIdAndIdempotencyKeyAndEndpoint(1L, "k1", "ep"))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.execute(1L, "k1", "ep", new Dummy("different"),
                Dummy.class, () -> new Dummy("x")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT);
    }

    private String sha256(String value) throws Exception {
        var digest = java.security.MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
