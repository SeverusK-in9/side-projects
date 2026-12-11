package com.sideproject.trip.access;

import com.sideproject.trip.access.TripAccessService.Need;
import com.sideproject.trip.auth.AppUserRepository;
import com.sideproject.trip.auth.CurrentUser;
import com.sideproject.trip.trip.Trip;
import com.sideproject.trip.trip.TripResponse;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * 여행 공유: 일행 목록 · 권한 바꾸기 · 내보내기/나가기 · 초대 링크
 * 일행 목록은 누구나 볼 수 있고, 나머지(초대 · 권한 · 내보내기)는 주인만 해요. 나가기는 본인이 해요.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShareService {

    private final TripAccessService access;
    private final TripAccessRepository accesses;
    private final TripInviteRepository invites;
    private final AppUserRepository users;

    // ===== 일행 =====

    public List<MemberResponse> members(Long tripId) {
        access.check(tripId, Need.VIEW);
        Long me = CurrentUser.id();
        return accesses.findMembers(tripId).stream().map(a -> MemberResponse.from(a, me)).toList();
    }

    @Transactional
    public void changeRole(Long tripId, Long userId, TripRole role) {
        access.check(tripId, Need.OWN);
        member(tripId, userId).changeRole(role);
    }

    /** 본인이면 "나가기"(주인 제외), 다른 사람이면 주인만 "내보내기" */
    @Transactional
    public void remove(Long tripId, Long userId) {
        boolean self = userId.equals(CurrentUser.id());
        if (self) {
            TripAccess mine = access.check(tripId, Need.VIEW);
            if (mine.getRole() == TripRole.OWNER) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "주인은 나갈 수 없어요. 여행을 삭제해주세요.");
            }
            accesses.delete(mine);
            return;
        }
        access.check(tripId, Need.OWN);
        accesses.delete(member(tripId, userId));
    }

    /** 주인이 아닌 일행 한 명 (주인 자신은 권한을 바꾸거나 내보낼 수 없어요) */
    private TripAccess member(Long tripId, Long userId) {
        TripAccess a = accesses.findByTripIdAndUserId(tripId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "일행을 찾을 수 없어요."));
        if (a.getRole() == TripRole.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "주인의 권한은 바꿀 수 없어요.");
        }
        return a;
    }

    // ===== 초대 링크 (주인) =====

    public List<InviteResponse> invites(Long tripId) {
        access.check(tripId, Need.OWN);
        return invites.findByTripIdAndExpiresAtAfterOrderByIdDesc(tripId, Instant.now()).stream()
                .map(InviteResponse::from)
                .toList();
    }

    @Transactional
    public InviteResponse createInvite(Long tripId, TripRole role) {
        Trip trip = access.trip(tripId, Need.OWN);
        return InviteResponse.from(invites.save(TripInvite.create(trip, role)));
    }

    @Transactional
    public void deleteInvite(Long tripId, String code) {
        access.check(tripId, Need.OWN);
        invites.findByCodeAndTripId(code, tripId).ifPresent(invites::delete);
    }

    // ===== 초대 링크를 받은 사람 =====

    public InvitePreview preview(String code) {
        TripInvite invite = usable(code);
        String owner = accesses.findFirstByTripIdAndRole(invite.getTrip().getId(), TripRole.OWNER)
                .map(a -> a.getUser().getName())
                .orElse("");
        return InvitePreview.of(invite, owner);
    }

    /**
     * 초대 수락 → 그 여행의 일행이 돼요.
     * 이미 일행이면 권한이 올라가는 경우(보기 → 편집)만 바꾸고, 내려가지는 않아요.
     */
    @Transactional
    public TripResponse accept(String code) {
        TripInvite invite = usable(code);
        Trip trip = invite.getTrip();
        Long me = CurrentUser.id();
        TripAccess mine = accesses.findByTripIdAndUserId(trip.getId(), me)
                .orElseGet(() -> accesses.save(TripAccess.of(trip, users.getReferenceById(me), invite.getRole())));
        if (mine.getRole() == TripRole.VIEWER && invite.getRole() == TripRole.EDITOR) {
            mine.changeRole(TripRole.EDITOR);
        }
        return TripResponse.from(trip, mine.getRole(), accesses.countByTripId(trip.getId()));
    }

    private TripInvite usable(String code) {
        TripInvite invite = invites.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "없거나 취소된 초대 링크예요."));
        if (invite.expired()) {
            throw new ResponseStatusException(HttpStatus.GONE, "기간이 지난 초대 링크예요. 새 링크를 요청해주세요.");
        }
        return invite;
    }
}
