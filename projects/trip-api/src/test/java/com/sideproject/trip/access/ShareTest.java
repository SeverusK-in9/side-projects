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
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** 초대 링크 · 일행 관리 통합 테스트 (실제 DB, 끝나면 되돌림) */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ShareTest {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired TripInviteRepository invites;

    AppUser owner, friend;
    String trip;

    @BeforeEach
    void setUp() throws Exception {
        owner = user("주인");
        friend = user("친구");
        String body = mvc.perform(json(post("/api/trips"),
                        "{\"title\":\"공유 테스트\",\"cur\":\"JPY\",\"members\":[],\"shared\":false}").with(as(owner)))
                .andExpect(jsonPath("$.people").value(1))
                .andReturn().getResponse().getContentAsString();
        trip = "/api/trips/" + JsonPath.read(body, "$.id");
    }

    @Test
    void 보기_링크로_들어오면_보기_전용이고_주인이_편집으로_올려줄_수_있음() throws Exception {
        String code = invite("VIEWER");

        // 로그인 전에도 미리보기는 돼요.
        mvc.perform(get("/api/invites/" + code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("공유 테스트"))
                .andExpect(jsonPath("$.ownerName").value("주인"))
                .andExpect(jsonPath("$.role").value("viewer"));
        // 수락은 로그인해야 해요.
        mvc.perform(post("/api/invites/" + code + "/accept")).andExpect(status().isUnauthorized());

        mvc.perform(post("/api/invites/" + code + "/accept").with(as(friend)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("viewer"))
                .andExpect(jsonPath("$.people").value(2));
        mvc.perform(json(post(trip + "/check"), "{\"text\":\"여권\"}").with(as(friend)))
                .andExpect(status().isForbidden());
        mvc.perform(json(post(trip + "/invites"), "{\"role\":\"VIEWER\"}").with(as(friend)))
                .andExpect(status().isForbidden());

        mvc.perform(get(trip + "/members").with(as(friend)))
                .andExpect(jsonPath("$[0].role").value("owner"))
                .andExpect(jsonPath("$[1].name").value("친구"))
                .andExpect(jsonPath("$[1].me").value(true));

        mvc.perform(json(put(trip + "/members/" + friend.getId()), "{\"role\":\"EDITOR\"}").with(as(owner)))
                .andExpect(status().isNoContent());
        mvc.perform(json(post(trip + "/check"), "{\"text\":\"여권\"}").with(as(friend)))
                .andExpect(status().isCreated());
    }

    @Test
    void 이미_보기_권한이면_편집_링크로_올라가고_반대로는_안_내려감() throws Exception {
        mvc.perform(post("/api/invites/" + invite("VIEWER") + "/accept").with(as(friend)));
        mvc.perform(post("/api/invites/" + invite("EDITOR") + "/accept").with(as(friend)))
                .andExpect(jsonPath("$.role").value("editor"));
        mvc.perform(post("/api/invites/" + invite("VIEWER") + "/accept").with(as(friend)))
                .andExpect(jsonPath("$.role").value("editor"));
        // 주인이 자기 여행 링크를 눌러도 주인 그대로
        mvc.perform(post("/api/invites/" + invite("VIEWER") + "/accept").with(as(owner)))
                .andExpect(jsonPath("$.role").value("owner"))
                .andExpect(jsonPath("$.people").value(2));
    }

    @Test
    void 나가기와_내보내기() throws Exception {
        mvc.perform(post("/api/invites/" + invite("EDITOR") + "/accept").with(as(friend)));
        mvc.perform(delete(trip + "/members/" + owner.getId()).with(as(owner)))
                .andExpect(status().isBadRequest()); // 주인은 못 나가요.
        mvc.perform(delete(trip + "/members/" + owner.getId()).with(as(friend)))
                .andExpect(status().isForbidden()); // 편집 권한으로 주인을 내보낼 수 없어요.
        mvc.perform(delete(trip + "/members/" + friend.getId()).with(as(friend)))
                .andExpect(status().isNoContent()); // 스스로 나가기
        mvc.perform(get(trip).with(as(friend))).andExpect(status().isNotFound());
    }

    @Test
    void 취소하거나_기간이_지난_링크는_못_씀() throws Exception {
        String code = invite("VIEWER");
        TripInvite saved = invites.findByCode(code).orElseThrow();
        ReflectionTestUtils.setField(saved, "expiresAt", Instant.now().minusSeconds(1));
        invites.flush();
        mvc.perform(get("/api/invites/" + code)).andExpect(status().isGone());
        mvc.perform(get(trip + "/invites").with(as(owner))).andExpect(jsonPath("$.length()").value(0));

        String code2 = invite("VIEWER");
        mvc.perform(delete(trip + "/invites/" + code2).with(as(owner))).andExpect(status().isNoContent());
        mvc.perform(get("/api/invites/" + code2)).andExpect(status().isNotFound());
    }

    @Test
    void 주인_권한은_링크로_줄_수_없음() throws Exception {
        mvc.perform(json(post(trip + "/invites"), "{\"role\":\"OWNER\"}").with(as(owner)))
                .andExpect(status().isBadRequest());
    }

    private String invite(String role) throws Exception {
        String body = mvc.perform(json(post(trip + "/invites"), "{\"role\":\"" + role + "\"}").with(as(owner)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.code");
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
