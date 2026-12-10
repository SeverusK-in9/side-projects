package com.sideproject.trip.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml의 app.cors.* 값을 담는 설정 클래스
 * (@Value로 하나씩 꺼내는 대신 묶어서 타입 있는 객체로 받아요.)
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
