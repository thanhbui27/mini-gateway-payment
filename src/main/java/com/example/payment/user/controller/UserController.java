package com.example.payment.user.controller;

import com.example.payment.common.response.ApiResponse;
import com.example.payment.common.security.SecurityUtils;
import com.example.payment.user.dto.response.UserResponse;
import com.example.payment.user.mapper.UserMapper;
import com.example.payment.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "Current user profile")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user")
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        var user = userService.getById(SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success(userMapper.toResponse(user)));
    }
}
