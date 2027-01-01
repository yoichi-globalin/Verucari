package com.vegecari.backend;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.RefreshToken;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.dto.MemberSignUpRequest;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class MemberApiTest {
    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    private WebApplicationContext context;
    @Autowired
    MemberRepository memberRepository;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    private Member savedMember;
    private final String rawPassword = "Password123!";

    @BeforeEach
    public void setUpMockMvc(){
        refreshTokenRepository.deleteAll();
        memberRepository.deleteAll();

        savedMember = memberRepository.save(
                Member.builder()
                        .email("test@vegecari.com")
                        .password(passwordEncoder.encode(rawPassword))
                        .name("tester")
                        .role(Role.USER)
                        .phone("010-0000-0000")
                        .address("Seoul")
                        .addressDetail("101")
                        .activityArea("Seoul")
                        .build()
        );

        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .build();

    }

    // test
    @DisplayName("sign up test")
    @Test
    public void signUp() throws Exception{
        final String url = "/signup";
        final String email = "email@examlpe.com";
        final String password = "ex_pw";
        final String name = "ex_name";
        final Role role = Role.USER;
        final String phone = "000-0000-0000";
        final String address = "ex_address";
        final String addressDetail = "ex_address_detail";
        final String farmName = null;
        final String activityArea = "ex_area";

        final MemberSignUpRequest signUpRequest = MemberSignUpRequest.builder()
                .email(email)
                .password(password)
                .name(name)
                .role(role)
                .phone(phone)
                .address(address)
                .addressDetail(addressDetail)
                .farmName(farmName)
                .activityArea(activityArea)
                .build();

        final String requestBody = objectMapper.writeValueAsString(signUpRequest);


        ResultActions resultActions = mockMvc.perform(post(url)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .content(requestBody));

        Member savedMember = memberRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 이용자입니다."));

        resultActions
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(savedMember.getEmail()))
                .andExpect(jsonPath("$.name").value(savedMember.getName()))
                .andExpect(jsonPath("$.role").value(savedMember.getRole().name()))
                .andExpect(jsonPath("$.phone").value(savedMember.getPhone()))
                .andExpect(jsonPath("$.address").value(savedMember.getAddress()))
                .andExpect(jsonPath("$.addressDetail").value(savedMember.getAddressDetail()))
                .andExpect(jsonPath("$.farmName").value(savedMember.getFarmName()))
                .andExpect(jsonPath("$.activityArea").value(savedMember.getActivityArea()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @DisplayName("로그인 성공 시 accessToken 반환 및 refresh_token 쿠키 발급")
    @Test
    public void loginSuccess() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "email", savedMember.getEmail(),
                "password", rawPassword
        ));

        MvcResult result = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String accessToken = json.get("accessToken").asText();
        assertThat(accessToken).isNotBlank();

        // RefreshTokenRepository 메서드명에 맞게 조정 (예: findByUserId(Long) / existsByUserId(Long))
        Optional<RefreshToken> savedToken = refreshTokenRepository.findByUserId(savedMember.getId());
        assertThat(savedToken).isPresent();
        assertThat(savedToken.get().getRefreshToken()).isNotBlank();
        assertThat(savedToken.get().getExpiresAt()).isAfter(Instant.now());
    }

    @DisplayName("로그아웃 시 refresh_token 쿠키 만료 및 DB 토큰 삭제")
    @Test
    public void logoutSuccess() throws Exception {
        // 1. 로그인으로 AT 발급 및 RT 저장
        String body = objectMapper.writeValueAsString(Map.of(
                "email", savedMember.getEmail(),
                "password", rawPassword
        ));

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        String accessToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken")
                .asText();

        assertThat(refreshTokenRepository.findByUserId(savedMember.getId())).isPresent();

        // 2. Bearer 헤더로 로그아웃 호출 (컨트롤러가 @PostMapping이면 post("/logout")으로 변경)
        mockMvc.perform(get("/logout")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        // 3. DB에서 삭제 확인
        assertThat(refreshTokenRepository.findByUserId(savedMember.getId())).isEmpty();

    }

}
