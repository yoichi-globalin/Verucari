package com.vegecari.backend.config.jwt;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.enums.Role;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class JwtAuthenticationFilterTest {

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private JwtAuthenticationFilter filter;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String accessToken;
    private String refreshToken;
    private Member testMember;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        testMember = Member.builder()
                .email("test@vegecari.com")
                .password(passwordEncoder.encode("Password123!"))
                .name("tester")
                .role(Role.USER)
                .phone("010-0000-0000")
                .address("Seoul")
                .addressDetail("101")
                .activityArea("Seoul")
                .build();

        accessToken = jwtProvider.makeToken(testMember, TokenType.ACCESS);
        refreshToken = jwtProvider.makeToken(testMember, TokenType.REFRESH);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("실제 액세스 토큰이면 SecurityContextHolder에 AuthUser와 권한이 담긴다")
    void doFilterInternal_realAccessToken_populatesSecurityContext() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + accessToken);

        filter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getPrincipal()).isInstanceOf(AuthUser.class);

        AuthUser principal = (AuthUser) auth.getPrincipal();
        assertThat(principal.email()).isEqualTo(testMember.getEmail());
        assertThat(auth.getCredentials()).isEqualTo(accessToken);
        assertThat(auth.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_USER");
    }

    @Test
    @DisplayName("Authorization 헤더가 없으면 SecurityContextHolder가 비어 있다")
    void doFilterInternal_missingHeader_leavesContextEmpty() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();

        filter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("변조/만료된 토큰이면 인증이 생략되고 컨텍스트가 비어 있다")
    void doFilterInternal_invalidToken_skipsAuthentication() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer expired.or.tampered");

        filter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("리프레시 토큰을 Bearer로 넣으면 access 타입 검증에서 걸린다")
    void doFilterInternal_refreshToken_throwsBadCredentials() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + refreshToken);

        assertThatThrownBy(() -> filter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain()))
                .isInstanceOf(BadCredentialsException.class);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}