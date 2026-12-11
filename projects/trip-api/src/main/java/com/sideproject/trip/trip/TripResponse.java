package com.sideproject.trip.trip;

import com.sideproject.trip.access.TripRole;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TripResponse(
        Long id,
        String title,
        String dest,
        String home,
        String airport,
        String cur,
        LocalDate start,
        LocalDate end,
        BigDecimal rate,
        List<String> members,
        boolean shared,
        String role) { // 내 권한: owner · editor · viewer (화면이 보기 전용 여부를 정할 때 써요)

    public static TripResponse from(Trip t, TripRole role) {
        return new TripResponse(t.getId(), t.getTitle(), t.getDest(), t.getHome(), t.getAirport(), t.getCur(),
                t.getStart(), t.getEnd(), t.getRate(), List.copyOf(t.getMembers()), t.isShared(),
                role.name().toLowerCase());
    }
}
