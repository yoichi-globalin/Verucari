package com.vegecari.backend.dto;

import com.vegecari.backend.domain.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class MemberSignUpRequest {
    String email;
    String password;
    String name;
    String phone;
    String address;
    String addressDetail;
    Role role;
    String farmName;
    String activityArea;
}
