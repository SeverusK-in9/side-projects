package com.sideproject.trip.item;

import com.sideproject.trip.common.TripChild;
import com.sideproject.trip.trip.Trip;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 일정 한 줄 (plan_item 테이블)
 * 분류가 '투어'면 종료 시각 · 집결 장소 · 여행사 · 예약번호 · 코스를 같이 써요.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlanItem extends TripChild {

    private LocalDate itemDate;

    private LocalTime startTime;

    private LocalTime endTime;

    @Column(length = 100)
    private String title;

    @Column(length = 10)
    private String category; // 관광 · 식사 · 쇼핑 · 이동 · 투어 · 숙소 · 기타

    @Column(length = 100)
    private String meetPlace;

    @Column(length = 100)
    private String operator;

    @Column(length = 50)
    private String confirmNo;

    @Column(length = 1000)
    private String course;

    @Column(precision = 14, scale = 2)
    private BigDecimal cost; // 현지 통화 금액

    @Column(length = 1000)
    private String memo;

    /** 예약 · 상품 페이지 주소 (http/https만 저장해요) */
    @Column(length = 1000)
    private String link;

    // 구글 장소 검색으로 고른 장소면 주소 · 장소 ID · 좌표를 같이 저장해요. (지도 핀 · 동선)
    @Column(length = 300)
    private String address;

    @Column(length = 300)
    private String placeId;

    private Double lat;

    private Double lng;

    public PlanItem(Trip trip) {
        super(trip);
    }
}
