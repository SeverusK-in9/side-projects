package com.sideproject.trip.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 로그인 API
 * - POST /api/auth/google  구글 ID 토큰 → 우리 출입증 (로그인 없이 부를 수 있는 유일한 API)
 * - GET  /api/auth/me      출입증 주인 정보 (화면이 켜질 때 출입증이 아직 유효한지 확인)
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;

    @PostMapping("/google")
    public LoginResponse google(@Valid @RequestBody LoginRequest request) {
        return service.login(request.credential());
    }

    @GetMapping("/me")
    public UserResponse me() {
        return service.me();
    }
}
