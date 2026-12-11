package com.sideproject.trip.access;

import com.sideproject.trip.auth.CurrentUser;
import com.sideproject.trip.trip.Trip;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 여행 권한 검사 (모든 여행 API가 여기를 먼저 거쳐요)
 * - 권한이 없으면 403 대신 404: 남의 여행 번호를 넣어도 "있는지"조차 알 수 없게
 * - 보기 전용인데 수정하려 하면 403
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TripAccessService {

    public enum Need { VIEW, EDIT, OWN }

    private final TripAccessRepository repository;

    /** 지금 사용자가 이 여행에 need만큼 권한이 있으면 여행을, 없으면 예외를 돌려줘요. */
    public Trip trip(Long tripId, Need need) {
        return check(tripId, need).getTrip();
    }

    public TripAccess check(Long tripId, Need need) {
        TripAccess access = repository.findByTripIdAndUserId(tripId, CurrentUser.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "여행을 찾을 수 없어요: " + tripId));
        TripRole role = access.getRole();
        boolean ok = switch (need) {
            case VIEW -> true;
            case EDIT -> role.canEdit();
            case OWN -> role == TripRole.OWNER;
        };
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    need == Need.OWN ? "여행 주인만 할 수 있어요." : "보기 전용 여행이에요.");
        }
        return access;
    }
}
