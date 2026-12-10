package com.sideproject.trip.lookup;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 경로 요청: 순서대로 이을 지점 목록 (2~12곳) */
public record RouteRequest(@NotNull @Size(min = 2, max = 12) List<@Valid @NotNull Point> points) {

    public record Point(
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng) {
    }
}
