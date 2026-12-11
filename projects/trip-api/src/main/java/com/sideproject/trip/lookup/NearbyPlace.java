package com.sideproject.trip.lookup;

/** 숙소 근처 장소 한 곳 (편의점 · 식당) — meters는 숙소에서 직선거리 */
public record NearbyPlace(String placeId, String name, Double lat, Double lng, Double rating, Integer reviews,
        int meters) {
}
