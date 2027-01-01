package com.vegecari.backend.service;

import com.vegecari.backend.config.jwt.JwtProvider;
import com.vegecari.backend.config.jwt.TokenType;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.RefreshToken;
import com.vegecari.backend.repository.RefreshTokenRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class JwtService {
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final MemberService memberService;

    // 새 액세스 토큰 발급
    public String createNewAccessToken(String oldAccessToken) {
        Long userId = jwtProvider.getUserId(oldAccessToken);

        RefreshToken userRefreshToken = refreshTokenRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 리프레시 토큰입니다."));

        Member user = memberService.findById(userRefreshToken.getUserId());

        return jwtProvider.makeToken(user, TokenType.ACCESS);
    }

    public void saveNewRefreshToken(RefreshToken refreshToken){
        refreshTokenRepository.save(refreshToken);
    }

    public void deleteByRefreshToken(String refreshToken){
        refreshTokenRepository.deleteByRefreshToken(refreshToken);
    }

    @Transactional
    public void deleteByUserId(Long userId){
        refreshTokenRepository.findByUserId(userId)
                .ifPresent(refreshToken -> {
                    refreshTokenRepository.delete(refreshToken);
                    refreshTokenRepository.flush();
                });
    }

    public String extractRole(String accessToken) {
        Claims claims = jwtProvider.parseAndValidate(accessToken);
        return claims.get("role", String.class);
    }
}
