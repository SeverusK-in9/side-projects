package com.sideproject.trip.lookup;

/**
 * 편명으로 조회한 항공편 스케줄 (화면의 항공편 입력칸 이름과 같아요)
 * 시각은 모두 각 공항의 현지 시각이에요. (예: 인천 09:00 출발 → 후쿠오카 10:20 도착)
 */
public record FlightInfo(
        String airCode, // 항공사 코드 (KE) — 화면이 한글 이름으로 바꿔요
        String air, // 항공사 영문 이름 (목록에 없는 항공사일 때 사용)
        String no, // 편명 (KE787)
        String from, // 출발 공항 코드
        String to, // 도착 공항 코드
        String date, // 출발 날짜 (yyyy-MM-dd)
        String dep, // 출발 시각 (HH:mm)
        String arr, // 도착 시각 (HH:mm)
        String arrDate, // 도착 날짜 (밤샘 비행이면 출발 날짜와 달라요)
        String terminal) { // 출발 터미널 (없으면 null)
}
