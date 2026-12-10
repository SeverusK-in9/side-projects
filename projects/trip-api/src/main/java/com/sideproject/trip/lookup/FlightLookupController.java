package com.sideproject.trip.lookup;

import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 항공편 스케줄 조회 API
 * - GET /api/flight-lookup?no=KE787&date=2027-01-22  → 200 + 스케줄 / 404 (그날 그 편이 없음)
 * API 키는 서버에만 있고, 화면은 이 주소만 불러요. (키가 브라우저에 노출되지 않게)
 */
@RestController
@RequiredArgsConstructor
public class FlightLookupController {

    private final FlightLookupService service;

    @GetMapping("/api/flight-lookup")
    public ResponseEntity<FlightInfo> lookup(
            @RequestParam @Pattern(regexp = "[A-Za-z0-9]{2}\\s?\\d{1,4}[A-Za-z]?") String no,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.of(service.lookup(no, date)); // Optional이 비어 있으면 404
    }
}
