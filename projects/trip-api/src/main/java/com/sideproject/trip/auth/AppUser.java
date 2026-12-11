package com.sideproject.trip.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 로그인한 사람 (app_user 테이블)
 * user는 PostgreSQL 예약어라 테이블 이름을 app_user로 해요.
 * 비밀번호는 저장하지 않아요. 구글이 "이 사람이 맞다"고 확인해 준 고유 번호(googleSub)로 찾아요.
 */
@Entity
@Table(name = "app_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 구글 계정 고유 번호 (이메일은 바뀔 수 있어서 이걸로 찾아요) */
    @Column(nullable = false, unique = true, length = 64)
    private String googleSub;

    @Column(nullable = false, length = 200)
    private String email;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String picture;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant lastLoginAt;

    public static AppUser create(String googleSub) {
        AppUser user = new AppUser();
        user.googleSub = googleSub;
        user.createdAt = Instant.now();
        return user;
    }

    /** 로그인할 때마다 구글 프로필(이름 · 사진)을 최신으로 맞춰요. */
    public void updateProfile(GoogleUser google) {
        this.email = google.email();
        this.name = google.name();
        this.picture = google.picture();
        this.lastLoginAt = Instant.now();
    }
}
