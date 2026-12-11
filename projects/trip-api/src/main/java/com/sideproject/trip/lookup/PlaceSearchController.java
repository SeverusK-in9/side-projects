package com.sideproject.trip.lookup;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 장소 검색 API
 * - GET /api/place-search?q=하카타 호텔 후쿠오카&type=lodging  → 최대 5곳 (없으면 빈 목록)
 * - GET /api/place-nearby?lat=33.59&lng=130.41&type=convenience_store&count=3  → 숙소 근처 가까운 순
 * API 키는 서버에만 있고, 화면은 이 주소만 불러요.
 */
@RestController
@RequiredArgsConstructor
public class PlaceSearchController {

    private final PlaceSearchService service;
    private final NearbySearchService nearby;

    @GetMapping("/api/place-search")
    public List<PlaceInfo> search(
            @RequestParam @NotBlank @Size(max = 100) String q,
            @RequestParam(required = false) @Pattern(regexp = "[a-z_]{0,40}") String type) {
        return service.search(q, type);
    }

    @GetMapping("/api/place-nearby")
    public List<NearbyPlace> nearby(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lng,
            @RequestParam String type,
            @RequestParam(defaultValue = "3") @Min(1) @Max(10) int count) {
        if (!NearbySearchService.TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "찾을 수 없는 종류예요: " + type);
        }
        return nearby.nearby(lat, lng, type, count);
    }
}
