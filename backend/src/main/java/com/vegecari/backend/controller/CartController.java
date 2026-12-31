package com.vegecari.backend.controller;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.dto.cart.CartItemResponseDto;
import com.vegecari.backend.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 장바구니 요청을 받는 컨트롤러
@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    /**
     * 로그인한 회원의 장바구니 목록 조회
     * GET /api/v1/cart
     */
    @GetMapping
    public ResponseEntity<List<CartItemResponseDto>> getCartItems(
            // 로그인한 회원 정보. 로그인하지 않았으면 null
            @AuthenticationPrincipal Member loggedInMember
    ) {
        // 로그인하지 않았으면 null을 넘겨서 서비스가 401 처리
        Long loggedInMemberId =
                loggedInMember == null ? null : loggedInMember.getId();

        return ResponseEntity.ok(
                cartService.getLoggedInMemberCartItems(loggedInMemberId)
        );
    }
}