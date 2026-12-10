package com.sideproject.trip.lookup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 장소 검색 API
 * - GET /api/place-search?q=하카타 호텔 후쿠오카&type=lodging  → 최대 5곳 (없으면 빈 목록)
 * API 키는 서버에만 있고, 화면은 이 주소만 불러요.
 */
@RestController
@RequiredArgsConstructor
public class PlaceSearchController {

    private final PlaceSearchService service;

    @GetMapping("/api/place-search")
    public List<PlaceInfo> search(
            @RequestParam @NotBlank @Size(max = 100) String q,
            @RequestParam(required = false) @Pattern(regexp = "[a-z_]{0,40}") String type) {
        return service.search(q, type);
    }
}
