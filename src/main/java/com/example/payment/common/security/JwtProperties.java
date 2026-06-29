package com.example.payment.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** Base64 or plain secret used for HMAC signing. Must be at least 32 bytes. */
    private String secret;

    /** Access token validity in milliseconds. */
    private long accessTokenExpiration = 3_600_000L; // 1h

    /** Refresh token validity in milliseconds. */
    private long refreshTokenExpiration = 604_800_000L; // 7d

    private String issuer = "mini-payment-gateway";
}
