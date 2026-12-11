package com.sideproject.trip.access;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripInviteRepository extends JpaRepository<TripInvite, Long> {

    Optional<TripInvite> findByCode(String code);

    Optional<TripInvite> findByCodeAndTripId(String code, Long tripId);

    // 아직 쓸 수 있는 초대 링크 (최근 것부터)
    List<TripInvite> findByTripIdAndExpiresAtAfterOrderByIdDesc(Long tripId, Instant now);
}
