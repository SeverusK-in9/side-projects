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

    /** 여행의 일행 (주인 먼저, 그다음 들어온 순서) */
    @Query("""
            select a from TripAccess a join fetch a.user
            where a.trip.id = :tripId
            order by case when a.role = com.sideproject.trip.access.TripRole.OWNER then 0 else 1 end, a.id
            """)
    List<TripAccess> findMembers(Long tripId);

    Optional<TripAccess> findFirstByTripIdAndRole(Long tripId, TripRole role);

    long countByTripId(Long tripId);

    /** 내 여행들의 일행 수 [여행 id, 인원] (목록에 "3명이 함께"를 보여줄 때) */
    @Query("""
            select a.trip.id, count(a) from TripAccess a
            where a.trip.id in (select b.trip.id from TripAccess b where b.user.id = :userId)
            group by a.trip.id
            """)
    List<Object[]> countPeopleOfMyTrips(Long userId);

    /** 주인이 없는 여행 (로그인 기능을 만들기 전에 저장한 여행) */
    @Query("select t from Trip t where not exists (select 1 from TripAccess a where a.trip = t)")
    List<Trip> findTripsWithoutAccess();
}
