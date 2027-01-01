package com.vegecari.backend.dto.jwt;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CreateAccessTokenRequest {
    private final String oldAccessToken;
}
