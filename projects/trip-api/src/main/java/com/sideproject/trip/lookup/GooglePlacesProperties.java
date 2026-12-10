package com.sideproject.trip.lookup;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Google Places API 설정 (숙소 검색)
 * key는 .env의 GOOGLE_MAPS_KEY에서 읽어요. (비어 있으면 검색 기능만 꺼져요)
 */
@ConfigurationProperties(prefix = "app.google")
public record GooglePlacesProperties(String key) {

    public boolean enabled() {
        return key != null && !key.isBlank();
    }
}
