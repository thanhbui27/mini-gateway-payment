package com.example.payment.merchant.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CreateMerchantRequest(
        @NotBlank @Size(max = 150) String businessName,
        @URL String defaultCallbackUrl
) {
}
