package com.sideproject.budget.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml의 app.cors.* 설정을 담는 객체.
 * &#64;Value("${...}")로 문자열을 하나씩 꺼내는 대신, 설정 묶음을 타입이 있는 객체로 받아요.
 * 빌드할 때 설정 설명서(메타데이터)가 자동으로 만들어져서 yml 자동완성과 오타 검사도 돼요.
 *
 * @param allowedOrigins API 호출을 허용할 화면 주소 목록 (쉼표로 여러 개)
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
