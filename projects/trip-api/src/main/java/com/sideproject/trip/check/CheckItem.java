package com.sideproject.trip.check;

import com.sideproject.trip.common.TripChild;
import com.sideproject.trip.trip.Trip;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 준비물 체크리스트 한 줄 (check_item 테이블) */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CheckItem extends TripChild {

    @Column(nullable = false, length = 100)
    private String text;

    private boolean done;

    public CheckItem(Trip trip) {
        super(trip);
    }

    /** 새 여행으로 복사 (체크는 해제) */
    public static CheckItem copyOf(CheckItem source, Trip trip) {
        CheckItem copy = new CheckItem(trip);
        copy.text = source.text;
        return copy;
    }
}
