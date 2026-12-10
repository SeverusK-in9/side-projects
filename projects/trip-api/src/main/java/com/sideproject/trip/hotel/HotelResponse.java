package com.sideproject.trip.hotel;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalTime;

public record HotelResponse(
        Long id, Long trip, String name, String addr, LocalDate in, @JsonFormat(pattern = HM) LocalTime cinT,
        LocalDate out, @JsonFormat(pattern = HM) LocalTime coutT, String conf, String memo,
        String placeId, Double lat, Double lng) {

    static final String HM = "HH:mm"; // 시각 형식 "15:00"

    public static HotelResponse from(Hotel h) {
        return new HotelResponse(h.getId(), h.getTrip().getId(), h.getName(), h.getAddress(),
                h.getCheckInDate(), h.getCheckInTime(), h.getCheckOutDate(), h.getCheckOutTime(),
                h.getConfirmNo(), h.getMemo(), h.getPlaceId(), h.getLat(), h.getLng());
    }
}
