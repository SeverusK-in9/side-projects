package com.sideproject.trip.flight;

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

/** 항공편 (flight 테이블). id · trip_id · created_at은 TripChild에서 물려받아요. */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Flight extends TripChild {

    @Column(length = 10)
    private String direction; // 가는 편 / 오는 편 / 기타

    @Column(length = 50)
    private String airline;

    @Column(length = 20)
    private String flightNo;

    @Column(length = 10)
    private String fromAirport;

    @Column(length = 10)
    private String toAirport;

    private LocalDate flightDate;

    private LocalTime departTime;

    private LocalTime arriveTime;

    @Column(length = 1000)
    private String memo;

    public Flight(Trip trip) {
        super(trip);
    }
}
