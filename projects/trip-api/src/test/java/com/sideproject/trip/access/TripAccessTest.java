package com.sideproject.trip.access;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sideproject.trip.auth.AppUser;
import com.sideproject.trip.auth.AppUserRepository;
import com.sideproject.trip.auth.GoogleUser;
import com.sideproject.trip.trip.TripRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * 여행 권한 통합 테스트 (실제 DB 사용, 테스트가 끝나면 @Transactional이 모두 되돌려요)
 * jwt(): 구글 로그인 없이 "이 사람의 출입증이 붙은 요청"을 흉내 내요.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TripAccessTest {

    private static final String TRIP = """
            {"title":"권한 테스트","cur":"JPY","start":"2027-01-01","end":"2027-01-02","members":[],"shared":false}
            """;

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired TripRepository trips;
    @Autowired TripAccessRepository access;

    AppUser owner, editor, viewer, stranger;
    long tripId;

    @BeforeEach
    void setUp() throws Exception {
        owner = user("주인");
        editor = user("편집");
        viewer = user("보기");
        stranger = user("남");
        String body = mvc.perform(json(post("/api/trips"), TRIP).with(as(owner)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("owner"))
                .andReturn().getResponse().getContentAsString();
        tripId = ((Number) JsonPath.read(body, "$.id")).longValue();
        access.save(TripAccess.of(trips.getReferenceById(tripId), editor, TripRole.EDITOR));
        access.save(TripAccess.of(trips.getReferenceById(tripId), viewer, TripRole.VIEWER));
    }

    @Test
    void 출입증이_없으면_401() throws Exception {
        mvc.perform(get("/api/trips")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/place-search").param("q", "x")).andExpect(status().isUnauthorized());
    }

    @Test
    void 남의_여행은_목록에_없고_조회하면_404() throws Exception {
        mvc.perform(get("/api/trips").with(as(stranger)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(tripId)).isEmpty());
        mvc.perform(get("/api/trips/" + tripId).with(as(stranger))).andExpect(status().isNotFound());
        mvc.perform(get("/api/trips/" + tripId + "/flights").with(as(stranger))).andExpect(status().isNotFound());
    }

    @Test
    void 보기_전용은_읽기만_되고_수정은_403() throws Exception {
        mvc.perform(get("/api/trips/" + tripId).with(as(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("viewer"));
        mvc.perform(get("/api/trips/" + tripId + "/items").with(as(viewer))).andExpect(status().isOk());
        mvc.perform(json(post("/api/trips/" + tripId + "/check"), "{\"text\":\"여권\"}").with(as(viewer)))
                .andExpect(status().isForbidden());
        mvc.perform(json(put("/api/trips/" + tripId), TRIP).with(as(viewer))).andExpect(status().isForbidden());
    }

    @Test
    void 편집은_항목을_바꿀_수_있지만_여행_삭제는_주인만() throws Exception {
        mvc.perform(json(post("/api/trips/" + tripId + "/check"), "{\"text\":\"여권\"}").with(as(editor)))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/trips/" + tripId).with(as(editor))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/trips/" + tripId).with(as(owner))).andExpect(status().isNoContent());
    }

    private AppUser user(String name) {
        AppUser u = AppUser.create("test-" + UUID.randomUUID());
        u.updateProfile(new GoogleUser(u.getGoogleSub(), name + "@test.local", name, null));
        return users.save(u);
    }

    private static RequestPostProcessor as(AppUser u) {
        return jwt().jwt(j -> j.subject(String.valueOf(u.getId())));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
        return req.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
