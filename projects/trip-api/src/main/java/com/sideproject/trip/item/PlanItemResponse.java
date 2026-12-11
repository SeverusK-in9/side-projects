package com.sideproject.trip.item;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record PlanItemResponse(
        Long id, Long trip, LocalDate date, @JsonFormat(pattern = HM) LocalTime time,
        @JsonFormat(pattern = HM) LocalTime endT, String title, String cat,
        String meet, String op, String conf, String course, BigDecimal cost, String memo,
        String link, String addr, String placeId, Double lat, Double lng) {

    static final String HM = "HH:mm"; // 시각 형식 "08:00"

    public static PlanItemResponse from(PlanItem i) {
        return new PlanItemResponse(i.getId(), i.getTrip().getId(), i.getItemDate(), i.getStartTime(),
                i.getEndTime(), i.getTitle(), i.getCategory(), i.getMeetPlace(), i.getOperator(),
                i.getConfirmNo(), i.getCourse(), i.getCost(), i.getMemo(),
                i.getLink(), i.getAddress(), i.getPlaceId(), i.getLat(), i.getLng());
    }
}
