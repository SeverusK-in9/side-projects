package com.sideproject.trip.lookup;

import com.sideproject.trip.lookup.RouteRequest.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

/**
 * 구간별 이동 경로 (Google Routes API - computeRoutes)
 * - 대중교통(TRANSIT)은 경유지를 한 번에 넣을 수 없어서 "A→B, B→C"처럼 구간마다 따로 물어봐요.
 * - 가까운 구간(1km 미만)은 도보, 대중교통 경로가 없으면 차 경로로 바꿔서 물어봐요.
 * - 같은 구간은 서버 메모리에 기억해서 무료 사용량(월 10,000건)을 아껴요.
 */
@Slf4j
@Service
public class RouteService {

    // legs.steps.travelMode: 구간 안 단계별 이동 수단 (대중교통 경로에 실제로 전철 · 버스가 있는지 확인용)
    private static final String FIELDS =
            "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline,routes.legs.steps.travelMode";
    private static final double WALK_ONLY_METERS = 1000;

    private final GooglePlacesProperties props;
    private final RestClient client;
    private final Map<String, RouteLeg> cache = new ConcurrentHashMap<>();

    public RouteService(GooglePlacesProperties props) {
        this.props = props;
        this.client = RestClient.builder()
                .baseUrl("https://routes.googleapis.com")
                .defaultHeader("X-Goog-Api-Key", props.key() == null ? "" : props.key())
                .defaultHeader("X-Goog-FieldMask", FIELDS)
                .build();
    }

    public List<RouteLeg> legs(List<Point> points) {
        if (!props.enabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "경로 조회 키(GOOGLE_MAPS_KEY)가 설정되지 않았어요");
        }
        List<RouteLeg> result = new ArrayList<>();
        for (int i = 0; i + 1 < points.size(); i++) {
            result.add(leg(points.get(i), points.get(i + 1)));
        }
        return result;
    }

    private RouteLeg leg(Point a, Point b) {
        String key = round(a) + ">" + round(b);
        RouteLeg cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        boolean walk = distanceMeters(a, b) < WALK_ONLY_METERS;
        RouteLeg leg = ask(a, b, walk ? "WALK" : "TRANSIT");
        if (leg == null) {
            // 대중교통이 없으면(일본 · 심야 · 외곽) 차로. 화면이 "차 기준"이라고 알려줄 수 있게 표시해요.
            RouteLeg drive = ask(a, b, "DRIVE");
            leg = drive != null && !walk ? drive.withNoTransit() : drive;
        }
        if (leg == null) {
            leg = RouteLeg.none();
        }
        if (!"NONE".equals(leg.mode())) {
            cache.put(key, leg); // 못 찾은 결과는 기억하지 않아요. (다음에 다시 시도)
        }
        return leg;
    }

    /** Routes API에 한 구간을 물어봐요. 경로가 없으면 null */
    private RouteLeg ask(Point a, Point b, String mode) {
        Map<String, Object> body = Map.of(
                "origin", waypoint(a),
                "destination", waypoint(b),
                "travelMode", mode,
                "languageCode", "ko");
        try {
            JsonNode res = client.post()
                    .uri("/directions/v2:computeRoutes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            return toLeg(res, mode);
        } catch (RestClientException e) {
            log.warn("Google Routes 오류 ({} {}): {}", mode, a, e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "경로 조회 서비스 오류");
        }
    }

    static RouteLeg toLeg(JsonNode res, String mode) { // 테스트에서 부를 수 있게 package 범위
        JsonNode route = res == null ? null : res.path("routes").path(0);
        if (route == null || route.isMissingNode()) {
            return null; // 경로가 없으면 routes 필드 자체가 비어 있어요.
        }
        // 대중교통으로 물었는데 전철 · 버스 단계가 하나도 없으면 "걷기만 있는 경로"예요.
        // (일본처럼 대중교통 데이터를 API로 주지 않는 곳에서 이렇게 와요) → 대중교통 없음으로 봐요.
        if ("TRANSIT".equals(mode) && !hasTransitStep(route)) {
            return null;
        }
        String duration = route.path("duration").asString(""); // "1380s"
        Integer seconds = duration.endsWith("s") ? (int) Double.parseDouble(duration.replace("s", "")) : null;
        return new RouteLeg(
                mode,
                seconds == null ? null : Math.max(1, Math.round(seconds / 60f)),
                route.path("distanceMeters").isNumber() ? route.path("distanceMeters").asInt() : null,
                route.path("polyline").path("encodedPolyline").asString(null),
                false);
    }

    private static boolean hasTransitStep(JsonNode route) {
        return route.path("legs").valueStream()
                .flatMap(leg -> leg.path("steps").valueStream())
                .anyMatch(step -> "TRANSIT".equals(step.path("travelMode").asString("")));
    }

    private static Map<String, Object> waypoint(Point p) {
        return Map.of("location", Map.of("latLng", Map.of("latitude", p.lat(), "longitude", p.lng())));
    }

    // 같은 장소를 같은 구간으로 보려고 좌표를 소수 5자리(약 1m)까지만 써요.
    private static String round(Point p) {
        return String.format("%.5f,%.5f", p.lat(), p.lng());
    }

    // 두 좌표 사이 직선 거리(m) — 하버사인 공식
    static double distanceMeters(Point a, Point b) {
        double r = 6_371_000;
        double dLat = Math.toRadians(b.lat() - a.lat());
        double dLng = Math.toRadians(b.lng() - a.lng());
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat())) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }
}
