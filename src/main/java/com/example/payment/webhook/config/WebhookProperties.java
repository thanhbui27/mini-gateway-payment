package com.example.payment.webhook.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.webhook")
public class WebhookProperties {

    private int maxRetries = 5;
    private long baseBackoffSeconds = 30;
}
