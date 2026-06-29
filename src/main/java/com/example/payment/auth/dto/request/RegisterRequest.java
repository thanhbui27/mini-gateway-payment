package com.example.payment.auth.dto.request;

import com.example.payment.user.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, max = 100) String password,
        @NotBlank @Size(max = 150) String fullName,
        // Optional. Defaults to USER. ADMIN cannot be self-registered.
        Role role
) {
}
