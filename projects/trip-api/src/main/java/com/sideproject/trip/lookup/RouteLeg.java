package com.sideproject.trip.lookup;

/**
 * 두 지점 사이 한 구간의 이동 경로
 * - mode: TRANSIT(대중교통) / WALK(도보) / DRIVE(차) / NONE(경로를 못 찾음)
 * - polyline: 경로 모양을 압축한 문자열 (Google 인코딩 형식, 화면에서 좌표 목록으로 풀어요)
 * - noTransit: 대중교통으로 물어봤지만 없어서 차 경로로 바꿨으면 true
 *   (일본처럼 Google이 대중교통 경로를 API로 주지 않는 지역에서 생겨요)
 */
public record RouteLeg(String mode, Integer minutes, Integer meters, String polyline, boolean noTransit) {

    static RouteLeg none() {
        return new RouteLeg("NONE", null, null, null, false);
    }

    RouteLeg withNoTransit() {
        return new RouteLeg(mode, minutes, meters, polyline, true);
    }
}
