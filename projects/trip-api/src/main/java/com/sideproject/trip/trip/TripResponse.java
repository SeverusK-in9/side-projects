package com.sideproject.trip.trip;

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
        boolean shared) {

    public static TripResponse from(Trip t) {
        return new TripResponse(t.getId(), t.getTitle(), t.getDest(), t.getHome(), t.getAirport(), t.getCur(),
                t.getStart(), t.getEnd(), t.getRate(), List.copyOf(t.getMembers()), t.isShared());
    }
}
