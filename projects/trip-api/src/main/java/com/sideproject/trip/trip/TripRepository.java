package com.sideproject.trip.trip;

import org.springframework.data.jpa.repository.JpaRepository;

// 내 여행 목록은 권한 테이블을 거쳐서 읽어요. (access/TripAccessRepository.findMine)
public interface TripRepository extends JpaRepository<Trip, Long> {
}
