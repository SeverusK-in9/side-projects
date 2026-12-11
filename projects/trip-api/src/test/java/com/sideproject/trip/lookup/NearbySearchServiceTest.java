package com.sideproject.trip.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sideproject.trip.lookup.RouteRequest.Point;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Google Nearby 응답(JSON) → NearbyPlace 변환 검사 */
class NearbySearchServiceTest {

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final Point hotel = new Point(33.5914, 130.4121);

    @Test
    void 가까운_순으로_거리와_평점을_읽는다() {
        String json = """
                {"places":[
                  {"id":"far","displayName":{"text":"라멘집"},"location":{"latitude":33.5940,"longitude":130.4121},
                   "rating":4.2,"userRatingCount":812},
                  {"id":"near","displayName":{"text":"로손"},"location":{"latitude":33.5918,"longitude":130.4121}},
                  {"id":"nopos","displayName":{"text":"좌표 없음"}}]}
                """;
        List<NearbyPlace> places = NearbySearchService.toPlaces(mapper.readTree(json), hotel);

        assertThat(places).extracting(NearbyPlace::placeId).containsExactly("near", "far");
        assertThat(places.get(0).rating()).isNull();
        assertThat(places.get(0).meters()).isBetween(40, 50);
        assertThat(places.get(1).rating()).isEqualTo(4.2);
        assertThat(places.get(1).reviews()).isEqualTo(812);
        assertThat(places.get(1).meters()).isBetween(280, 300);
    }

    @Test
    void 결과가_없으면_빈_목록() {
        assertThat(NearbySearchService.toPlaces(mapper.readTree("{}"), hotel)).isEmpty();
    }
}
