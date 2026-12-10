package com.sideproject.trip.common;

/**
 * 화면에서 받은 입력값(요청 DTO)을 엔티티에 옮겨 담는 규칙
 * 추가와 수정 모두 이 메서드 하나로 값을 채워요.
 */
public interface TripChildForm<E extends TripChild> {

    void applyTo(E entity);
}
