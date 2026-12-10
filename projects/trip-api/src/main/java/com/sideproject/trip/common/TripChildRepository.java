package com.sideproject.trip.common;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * 여행 항목 Repository의 공통 부모
 * - @NoRepositoryBean: 이 인터페이스 자체로는 빈을 만들지 않아요. (자식 인터페이스만 등록)
 * - 메서드 이름으로 쿼리를 만들어줘요. (MyBatis XML에 SELECT를 쓰는 대신)
 */
@NoRepositoryBean
public interface TripChildRepository<E extends TripChild> extends JpaRepository<E, Long> {

    // SELECT * FROM ... WHERE trip_id = ? ORDER BY id
    List<E> findByTripIdOrderByIdAsc(Long tripId);

    // SELECT * FROM ... WHERE id = ? AND trip_id = ?  (다른 여행의 항목은 못 건드리게)
    Optional<E> findByIdAndTripId(Long id, Long tripId);
}
