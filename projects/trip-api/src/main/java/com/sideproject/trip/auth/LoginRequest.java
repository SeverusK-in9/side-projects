package com.sideproject.trip.auth;

import jakarta.validation.constraints.NotBlank;

/** 구글 로그인 버튼이 준 ID 토큰 */
public record LoginRequest(@NotBlank String credential) {
}
