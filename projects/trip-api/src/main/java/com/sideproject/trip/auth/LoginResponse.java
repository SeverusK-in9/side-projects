package com.sideproject.trip.auth;

/** 로그인 결과: 출입증과 사용자 정보 */
public record LoginResponse(String token, UserResponse user) {
}
