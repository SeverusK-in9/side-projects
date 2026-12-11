package com.sideproject.trip.access;

import com.sideproject.trip.trip.Trip;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TripAccessRepository extends JpaRepository<TripAccess, Long> {

    Optional<TripAccess> findByTripIdAndUserId(Long tripId, Long userId);

    /** 내가 볼 수 있는 여행 목록 (여행까지 한 번에 읽어요: join fetch) */
    @Query("""
            select a from TripAccess a join fetch a.trip t
            where a.user.id = :userId
            order by t.start asc nulls last, t.id asc
            """)
    List<TripAccess> findMine(Long userId);

    /** 주인이 없는 여행 (로그인 기능을 만들기 전에 저장한 여행) */
    @Query("select t from Trip t where not exists (select 1 from TripAccess a where a.trip = t)")
    List<Trip> findTripsWithoutAccess();
}
