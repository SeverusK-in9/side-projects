package com.sideproject.trip.trip;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 여행 한 건 (trip 테이블)
 * 화면에서 넘어오는 값이 많아서 값 채우기는 TripRequest.applyTo()가 setter로 해요.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 100)
    private String dest; // 도시

    @Column(length = 10)
    private String home; // 출발 공항 코드 (ICN)

    @Column(length = 10)
    private String airport; // 도착 공항 코드 (FUK)

    @Column(nullable = false, length = 3)
    private String cur; // 현지 통화 코드 (JPY)

    // start, end는 SQL 예약어와 겹칠 수 있어서 컬럼 이름을 따로 정해요.
    @Column(name = "start_date")
    private LocalDate start;

    @Column(name = "end_date")
    private LocalDate end;

    /** 고정 환율. 비어 있으면 화면이 자동 환율을 써요. */
    @Column(precision = 12, scale = 4)
    private BigDecimal rate;

    /**
     * 동행자 이름 목록
     * - @ElementCollection: 엔티티가 아닌 값(String) 목록을 별도 테이블(trip_member)에 저장해요.
     *   MyBatis라면 자식 테이블 INSERT를 직접 썼을 부분을 JPA가 알아서 해줘요.
     * - @OrderColumn: 입력한 순서(position 컬럼)를 그대로 지켜요.
     */
    @ElementCollection
    @CollectionTable(name = "trip_member", joinColumns = @JoinColumn(name = "trip_id"))
    @OrderColumn(name = "position")
    @Column(name = "name", nullable = false, length = 30)
    private List<String> members = new ArrayList<>();

    private boolean shared;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public static Trip create() {
        Trip trip = new Trip();
        trip.createdAt = Instant.now();
        return trip;
    }

    /** 목록은 새 객체로 바꾸지 않고 내용만 바꿔요. (JPA가 추적 중인 컬렉션을 유지) */
    public void replaceMembers(List<String> names) {
        members.clear();
        members.addAll(names);
    }
}
