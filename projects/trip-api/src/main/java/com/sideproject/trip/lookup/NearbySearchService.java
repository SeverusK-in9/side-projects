package com.sideproject.trip.lookup;

import com.sideproject.trip.lookup.RouteRequest.Point;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

/**
 * 숙소 근처 장소 (Google Places API (New) - Nearby Search)
 * - 좌표 반경 500m 안에서 종류(편의점 · 식당)별로 가까운 순 최대 n곳
 * - 평점(rating)을 받으면 요금 등급이 올라가서, 같은 좌표 · 종류는 서버 메모리에 기억해요.
 *   (화면도 숙소마다 한 번만 부르고 브라우저에 기억해요.)
 */
@Slf4j
@Service
public class NearbySearchService {

    /** 화면이 고를 수 있는 종류 (Google 장소 종류 이름) */
    public static final Set<String> TYPES = Set.of("convenience_store", "restaurant", "cafe");

    private static final String FIELDS =
            "places.id,places.displayName,places.location,places.rating,places.userRatingCount";
    private static final int RADIUS_M = 500;

    private final GooglePlacesProperties props;
    private final RestClient client;
    private final Map<String, List<NearbyPlace>> cache = new ConcurrentHashMap<>();

    public NearbySearchService(GooglePlacesProperties props) {
        this.props = props;
        this.client = RestClient.builder()
                .baseUrl("https://places.googleapis.com/v1")
                .defaultHeader("X-Goog-Api-Key", props.key() == null ? "" : props.key())
                .defaultHeader("X-Goog-FieldMask", FIELDS)
                .build();
    }

    public List<NearbyPlace> nearby(double lat, double lng, String type, int count) {
        if (!props.enabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "장소 검색 키(GOOGLE_MAPS_KEY)가 설정되지 않았어요");
        }
        // 좌표를 소수 넷째 자리(약 10m)로 묶어서 같은 숙소는 한 번만 조회해요.
        String key = String.format("%.4f,%.4f:%s:%d", lat, lng, type, count);
        List<NearbyPlace> cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        Map<String, Object> body = Map.of(
                "includedTypes", List.of(type),
                "maxResultCount", count,
                "rankPreference", "DISTANCE",
                "languageCode", "ko",
                "locationRestriction", Map.of("circle", Map.of(
                        "center", Map.of("latitude", lat, "longitude", lng),
                        "radius", RADIUS_M)));
        JsonNode res = client.post()
                .uri("/places:searchNearby")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, r) -> {
                    log.warn("Google Nearby 오류 {} ({}, {})", r.getStatusCode(), type, key);
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "주변 장소 검색 서비스 오류");
                })
                .body(JsonNode.class);
        List<NearbyPlace> places = toPlaces(res, new Point(lat, lng));
        cache.put(key, places);
        return places;
    }

    static List<NearbyPlace> toPlaces(JsonNode res, Point from) { // 테스트에서 부를 수 있게 package 범위
        if (res == null || !res.path("places").isArray()) {
            return List.of();
        }
        return res.path("places").valueStream()
                .filter(p -> p.path("location").path("latitude").isNumber())
                .map(p -> {
                    double la = p.path("location").path("latitude").asDouble();
                    double ln = p.path("location").path("longitude").asDouble();
                    return new NearbyPlace(
                            p.path("id").asString(),
                            p.path("displayName").path("text").asString(),
                            la, ln,
                            p.path("rating").isNumber() ? p.path("rating").asDouble() : null,
                            p.path("userRatingCount").isNumber() ? p.path("userRatingCount").asInt() : null,
                            (int) Math.round(RouteService.distanceMeters(from, new Point(la, ln))));
                })
                .sorted(Comparator.comparingInt(NearbyPlace::meters))
                .toList();
    }
}
