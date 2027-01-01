package com.vegecari.backend.controller;

import com.vegecari.backend.config.jwt.AuthUser;
import com.vegecari.backend.config.jwt.JwtProvider;
import com.vegecari.backend.config.jwt.TokenType;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.RefreshToken;
import com.vegecari.backend.dto.MemberSignUpRequest;
import com.vegecari.backend.dto.MemberSignUpResponse;
import com.vegecari.backend.dto.member.LoginRequest;
import com.vegecari.backend.dto.member.LoginResponse;
import com.vegecari.backend.dto.member.MemberEmailCheckRequest;
import com.vegecari.backend.service.JwtService;
import com.vegecari.backend.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController
@RequiredArgsConstructor
@Slf4j
public class MemberApiController {
    private final MemberService memberService;
    private final JwtProvider jwtProvider;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/signup")
    public ResponseEntity<MemberSignUpResponse> signUp(@Valid @RequestBody MemberSignUpRequest memberSignUpRequest) {
        MemberSignUpResponse memberSignUpResponse = memberService.saveUser(memberSignUpRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(memberSignUpResponse);
    }

    @PostMapping("/members/email-check")
    public ResponseEntity<Boolean> emailCheck(@Valid @RequestBody MemberEmailCheckRequest emailCheckRequest){
        return ResponseEntity.status(HttpStatus.OK)
                .body(memberService.isThisEmailExist(emailCheckRequest.getEmail()));
    }

    @PostMapping("/login")
    @Transactional
    public ResponseEntity<LoginResponse> login(@RequestBody @Valid LoginRequest request) {
        Member member = memberService.findByEmail(request.getEmail());
        Instant expiresAt = Instant.now().plus(jwtProvider.getRefreshTokenExpiredAt());

        if (!passwordEncoder.matches(request.getPassword(), member.getPassword())) {
            throw new BadCredentialsException("비밀번호가 올바르지 않습니다.");
        }

        // 로그인 시 액세스 토큰과 리프레시 토큰 생성
        String accessToken = jwtProvider.makeToken(member, TokenType.ACCESS);
        String refreshTokenValue = jwtProvider.makeToken(member, TokenType.REFRESH);

        // 리프리세 엔티티 만들어서 보관. 액세스 토큰 재발급시 필요
        RefreshToken refreshToken = RefreshToken.builder()
                .refreshToken(refreshTokenValue)
                .userId(member.getId())
                .expiresAt(expiresAt)
                .build();
        jwtService.saveNewRefreshToken(refreshToken);

        return ResponseEntity.ok()
                .body(new LoginResponse(accessToken));
    }

    @PostMapping("/logout")
    @Transactional
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthUser authUser) {
        if (authUser == null || authUser.memberId() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        jwtService.deleteByUserId(authUser.memberId());
        return ResponseEntity.ok().build();
    }
}

