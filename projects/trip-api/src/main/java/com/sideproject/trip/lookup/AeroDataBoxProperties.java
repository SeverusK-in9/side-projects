package com.sideproject.trip.lookup;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 항공편 스케줄 API(AeroDataBox, RapidAPI) 설정
 * key는 .env의 AERODATABOX_KEY에서 읽어요. (비어 있으면 조회 기능만 꺼져요)
 */
@ConfigurationProperties(prefix = "app.aerodatabox")
public record AeroDataBoxProperties(String key, String host) {

    public boolean enabled() {
        return key != null && !key.isBlank();
    }
}
