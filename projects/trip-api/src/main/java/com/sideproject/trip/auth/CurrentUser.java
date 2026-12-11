package com.sideproject.trip.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

/**
 * 지금 요청을 보낸 사람의 app_user.id
 * Spring Security가 출입증을 검사한 뒤 SecurityContext(요청마다 따로 있는 저장소)에 넣어둔 값을 꺼내요.
 * JSP 시절 session.getAttribute("loginUser")와 같은 역할이에요.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token) {
            return Long.valueOf(token.getToken().getSubject());
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요해요.");
    }
}
