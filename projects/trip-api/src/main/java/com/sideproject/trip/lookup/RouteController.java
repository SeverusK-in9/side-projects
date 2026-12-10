package com.sideproject.trip.lookup;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 구간별 이동 경로 API
 * - POST /api/route-legs  { "points": [{ "lat":.., "lng":.. }, ...] }
 *   → 구간마다 [{ mode, minutes, meters, polyline }] (지점이 3곳이면 구간 2개)
 * 좌표 목록을 보내야 해서 GET 대신 POST를 써요. (데이터를 바꾸지는 않아요)
 */
@RestController
@RequiredArgsConstructor
public class RouteController {

    private final RouteService service;

    @PostMapping("/api/route-legs")
    public List<RouteLeg> legs(@Valid @RequestBody RouteRequest request) {
        return service.legs(request.points());
    }
}
