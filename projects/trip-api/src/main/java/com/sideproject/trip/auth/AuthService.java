package com.sideproject.trip.auth;

import com.sideproject.trip.access.TripAccess;
import com.sideproject.trip.access.TripAccessRepository;
import com.sideproject.trip.access.TripRole;
import com.sideproject.trip.trip.Trip;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final GoogleTokenVerifier google;
    private final AppUserRepository users;
    private final TripAccessRepository access;
    private final TokenService tokens;

    /**
     * 구글 로그인
     * 1. 구글 ID 토큰 확인 2. 처음 온 사람이면 가입(app_user 추가) 3. 우리 출입증 발급
     */
    @Transactional
    public LoginResponse login(String credential) {
        GoogleUser g = google.verify(credential);
        AppUser user = users.findByGoogleSub(g.sub()).orElseGet(() -> AppUser.create(g.sub()));
        user.updateProfile(g);
        users.save(user);
        claimOrphanTrips(user);
        return new LoginResponse(tokens.issue(user), UserResponse.from(user));
    }

    public UserResponse me() {
        return users.findById(CurrentUser.id())
                .map(UserResponse::from)
                // 출입증은 맞는데 사용자가 없으면(DB를 새로 만든 경우 등) 다시 로그인하게
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "다시 로그인해주세요."));
    }

    /**
     * 로그인 기능을 만들기 전에 저장한 여행(주인 없음)은 처음 로그인한 사람을 주인으로 정해요.
     * 새로 만든 DB(배포)에서는 이런 여행이 없어서 아무 일도 안 해요.
     */
    private void claimOrphanTrips(AppUser user) {
        List<Trip> orphans = access.findTripsWithoutAccess();
        orphans.forEach(t -> access.save(TripAccess.of(t, user, TripRole.OWNER)));
        if (!orphans.isEmpty()) {
            log.info("주인 없는 여행 {}개를 사용자 {}에게 연결했어요.", orphans.size(), user.getId());
        }
    }
}
