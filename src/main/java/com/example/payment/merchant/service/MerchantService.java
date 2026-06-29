package com.example.payment.merchant.service;

import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.merchant.dto.request.CreateMerchantRequest;
import com.example.payment.merchant.entity.Merchant;
import com.example.payment.merchant.repository.MerchantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MerchantService {

    private final MerchantRepository merchantRepository;

    /**
     * Creates (or returns the existing) merchant profile for a user.
     */
    @Transactional
    public Merchant createForUser(Long userId, CreateMerchantRequest request) {
        return merchantRepository.findByUserId(userId).orElseGet(() -> {
            Merchant merchant = Merchant.builder()
                    .userId(userId)
                    .businessName(request.businessName())
                    .apiKey(generateApiKey())
                    .defaultCallbackUrl(request.defaultCallbackUrl())
                    .active(true)
                    .build();
            return merchantRepository.save(merchant);
        });
    }

    @Transactional(readOnly = true)
    public Merchant getByUserId(Long userId) {
        return merchantRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MERCHANT_NOT_FOUND,
                        "Merchant profile not found. Create one first."));
    }

    @Transactional(readOnly = true)
    public Merchant getById(Long id) {
        return merchantRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.MERCHANT_NOT_FOUND, "Merchant not found"));
    }

    private String generateApiKey() {
        return "mk_" + UUID.randomUUID().toString().replace("-", "");
    }
}
