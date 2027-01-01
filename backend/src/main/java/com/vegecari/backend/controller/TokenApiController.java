package com.vegecari.backend.controller;

import com.vegecari.backend.dto.jwt.CreateAccessTokenRequest;
import com.vegecari.backend.dto.jwt.CreateAccessTokenResponse;
import com.vegecari.backend.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TokenApiController {
    private final JwtService jwtService;

    @PostMapping("/token/access")
    public ResponseEntity<CreateAccessTokenResponse> reissueAccessToken(@RequestBody CreateAccessTokenRequest request) {
        String newAccessToken = jwtService.createNewAccessToken(request.getOldAccessToken());
        return ResponseEntity.ok(new CreateAccessTokenResponse(newAccessToken));
    }

}
