package com.sideproject.trip.lookup;

import java.util.List;
import java.util.Map;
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
 * 장소 검색 (Google Places API (New) - Text Search)
 * - 검색어와 종류(숙소 lodging 등)로 최대 5곳을 찾아요.
 * - FieldMask: 받을 필드를 정해요. 필드에 따라 요금 등급이 달라서 꼭 필요한 것만 받아요.
 *   (id · 이름 · 주소 · 좌표 = Text Search Pro, 매달 5,000건 무료)
 * - 같은 검색어는 서버 메모리에 기억해서 무료 사용량을 아껴요.
 */
@Slf4j
@Service
public class PlaceSearchService {

    private static final String FIELDS = "places.id,places.displayName,places.formattedAddress,places.location";

    private final GooglePlacesProperties props;
    private final RestClient client;
    private final Map<String, List<PlaceInfo>> cache = new ConcurrentHashMap<>();

    public PlaceSearchService(GooglePlacesProperties props) {
        this.props = props;
        this.client = RestClient.builder()
                .baseUrl("https://places.googleapis.com/v1")
                .defaultHeader("X-Goog-Api-Key", props.key() == null ? "" : props.key())
                .defaultHeader("X-Goog-FieldMask", FIELDS)
                .build();
    }

    public List<PlaceInfo> search(String query, String type) {
        if (!props.enabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "장소 검색 키(GOOGLE_MAPS_KEY)가 설정되지 않았어요");
        }
        String q = query.trim().replaceAll("\\s+", " ");
        String cacheKey = type + ":" + q.toLowerCase();
        List<PlaceInfo> cached = cache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        // includedType: 이 종류를 우선해서 찾아요. (숙소면 lodging)
        Map<String, Object> body = type == null || type.isBlank()
                ? Map.of("textQuery", q, "languageCode", "ko", "pageSize", 5)
                : Map.of("textQuery", q, "languageCode", "ko", "pageSize", 5, "includedType", type);

        JsonNode res = client.post()
                .uri("/places:searchText")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, r) -> {
                    log.warn("Google Places 오류 {} ({})", r.getStatusCode(), q);
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "장소 검색 서비스 오류");
                })
                .body(JsonNode.class);

        List<PlaceInfo> places = toPlaces(res);
        cache.put(cacheKey, places);
        return places;
    }

    static List<PlaceInfo> toPlaces(JsonNode res) { // 테스트에서 부를 수 있게 package 범위
        if (res == null || !res.path("places").isArray()) {
            return List.of(); // 결과가 없으면 places 필드 자체가 없어요.
        }
        return res.path("places").valueStream()
                .map(p -> new PlaceInfo(
                        p.path("id").asString(),
                        p.path("displayName").path("text").asString(),
                        p.path("formattedAddress").asString(),
                        p.path("location").path("latitude").isNumber() ? p.path("location").path("latitude").asDouble() : null,
                        p.path("location").path("longitude").isNumber() ? p.path("location").path("longitude").asDouble() : null))
                .toList();
    }
}
