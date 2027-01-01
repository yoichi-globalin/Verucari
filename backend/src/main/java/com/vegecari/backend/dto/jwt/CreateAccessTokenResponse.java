package com.vegecari.backend.dto.jwt;

import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Setter
@RequiredArgsConstructor
public class CreateAccessTokenResponse {
    final private String accessToken;
}
