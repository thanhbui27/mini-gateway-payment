package com.example.payment.webhook.controller;

import com.example.payment.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Local test sink so merchant callbacks can be exercised without an external
 * server. Point a payment's callbackUrl to this endpoint to see deliveries.
 */
@Slf4j
@RestController
@RequestMapping("/api/webhooks/sink")
@Tag(name = "Webhook Sink", description = "Local endpoint for testing webhook callbacks")
public class WebhookSinkController {

    @PostMapping
    @Operation(summary = "Receive a webhook callback (test only)")
    public ResponseEntity<ApiResponse<String>> receive(@RequestBody(required = false) String payload) {
        log.info("Webhook sink received: {}", payload);
        return ResponseEntity.ok(ApiResponse.success("received"));
    }
}
