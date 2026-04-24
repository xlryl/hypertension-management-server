package com.company.hypertension.auth.controller;

import com.company.hypertension.auth.dto.AuthResponse;
import com.company.hypertension.auth.dto.LoginRequest;
import com.company.hypertension.auth.dto.PublicKeyResponse;
import com.company.hypertension.auth.dto.RegisterRequest;
import com.company.hypertension.auth.dto.UserInfoResponse;
import com.company.hypertension.auth.service.AuthService;
import com.company.hypertension.common.ApiResponse;
import com.company.hypertension.security.PacketCryptoService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final PacketCryptoService packetCryptoService;

    public AuthController(AuthService authService, PacketCryptoService packetCryptoService) {
        this.authService = authService;
        this.packetCryptoService = packetCryptoService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @GetMapping("/packet-public-key")
    public ApiResponse<PublicKeyResponse> packetPublicKey() {
        return ApiResponse.success(new PublicKeyResponse(packetCryptoService.getPublicKeyPem(), "RSA-OAEP-2048"));
    }

    @GetMapping("/me")
    public ApiResponse<UserInfoResponse> me(Authentication authentication) {
        Long userId = Long.valueOf(String.valueOf(authentication.getPrincipal()));
        return ApiResponse.success(authService.me(userId));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.success("success", null);
    }
}
