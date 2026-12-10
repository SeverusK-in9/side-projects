package com.sideproject.trip.hotel;

import com.sideproject.trip.common.TripChild;
import com.sideproject.trip.trip.Trip;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 숙소 (hotel 테이블) */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Hotel extends TripChild {

    @Column(length = 100)
    private String name;

    @Column(length = 200)
    private String address;

    private LocalDate checkInDate;

    private LocalTime checkInTime;

    private LocalDate checkOutDate;

    private LocalTime checkOutTime;

    @Column(length = 50)
    private String confirmNo; // 예약번호

    @Column(length = 1000)
    private String memo;

    // 구글 장소 검색으로 고른 숙소면 장소 ID와 좌표를 같이 저장해요. (나중에 지도에 핀 찍기)
    @Column(length = 300)
    private String placeId;

    private Double lat;

    private Double lng;

    public Hotel(Trip trip) {
        super(trip);
    }
}
