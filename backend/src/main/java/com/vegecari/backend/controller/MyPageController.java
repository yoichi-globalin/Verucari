package com.vegecari.backend.controller;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.dto.member.MyPageResponseDto;
import com.vegecari.backend.service.MyPageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 화면 09 마이페이지 */
@RestController
@RequestMapping("/api/v1/members/me")
@RequiredArgsConstructor
public class MyPageController {

    private final MyPageService myPageService;

    /**
     * GET /api/v1/members/me/mypage
     * 로그인한 회원의 정보(이름 · 이메일 · 권한)와 구한 채소 집계를 돌려준다. 성공하면 200 OK.
     */
    @GetMapping("/mypage")
    public ResponseEntity<MyPageResponseDto> getMyPage(
            // 로그인한 회원 (Member가 UserDetails라서 그대로 받는다). 로그인하지 않았으면 null
            @AuthenticationPrincipal Member member
    ) {
        // 로그인 정보가 없으면 Service에서 401로 처리
        Long memberId = member == null ? null : member.getId();

        return ResponseEntity.ok(myPageService.getMyPage(memberId));
    }
}
