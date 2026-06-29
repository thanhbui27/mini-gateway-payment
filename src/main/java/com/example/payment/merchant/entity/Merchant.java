package com.example.payment.merchant.entity;

import com.example.payment.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A merchant profile linked to a user with the MERCHANT role. The merchant
 * settles incoming payments into the owning user's wallet.
 */
@Entity
@Table(name = "merchants", uniqueConstraints = {
        @UniqueConstraint(name = "uk_merchant_user", columnNames = "user_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Merchant extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "business_name", nullable = false, length = 150)
    private String businessName;

    @Column(name = "api_key", nullable = false, unique = true, length = 64)
    private String apiKey;

    @Column(name = "default_callback_url", length = 500)
    private String defaultCallbackUrl;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
