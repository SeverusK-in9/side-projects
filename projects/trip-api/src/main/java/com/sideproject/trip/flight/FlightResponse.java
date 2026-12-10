package com.sideproject.trip.flight;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalTime;

public record FlightResponse(
        Long id, Long trip, String dir, String air, String no, String from, String to,
        LocalDate date, @JsonFormat(pattern = HM) LocalTime dep, @JsonFormat(pattern = HM) LocalTime arr, String memo) {

    // 시각은 화면(input type=time)과 같은 "09:00" 형식으로 보내요. (기본은 "09:00:00")
    static final String HM = "HH:mm";

    public static FlightResponse from(Flight f) {
        // getTrip().getId()는 LAZY 프록시에 이미 들어 있는 id라서 추가 SELECT가 없어요.
        return new FlightResponse(f.getId(), f.getTrip().getId(), f.getDirection(), f.getAirline(),
                f.getFlightNo(), f.getFromAirport(), f.getToAirport(), f.getFlightDate(),
                f.getDepartTime(), f.getArriveTime(), f.getMemo());
    }
}
