package com.sideproject.trip.lookup;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

/**
 * 편명 + 날짜로 항공편 스케줄을 조회해요. (AeroDataBox API)
 * - RestClient: Spring의 HTTP 호출 도구 (예전 RestTemplate의 새 버전)
 * - 무료 요금제 사용량을 아끼려고 한 번 찾은 결과는 서버 메모리에 기억해둬요. (서버를 껐다 켜면 비워져요)
 */
@Slf4j
@Service
public class FlightLookupService {

    private final AeroDataBoxProperties props;
    private final RestClient client;
    private final Map<String, FlightInfo> cache = new ConcurrentHashMap<>();

    public FlightLookupService(AeroDataBoxProperties props) {
        this.props = props;
        this.client = RestClient.builder()
                .baseUrl("https://" + props.host())
                .defaultHeader("X-RapidAPI-Key", props.key() == null ? "" : props.key())
                .defaultHeader("X-RapidAPI-Host", props.host())
                .build();
    }

    public Optional<FlightInfo> lookup(String flightNo, LocalDate date) {
        if (!props.enabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "항공편 조회 키(AERODATABOX_KEY)가 설정되지 않았어요");
        }
        String no = flightNo.replaceAll("\\s", "").toUpperCase();
        String cacheKey = no + "@" + date;
        FlightInfo cached = cache.get(cacheKey);
        if (cached != null) {
            return Optional.of(cached);
        }

        JsonNode body = client.get()
                .uri("/flights/number/{no}/{date}?dateLocalRole=Departure&withAircraftImage=false&withLocation=false",
                        no, date)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    log.warn("AeroDataBox 오류 {} ({} {})", res.getStatusCode(), no, date);
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                            res.getStatusCode().value() == 429 ? "이번 달 조회 한도를 넘었어요" : "항공편 조회 서비스 오류");
                })
                .body(JsonNode.class); // 결과가 없으면 204(본문 없음) → null

        if (body == null || !body.isArray() || body.isEmpty()) {
            return Optional.empty();
        }
        FlightInfo info = toInfo(body.get(0), no);
        cache.put(cacheKey, info);
        return Optional.of(info);
    }

    /** AeroDataBox 응답 한 건 → 화면에 넘길 모양 */
    static FlightInfo toInfo(JsonNode f, String no) { // 테스트에서 부를 수 있게 package 범위
        JsonNode dep = f.path("departure");
        JsonNode arr = f.path("arrival");
        String depLocal = localTime(dep); // "2027-01-22 09:00+09:00"
        String arrLocal = localTime(arr);
        return new FlightInfo(
                text(f.path("airline").path("iata")),
                text(f.path("airline").path("name")),
                no,
                text(dep.path("airport").path("iata")),
                text(arr.path("airport").path("iata")),
                part(depLocal, 0, 10),
                part(depLocal, 11, 16),
                part(arrLocal, 11, 16),
                part(arrLocal, 0, 10),
                text(dep.path("terminal")));
    }

    // 현지 시각: 새 형식 scheduledTime.local, 옛 형식 scheduledTimeLocal 둘 다 받아요.
    private static String localTime(JsonNode point) {
        String v = text(point.path("scheduledTime").path("local"));
        return v != null ? v : text(point.path("scheduledTimeLocal"));
    }

    private static String text(JsonNode node) {
        return node.isMissingNode() || node.isNull() ? null : node.asString();
    }

    private static String part(String s, int from, int to) {
        return s != null && s.length() >= to ? s.substring(from, to) : null;
    }
}
