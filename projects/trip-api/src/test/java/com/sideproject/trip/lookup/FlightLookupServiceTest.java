package com.sideproject.trip.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** AeroDataBox 응답(JSON) → FlightInfo 변환 검사 (DB · 네트워크 없이 도는 단위 테스트) */
class FlightLookupServiceTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void 새_형식_응답을_읽는다() {
        String json = """
                {"number":"KE 787","airline":{"name":"Korean Air","iata":"KE","icao":"KAL"},
                 "departure":{"airport":{"iata":"ICN","name":"Seoul Incheon"},
                              "scheduledTime":{"utc":"2027-01-22 00:00Z","local":"2027-01-22 09:00+09:00"},
                              "terminal":"2"},
                 "arrival":{"airport":{"iata":"FUK","name":"Fukuoka"},
                            "scheduledTime":{"utc":"2027-01-22 01:20Z","local":"2027-01-22 10:20+09:00"}}}
                """;
        FlightInfo f = FlightLookupService.toInfo(mapper.readTree(json), "KE787");

        assertThat(f.airCode()).isEqualTo("KE");
        assertThat(f.from()).isEqualTo("ICN");
        assertThat(f.to()).isEqualTo("FUK");
        assertThat(f.date()).isEqualTo("2027-01-22");
        assertThat(f.dep()).isEqualTo("09:00");
        assertThat(f.arr()).isEqualTo("10:20");
        assertThat(f.terminal()).isEqualTo("2");
    }

    @Test
    void 옛_형식과_밤샘_비행도_읽는다() {
        String json = """
                {"airline":{"name":"Hawaiian Airlines","iata":"HA"},
                 "departure":{"airport":{"iata":"ICN"},"scheduledTimeLocal":"2027-01-22 21:00+09:00"},
                 "arrival":{"airport":{"iata":"HNL"},"scheduledTimeLocal":"2027-01-22 10:30-10:00"}}
                """;
        FlightInfo f = FlightLookupService.toInfo(mapper.readTree(json), "HA460");

        assertThat(f.dep()).isEqualTo("21:00");
        assertThat(f.arr()).isEqualTo("10:30");
        assertThat(f.terminal()).isNull();
    }
}
