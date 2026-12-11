package com.sideproject.trip.access;

/** 여행 일행 한 명 (공유 시트의 목록) */
public record MemberResponse(Long userId, String name, String email, String picture, String role, boolean me) {

    static MemberResponse from(TripAccess a, Long myId) {
        var u = a.getUser();
        return new MemberResponse(u.getId(), u.getName(), u.getEmail(), u.getPicture(),
                a.getRole().name().toLowerCase(), u.getId().equals(myId));
    }
}
