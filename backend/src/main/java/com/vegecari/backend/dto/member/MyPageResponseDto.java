package com.vegecari.backend.dto.member;

import com.vegecari.backend.domain.enums.Role;
import lombok.Builder;
import lombok.Getter;

/** 화면 09 마이페이지 첫 화면. 회원 정보 + "구한 채소" 집계. */
@Getter
@Builder
public class MyPageResponseDto {

    private String name;
    private String email;
    private Role role;
    private long totalRescuedGram; // 지금까지 구한 채소 (그램). 합계라 커질 수 있어 long
    private long monthRescuedGram; // 이번 달 구한 채소 (그램)
    private int monthOrderCount; // 이번 달 주문 수
}
