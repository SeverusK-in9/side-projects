package com.sideproject.trip.trip;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 여행 추가 · 수정 요청 (필드 이름은 화면의 키 이름과 같아요)
 */
public record TripRequest(
        @NotBlank @Size(max = 100) String title,
        @Size(max = 100) String dest,
        @Size(max = 10) String home,
        @Size(max = 10) String airport,
        @NotBlank @Size(min = 3, max = 3) String cur,
        LocalDate start,
        LocalDate end,
        @Positive BigDecimal rate,
        @Size(max = 20) List<@NotBlank @Size(max = 30) String> members,
        Boolean shared) {

    /** 날짜 검사: 종료일이 시작일보다 빠르면 400 오류 (Bean Validation이 이 메서드도 호출해요) */
    @AssertTrue(message = "종료일은 시작일과 같거나 뒤여야 해요")
    public boolean isPeriodValid() {
        return start == null || end == null || !end.isBefore(start);
    }

    public void applyTo(Trip trip) {
        trip.setTitle(title.trim());
        trip.setDest(dest);
        trip.setHome(home);
        trip.setAirport(airport);
        trip.setCur(cur);
        trip.setStart(start);
        trip.setEnd(end);
        trip.setRate(rate);
        trip.replaceMembers(members == null ? List.of() : members.stream().map(String::trim).toList());
        trip.setShared(Boolean.TRUE.equals(shared)); // 값이 없으면(null) false
    }
}
