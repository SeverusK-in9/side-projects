package com.sideproject.trip.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Google Places 응답(JSON) → PlaceInfo 변환 검사 */
class PlaceSearchServiceTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void 검색_결과를_읽는다() {
        String json = """
                {"places":[{"id":"ChIJabc","displayName":{"text":"하카타 호텔","languageCode":"ko"},
                  "formattedAddress":"일본 후쿠오카현 후쿠오카시 하카타구 1-1",
                  "location":{"latitude":33.5902,"longitude":130.4207}}]}
                """;
        List<PlaceInfo> places = PlaceSearchService.toPlaces(mapper.readTree(json));

        assertThat(places).hasSize(1);
        PlaceInfo p = places.get(0);
        assertThat(p.placeId()).isEqualTo("ChIJabc");
        assertThat(p.name()).isEqualTo("하카타 호텔");
        assertThat(p.addr()).startsWith("일본 후쿠오카현");
        assertThat(p.lat()).isEqualTo(33.5902);
        assertThat(p.lng()).isEqualTo(130.4207);
    }

    @Test
    void 결과가_없으면_빈_목록() {
        assertThat(PlaceSearchService.toPlaces(mapper.readTree("{}"))).isEmpty();
    }
}
