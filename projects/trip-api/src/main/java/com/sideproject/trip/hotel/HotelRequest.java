package com.sideproject.trip.hotel;

import com.sideproject.trip.common.TripChildForm;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/** 숙소 추가 · 수정 요청 (in · out은 체크인 · 체크아웃 날짜) */
public record HotelRequest(
        @Size(max = 100) String name,
        @Size(max = 200) String addr,
        LocalDate in,
        LocalTime cinT,
        LocalDate out,
        LocalTime coutT,
        @Size(max = 50) String conf,
        @Size(max = 1000) String memo,
        @Size(max = 300) String placeId,
        Double lat,
        Double lng) implements TripChildForm<Hotel> {

    @AssertTrue(message = "체크아웃은 체크인과 같거나 뒤여야 해요")
    public boolean isStayValid() {
        return in == null || out == null || !out.isBefore(in);
    }

    @Override
    public void applyTo(Hotel h) {
        h.setName(name);
        h.setAddress(addr);
        h.setCheckInDate(in);
        h.setCheckInTime(cinT);
        h.setCheckOutDate(out);
        h.setCheckOutTime(coutT);
        h.setConfirmNo(conf);
        h.setMemo(memo);
        h.setPlaceId(placeId);
        h.setLat(lat);
        h.setLng(lng);
    }
}
