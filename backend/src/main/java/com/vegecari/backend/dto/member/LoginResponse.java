package com.vegecari.backend.dto.member;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@RequiredArgsConstructor
public class LoginResponse {
    final private String accessToken;
}
