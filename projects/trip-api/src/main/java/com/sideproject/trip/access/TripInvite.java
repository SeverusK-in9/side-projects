package com.sideproject.trip.access;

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
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * 초대 링크 (trip_invite 테이블)
 * 링크 하나를 단톡방에 올리면 여러 명이 쓸 수 있어요. 7일이 지나거나 주인이 취소하면 못 써요.
 * code는 추측할 수 없는 무작위 값(128비트)이라 링크를 아는 사람만 들어올 수 있어요.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TripInvite {

    public static final Duration VALID_FOR = Duration.ofDays(7);
    private static final SecureRandom RANDOM = new SecureRandom();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Trip trip;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TripRole role; // 들어온 사람이 받을 권한 (EDITOR 또는 VIEWER)

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    public static TripInvite create(Trip trip, TripRole role) {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        TripInvite invite = new TripInvite();
        invite.trip = trip;
        invite.role = role;
        invite.code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); // 주소에 넣기 좋은 22글자
        invite.createdAt = Instant.now();
        invite.expiresAt = invite.createdAt.plus(VALID_FOR);
        return invite;
    }

    public boolean expired() {
        return Instant.now().isAfter(expiresAt);
    }
}
