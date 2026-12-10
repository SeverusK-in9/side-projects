package com.sideproject.trip.flight;

import com.sideproject.trip.common.TripChildForm;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 항공편 추가 · 수정 요청
 * 필드 이름은 화면의 키(dir, no, from ...)와 같고, 엔티티에는 읽기 쉬운 이름으로 옮겨 담아요.
 */
public record FlightRequest(
        @Size(max = 10) String dir,
        @Size(max = 50) String air,
        @Size(max = 20) String no,
        @Size(max = 10) String from,
        @Size(max = 10) String to,
        LocalDate date,
        LocalTime dep,
        LocalTime arr,
        @Size(max = 1000) String memo) implements TripChildForm<Flight> {

    @Override
    public void applyTo(Flight f) {
        f.setDirection(dir);
        f.setAirline(air);
        f.setFlightNo(no);
        f.setFromAirport(from);
        f.setToAirport(to);
        f.setFlightDate(date);
        f.setDepartTime(dep);
        f.setArriveTime(arr);
        f.setMemo(memo);
    }
}
