package com.sideproject.trip.lookup;

/** 검색한 장소 한 곳 (숙소 이름 · 주소 · 좌표) */
public record PlaceInfo(String placeId, String name, String addr, Double lat, Double lng) {
}
