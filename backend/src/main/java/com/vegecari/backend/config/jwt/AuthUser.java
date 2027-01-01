package com.vegecari.backend.config.jwt;

// Principal에 넣을 객체
public record AuthUser(Long memberId, String email) {
}
