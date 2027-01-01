package com.vegecari.backend.dto.member;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public class MemberEmailCheckRequest {
    private final String email;
}
