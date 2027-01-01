package com.vegecari.backend.config.jwt;
import com.vegecari.backend.domain.Member;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.Date;
import java.util.Objects;
import java.util.Set;

import javax.crypto.SecretKey;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Service;

@Service
@Getter
@RequiredArgsConstructor
public class JwtProvider {
    private final JwtProperties jwtProperties;
    private final Duration accessTokenExpiredAt = Duration.ofHours(1);
    private final Duration refreshTokenExpiredAt = Duration.ofHours(14);

    // 서명한 키를 반환
    private SecretKey getSigningKey(){
        byte[] keyBytes = jwtProperties.getSecretKey().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // 토큰 유효성만 확인
    public boolean validToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Claims parseAndValidate(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BadCredentialsException("유효하지 않거나 만료된 토큰입니다.", ex);
        }
    }

    // 토큰 발급, 토큰 타임에 따라 반환 차이 있음
    public String makeToken(Member member, TokenType tokenType){
        Objects.requireNonNull(tokenType, "tokenType must not be null");
        Date now = new Date();
        Duration expiredAt = (tokenType.equals(TokenType.ACCESS))
                ? accessTokenExpiredAt
                : refreshTokenExpiredAt;

        return Jwts.builder()
                .header().add("typ", "JWT").and()
                  .claim("token_type", tokenType)
                .claim("role", member.getRole().name()) // 인가
                .issuer(jwtProperties.getIssuer()) // 발급자
                .issuedAt(now) // 언제 발급되었는지
                .expiration(new Date(now.getTime() + expiredAt.toMillis())) // 만료기간
                .subject(member.getEmail()) // 누구의 토큰인지
                .claim("memberId", member.getId()) // 그 사람의 DB 속 아이디
                .signWith(getSigningKey()) // 서명한 비밀키
                .compact();
    }

    public UsernamePasswordAuthenticationToken getAuthentication(String token) {
        Claims claims = parseAndValidate(token);

        String tokenType = claims.get("token_type", String.class);
        if (!TokenType.ACCESS.name().equals(tokenType)) {
            throw new BadCredentialsException("Invalid token type");
        }

        String role = claims.get("role", String.class);
        String authority = (role == null || role.isBlank())
                ? "ROLE_USER"
                : (role.startsWith("ROLE_") ? role : "ROLE_" + role);

        Set<SimpleGrantedAuthority> authorities =
                Collections.singleton(new SimpleGrantedAuthority(authority));

        AuthUser principal = new AuthUser(claims.get("id", Long.class), claims.getSubject());

        // 필요하면 커스텀 Principal(예: AuthUser(memberId, email, authorities))로 교체
        return new UsernamePasswordAuthenticationToken(principal, token, authorities);
    }

    // 토큰으로부터 유저 id 받기
    public Long getUserId(String token) {
        Claims claims = parseAndValidate(token);
        return claims.get("memberId", Long.class);
    }

}
