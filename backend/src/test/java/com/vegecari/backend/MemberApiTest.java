package com.vegecari.backend;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.dto.MemberSignUpRequest;
import com.vegecari.backend.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    @BeforeEach
    public void setUpMockMvc(){
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .build();
        memberRepository.deleteAll();
    }

    // test
    @DisplayName("sign up test")
    @Test
    public void signUp() throws Exception{
        final String url = "/members";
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
}
