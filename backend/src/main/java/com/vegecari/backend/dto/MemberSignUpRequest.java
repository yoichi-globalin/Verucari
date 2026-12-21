package com.vegecari.backend.dto;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.enums.Role;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@RequiredArgsConstructor
@Builder
public class MemberSignUpRequest {
    private final String email;
    private final String password;
    private final String name;
    private final String phone;
    private final String address;
    private final String addressDetail;
    private final Role role;
    private final String farmName;
    private final String activityArea;
}
