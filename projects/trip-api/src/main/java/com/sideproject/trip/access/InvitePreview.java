package com.sideproject.trip.access;

import com.sideproject.trip.trip.Trip;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 초대 링크를 연 사람에게 보여줄 여행 요약 (로그인 전에도 볼 수 있어요)
 * 링크를 받은 사람만 아는 정보라서 제목 · 날짜 · 공항 정도만 보여주고, 일정 내용은 참여해야 보여요.
 */
public record InvitePreview(String title, String dest, String home, String airport,
        LocalDate start, LocalDate end, String role, String ownerName, Instant expiresAt) {

    static InvitePreview of(TripInvite i, String ownerName) {
        Trip t = i.getTrip();
        return new InvitePreview(t.getTitle(), t.getDest(), t.getHome(), t.getAirport(), t.getStart(), t.getEnd(),
                i.getRole().name().toLowerCase(), ownerName, i.getExpiresAt());
    }
}
