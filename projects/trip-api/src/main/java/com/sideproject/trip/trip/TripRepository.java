package com.sideproject.trip.trip;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripRepository extends JpaRepository<Trip, Long> {

    // 여행 목록: 시작일 빠른 순, 날짜가 없으면 뒤로
    List<Trip> findAllByOrderByStartAscIdAsc();
}
