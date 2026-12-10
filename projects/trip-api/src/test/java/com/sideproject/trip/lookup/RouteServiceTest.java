package com.sideproject.trip.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sideproject.trip.lookup.RouteRequest.Point;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Google Routes 응답(JSON) → RouteLeg 변환과 거리 계산 검사 */
class RouteServiceTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void 경로_응답을_읽는다() {
        String json = """
                {"routes":[{"distanceMeters":15230,"duration":"1385s",
                  "polyline":{"encodedPolyline":"_p~iF~ps|U_ulLnnqC"},
                  "legs":[{"steps":[{"travelMode":"WALK"},{"travelMode":"TRANSIT"},{"travelMode":"WALK"}]}]}]}
                """;
        RouteLeg leg = RouteService.toLeg(mapper.readTree(json), "TRANSIT");

        assertThat(leg.mode()).isEqualTo("TRANSIT");
        assertThat(leg.minutes()).isEqualTo(23); // 1385초 ≈ 23분
        assertThat(leg.meters()).isEqualTo(15230);
        assertThat(leg.polyline()).isEqualTo("_p~iF~ps|U_ulLnnqC");
    }

    @Test
    void 걷기만_있는_대중교통_경로는_null() {
        String json = """
                {"routes":[{"distanceMeters":3011,"duration":"2580s",
                  "polyline":{"encodedPolyline":"abc"},
                  "legs":[{"steps":[{"travelMode":"WALK"},{"travelMode":"WALK"}]}]}]}
                """;
        assertThat(RouteService.toLeg(mapper.readTree(json), "TRANSIT")).isNull();
        // 같은 응답이라도 도보로 물어본 거면 그대로 써요.
        assertThat(RouteService.toLeg(mapper.readTree(json), "WALK")).isNotNull();
    }

    @Test
    void 경로가_없으면_null() {
        assertThat(RouteService.toLeg(mapper.readTree("{}"), "TRANSIT")).isNull();
    }

    @Test
    void 직선_거리를_계산한다() {
        // 하카타역 ↔ 텐진역 약 2km
        double m = RouteService.distanceMeters(new Point(33.5897, 130.4207), new Point(33.5915, 130.3990));
        assertThat(m).isBetween(1900.0, 2200.0);
    }
}
