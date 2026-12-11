package com.sideproject.trip.access;

import com.sideproject.trip.trip.TripResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공유 API
 * - GET    /api/trips/{tripId}/members             일행 목록
 * - PUT    /api/trips/{tripId}/members/{userId}    권한 바꾸기 (주인)
 * - DELETE /api/trips/{tripId}/members/{userId}    내보내기 (주인) / 나가기 (본인)
 * - GET    /api/trips/{tripId}/invites             쓸 수 있는 초대 링크 (주인)
 * - POST   /api/trips/{tripId}/invites             초대 링크 만들기 (주인)
 * - DELETE /api/trips/{tripId}/invites/{code}      초대 링크 취소 (주인)
 * - GET    /api/invites/{code}                     초대받은 여행 미리보기 (로그인 없이)
 * - POST   /api/invites/{code}/accept              초대 수락
 */
@RestController
@RequiredArgsConstructor
public class ShareController {

    private final ShareService service;

    @GetMapping("/api/trips/{tripId}/members")
    public List<MemberResponse> members(@PathVariable Long tripId) {
        return service.members(tripId);
    }

    @PutMapping("/api/trips/{tripId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeRole(@PathVariable Long tripId, @PathVariable Long userId,
            @Valid @RequestBody RoleRequest request) {
        service.changeRole(tripId, userId, request.role());
    }

    @DeleteMapping("/api/trips/{tripId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long tripId, @PathVariable Long userId) {
        service.remove(tripId, userId);
    }

    @GetMapping("/api/trips/{tripId}/invites")
    public List<InviteResponse> invites(@PathVariable Long tripId) {
        return service.invites(tripId);
    }

    @PostMapping("/api/trips/{tripId}/invites")
    @ResponseStatus(HttpStatus.CREATED)
    public InviteResponse createInvite(@PathVariable Long tripId, @Valid @RequestBody RoleRequest request) {
        return service.createInvite(tripId, request.role());
    }

    @DeleteMapping("/api/trips/{tripId}/invites/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInvite(@PathVariable Long tripId, @PathVariable String code) {
        service.deleteInvite(tripId, code);
    }

    @GetMapping("/api/invites/{code}")
    public InvitePreview preview(@PathVariable String code) {
        return service.preview(code);
    }

    @PostMapping("/api/invites/{code}/accept")
    public TripResponse accept(@PathVariable String code) {
        return service.accept(code);
    }
}
