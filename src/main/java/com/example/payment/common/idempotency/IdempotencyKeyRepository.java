package com.example.payment.common.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

    Optional<IdempotencyKey> findByUserIdAndIdempotencyKeyAndEndpoint(Long userId,
                                                                      String idempotencyKey,
                                                                      String endpoint);
}
