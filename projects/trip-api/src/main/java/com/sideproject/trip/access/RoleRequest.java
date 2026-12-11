package com.sideproject.trip.access;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** 초대 링크를 만들거나 일행 권한을 바꿀 때: editor 또는 viewer */
public record RoleRequest(@NotNull TripRole role) {

    // 주인 넘기기는 아직 없어요. (주인은 여행마다 한 명)
    @AssertTrue(message = "권한은 편집(EDITOR) 또는 보기(VIEWER)만 줄 수 있어요")
    public boolean isGrantable() {
        return role != TripRole.OWNER;
    }
}
