package com.sideproject.trip.access;

/** 여행별 권한 */
public enum TripRole {
    OWNER,  // 주인: 수정 + 여행 삭제 + 초대
    EDITOR, // 편집: 일정 · 항공 · 숙소 · 정산 · 준비물 수정
    VIEWER; // 보기 전용

    public boolean canEdit() {
        return this != VIEWER;
    }
}
