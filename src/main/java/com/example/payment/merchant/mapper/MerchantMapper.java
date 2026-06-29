package com.example.payment.merchant.mapper;

import com.example.payment.merchant.dto.response.MerchantResponse;
import com.example.payment.merchant.entity.Merchant;
import org.springframework.stereotype.Component;

@Component
public class MerchantMapper {

    public MerchantResponse toResponse(Merchant merchant) {
        return MerchantResponse.builder()
                .id(merchant.getId())
                .userId(merchant.getUserId())
                .businessName(merchant.getBusinessName())
                .apiKey(merchant.getApiKey())
                .defaultCallbackUrl(merchant.getDefaultCallbackUrl())
                .active(merchant.isActive())
                .createdAt(merchant.getCreatedAt())
                .build();
    }
}
