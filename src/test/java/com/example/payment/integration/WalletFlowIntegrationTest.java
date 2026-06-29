package com.example.payment.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WalletFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;

    private String register(String email) throws Exception {
        String body = """
                {"email":"%s","password":"secret123","fullName":"Test User"}
                """.formatted(email);
        var result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("data").get("accessToken").asText();
    }

    @Test
    void register_login_topUp_withdraw_flow() throws Exception {
        String token = register("flow1@example.com");

        // login works
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"flow1@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        // wallet starts at zero
        mockMvc.perform(get("/api/wallets/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.availableBalance").value(0));

        // top-up 100
        mockMvc.perform(post("/api/wallets/top-up")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "topup-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":100.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"));

        // balance is now 100
        mockMvc.perform(get("/api/wallets/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.availableBalance").value(100.00));

        // withdraw 40
        mockMvc.perform(post("/api/wallets/withdraw")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "wd-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":40.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/wallets/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.availableBalance").value(60.00));
    }

    @Test
    void withdraw_insufficientBalance_isRejected() throws Exception {
        String token = register("flow2@example.com");

        mockMvc.perform(post("/api/wallets/withdraw")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "wd-x")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":50.00}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void topUp_isIdempotent_onRetry() throws Exception {
        String token = register("flow3@example.com");

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/wallets/top-up")
                            .header("Authorization", "Bearer " + token)
                            .header("Idempotency-Key", "same-key")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":25.00}"))
                    .andExpect(status().isOk());
        }

        // Despite two calls with the same key, balance only increased once.
        mockMvc.perform(get("/api/wallets/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.availableBalance").value(25.00));
    }
}
