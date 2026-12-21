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
public class MemberSignUpResponse {
    private final Long memberId;
    private final String email;
    private final String name;
    private final Role role;
    private final String phone;
    private final String address;
    private final String addressDetail;
    private final String farmName;
    private final String activityArea;

    public MemberSignUpResponse(Member member){
        this.memberId = member.getId();
        this.email = member.getEmail();
        this.name = member.getName();
        this.role = member.getRole();
        this.phone = member.getPhone();
        this.address = member.getAddress();
        this.addressDetail = member.getAddressDetail();
        this.farmName = member.getFarmName();
        this.activityArea = member.getActivityArea();
    }
}
