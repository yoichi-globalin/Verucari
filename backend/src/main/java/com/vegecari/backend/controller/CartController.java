package com.vegecari.backend.controller;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.dto.cart.CartAddRequestDto;
import com.vegecari.backend.dto.cart.CartModifyRequestDto;
import com.vegecari.backend.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.vegecari.backend.dto.cart.CartResponseDto;
import org.springframework.web.bind.annotation.GetMapping;

// HTTP 요청을 받고 응답을 반환하는 REST 컨트롤러로 등록
@RestController

// 이 클래스의 모든 API 주소 앞에 붙는 공통 경로
@RequestMapping("/api/v1/cart")

// final 필드인 cartService를 주입받는 생성자를 자동 생성
@RequiredArgsConstructor
public class CartController {

    // DB 조회·재고 검사·저장 등의 처리를 Service에 맡기기 위해 사용
    private final CartService cartService;

    /**
     * GET /api/v1/cart
     * 본인 장바구니의 상품 목록과 결제 예정 금액을 조회한다.
     * 성공하면 200 OK와 응답 DTO를 반환한다.
     */
    @GetMapping
    public ResponseEntity<CartResponseDto> getCart(
            // 인증 정보에 등록된 회원을 받음
            @AuthenticationPrincipal Member member
    ) {
        // 인증 정보가 없으면 Service에서 401로 처리
        Long memberId = member == null ? null : member.getId();

        // Service에서 조회한 결과를 JSON 응답으로 반환
        return ResponseEntity.ok(cartService.getCart(memberId));
    }

    /**
     * POST /api/v1/cart/items
     * 상품을 장바구니에 담는다.
     * 이미 담긴 상품이면 Service에서 기존 수량에 더한다.
     * 성공하면 본문 없이 201 Created를 반환한다.
     */
    @PostMapping("/items")
    public ResponseEntity<Void> addCartItem(

            // 인증 정보에 등록된 Member 객체를 받음
            @AuthenticationPrincipal Member member,

            // JSON을 DTO로 변환하고 DTO의 검증 조건을 검사
            @Valid @RequestBody CartAddRequestDto request
    ) {
        Long memberId = member == null ? null : member.getId();
        cartService.addCartItem(memberId, request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /**
     * PATCH /api/v1/cart/items/{cartItemId}
     * 본인 장바구니 항목의 수량을 요청한 값으로 변경한다.
     * 성공하면 본문 없이 204 No Content를 반환한다.
     */
    @PatchMapping("/items/{cartItemId}")
    public ResponseEntity<Void> modifyCartItem(

            // 인증 정보에 등록된 회원을 받음
            @AuthenticationPrincipal Member member,

            // URL의 {cartItemId} 값을 받음
            @PathVariable("cartItemId") Long cartItemId,

            // 변경할 quantity를 JSON으로 받고 입력값 검증 실행
            @Valid @RequestBody CartModifyRequestDto request
    ) {
        Long memberId = member == null ? null : member.getId();
        cartService.modifyCartItem(memberId, cartItemId, request);
        return ResponseEntity.noContent().build();
    }

    /**
     * DELETE /api/v1/cart/items/{cartItemId}
     * 본인 장바구니에서 지정한 항목을 삭제한다.
     * 요청 본문은 받지 않는다.
     * 성공하면 본문 없이 204 No Content를 반환한다.
     */
    @DeleteMapping("/items/{cartItemId}")
    public ResponseEntity<Void> deleteCartItem(

            // 인증 정보에 등록된 회원을 받음
            @AuthenticationPrincipal Member member,

            // URL에서 삭제할 장바구니 항목 ID를 받음
            @PathVariable("cartItemId") Long cartItemId
    ) {
        Long memberId = member == null ? null : member.getId();
        cartService.deleteCartItem(memberId, cartItemId);
        return ResponseEntity.noContent().build();
    }
}