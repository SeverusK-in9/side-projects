package com.sideproject.trip.item;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sideproject.trip.auth.AppUser;
import com.sideproject.trip.auth.AppUserRepository;
import com.sideproject.trip.auth.GoogleUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** 일정 링크: http(s)만 저장하고 javascript: 같은 위험한 주소는 거절 (실제 DB, 끝나면 되돌림) */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PlanItemLinkTest {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;

    @Test
    void 링크는_http_https만_저장() throws Exception {
        AppUser u = AppUser.create("test-" + UUID.randomUUID());
        u.updateProfile(new GoogleUser(u.getGoogleSub(), "a@test.local", "나", null));
        users.save(u);
        RequestPostProcessor me = jwt().jwt(j -> j.subject(String.valueOf(u.getId())));

        String body = mvc.perform(post("/api/trips").with(me).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"링크 테스트\",\"cur\":\"JPY\",\"members\":[]}"))
                .andReturn().getResponse().getContentAsString();
        String items = "/api/trips/" + JsonPath.read(body, "$.id") + "/items";

        mvc.perform(post(items).with(me).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"투어\",\"link\":\"https://tour.yanolja.com/tna/products/abc?x=1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.link").value("https://tour.yanolja.com/tna/products/abc?x=1"));

        mvc.perform(post(items).with(me).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"나쁜 링크\",\"link\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());
    }
}
