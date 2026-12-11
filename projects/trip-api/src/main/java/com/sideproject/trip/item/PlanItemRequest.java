package com.sideproject.trip.item;

import com.sideproject.trip.common.TripChildForm;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** 일정 추가 · 수정 요청 */
public record PlanItemRequest(
        LocalDate date,
        LocalTime time,
        LocalTime endT,
        @Size(max = 100) String title,
        @Size(max = 10) String cat,
        @Size(max = 100) String meet,
        @Size(max = 100) String op,
        @Size(max = 50) String conf,
        @Size(max = 1000) String course,
        @PositiveOrZero BigDecimal cost,
        @Size(max = 1000) String memo,
        // javascript: 같은 주소로 위험한 링크를 만들 수 없게 http(s)만 받아요.
        @Size(max = 1000) @Pattern(regexp = "^https?://\\S+$", message = "링크는 http:// 또는 https://로 시작해야 해요")
        String link,
        @Size(max = 300) String addr,
        @Size(max = 300) String placeId,
        Double lat,
        Double lng) implements TripChildForm<PlanItem> {

    @Override
    public void applyTo(PlanItem i) {
        i.setItemDate(date);
        i.setStartTime(time);
        i.setEndTime(endT);
        i.setTitle(title);
        i.setCategory(cat);
        i.setMeetPlace(meet);
        i.setOperator(op);
        i.setConfirmNo(conf);
        i.setCourse(course);
        i.setCost(cost);
        i.setMemo(memo);
        i.setLink(link == null ? null : link.trim());
        i.setAddress(addr);
        i.setPlaceId(placeId);
        i.setLat(lat);
        i.setLng(lng);
    }
}
