package com.sideproject.trip.access;

import java.time.Instant;

/** 주인이 보는 초대 링크 (code로 화면이 /invite/{code} 주소를 만들어요) */
public record InviteResponse(String code, String role, Instant expiresAt) {

    static InviteResponse from(TripInvite i) {
        return new InviteResponse(i.getCode(), i.getRole().name().toLowerCase(), i.getExpiresAt());
    }
}
