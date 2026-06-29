package com.example.payment.auth.service;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.service.AuditService;
import com.example.payment.auth.dto.request.LoginRequest;
import com.example.payment.auth.dto.request.RefreshTokenRequest;
import com.example.payment.auth.dto.request.RegisterRequest;
import com.example.payment.auth.dto.response.AuthResponse;
import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.common.security.JwtService;
import com.example.payment.user.entity.Role;
import com.example.payment.user.entity.User;
import com.example.payment.user.repository.UserRepository;
import com.example.payment.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final WalletService walletService;
    private final AuditService auditService;

    /**
     * Registers a new user, creates their default wallet, and returns tokens.
     * ADMIN role cannot be self-assigned through registration.
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS, "Email already registered");
        }

        Role role = (request.role() == null || request.role() == Role.ADMIN)
                ? Role.USER
                : request.role();

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(role)
                .enabled(true)
                .build();
        user = userRepository.save(user);

        // Every user owns exactly one default wallet from the moment they register.
        walletService.createDefaultWallet(user.getId());

        auditService.log(user.getId(), AuditAction.REGISTER, "USER", String.valueOf(user.getId()),
                "email=" + user.getEmail());

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
        }
        if (!user.isEnabled()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Account disabled");
        }

        auditService.log(user.getId(), AuditAction.LOGIN, "USER", String.valueOf(user.getId()), null);
        return buildAuthResponse(user);
    }

    /**
     * Issues a fresh access token from a valid refresh token.
     */
    public AuthResponse refresh(RefreshTokenRequest request) {
        String token = request.refreshToken();
        if (!jwtService.isValid(token) || !"refresh".equals(jwtService.extractTokenType(token))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN, "Invalid refresh token");
        }
        Long userId = jwtService.extractUserId(token);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, "User not found"));
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String access = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        String refresh = jwtService.generateRefreshToken(user.getId(), user.getEmail(), user.getRole().name());
        return AuthResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpiration() / 1000)
                .userId(user.getId())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }
}
