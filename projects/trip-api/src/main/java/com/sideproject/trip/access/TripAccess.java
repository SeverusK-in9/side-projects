package com.sideproject.trip.access;

import com.sideproject.trip.auth.AppUser;
import com.sideproject.trip.trip.Trip;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * 누가 어느 여행에 어떤 권한이 있는지 (trip_access 테이블)
 * 여행 1 : N 권한 N : 1 사용자. 같은 사람이 같은 여행에 두 줄 생기지 않게 유니크 제약을 걸어요.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"trip_id", "user_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TripAccess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 여행을 지우면 권한도 DB가 같이 지워요.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Trip trip;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AppUser user;

    @Enumerated(EnumType.STRING) // DB에 0,1,2 대신 'OWNER' 같은 글자로 저장 (순서가 바뀌어도 안전)
    @Column(nullable = false, length = 10)
    private TripRole role;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public static TripAccess of(Trip trip, AppUser user, TripRole role) {
        TripAccess access = new TripAccess();
        access.trip = trip;
        access.user = user;
        access.role = role;
        access.createdAt = Instant.now();
        return access;
    }

    public void changeRole(TripRole role) {
        this.role = role;
    }
}
