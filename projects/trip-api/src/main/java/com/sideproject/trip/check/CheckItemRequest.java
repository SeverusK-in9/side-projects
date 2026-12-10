package com.sideproject.trip.check;

import com.sideproject.trip.common.TripChildForm;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 준비물 추가 · 수정 요청 */
public record CheckItemRequest(
        @NotBlank @Size(max = 100) String text,
        Boolean done) implements TripChildForm<CheckItem> {

    @Override
    public void applyTo(CheckItem c) {
        c.setText(text.trim());
        c.setDone(Boolean.TRUE.equals(done)); // 값이 없으면(null) false
    }
}
