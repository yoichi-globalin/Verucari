package com.vegecari.backend.controller;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.dto.MemberSignUpRequest;
import com.vegecari.backend.dto.MemberSignUpResponse;
import com.vegecari.backend.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MemberApiController {
    private final MemberService memberService;

    @PostMapping("/members")
    public ResponseEntity<MemberSignUpResponse> signUp(@Valid @RequestBody MemberSignUpRequest memberSignUpRequest) {
        MemberSignUpResponse memberSignUpResponse = memberService.saveUser(memberSignUpRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(memberSignUpResponse);
    }
}
