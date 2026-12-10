package com.sideproject.trip.common;

import com.sideproject.trip.trip.Trip;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * 여행에 딸린 항목(항공편 · 숙소 · 일정 · 준비물 · 지출)의 공통 부모
 * - @MappedSuperclass: 이 클래스 자체는 테이블이 아니고, 필드만 자식 테이블에 들어가요.
 *   (공통 컬럼 id, trip_id, created_at을 매번 안 적어도 돼요.)
 */
@MappedSuperclass
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 쓰는 기본 생성자 (밖에서는 못 쓰게)
public abstract class TripChild {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 어느 여행의 항목인지 (외래키 trip_id)
     * - LAZY: 항목을 조회할 때 여행까지 같이 읽지 않아요. (필요할 때만 조회)
     * - @OnDelete(CASCADE): 테이블을 만들 때 FK에 ON DELETE CASCADE를 붙여요.
     *   여행 한 건을 지우면 DB가 딸린 항목을 알아서 지워줘요.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Trip trip;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected TripChild(Trip trip) {
        this.trip = trip;
        this.createdAt = Instant.now();
    }
}
