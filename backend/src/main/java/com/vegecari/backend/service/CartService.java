package com.vegecari.backend.service;

import com.vegecari.backend.domain.CartItem;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.dto.cart.CartItemResponseDto;
import com.vegecari.backend.dto.cart.CartItemResponseDtoConverter;
import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.repository.CartItemRepository;
import com.vegecari.backend.repository.CartProductImageRepository;
import com.vegecari.backend.repository.CartProductReasonRepository;
import com.vegecari.backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 장바구니 기능을 처리하는 서비스로 Spring에 등록
@Service

// final 필드를 받는 생성자를 자동으로 만들어 Repository를 주입받음
@RequiredArgsConstructor

// 이 클래스의 메서드들을 기본적으로 조회용 트랜잭션으로 실행
@Transactional(readOnly = true)
public class CartService {

    // DB에서 회원의 장바구니 항목들을 조회할 때 사용
    private final CartItemRepository cartItemRepository;

    // 회원 정보와 권한 확인에 사용
    private final MemberRepository memberRepository;

    // 장바구니 상품의 사진 조회에 사용
    private final CartProductImageRepository cartProductImageRepository;

    // 장바구니 상품의 규격외 사유 조회에 사용
    private final CartProductReasonRepository cartProductReasonRepository;

    /**
     * 회원과 권한을 확인한 뒤 장바구니를 조회하고, 응답 DTO 목록을 반환한다.
     */
    public List<CartItemResponseDto> getLoggedInMemberCartItems(
            Long loggedInMemberId
    ) {
        // 회원 ID가 없거나 올바르지 않으면 401 처리
        if (loggedInMemberId == null || loggedInMemberId < 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // DB에 없는 회원이면 401 처리
        Member loggedInMember = memberRepository.findById(loggedInMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        // 관리자는 장바구니를 이용할 수 없으므로 403 처리
        if (loggedInMember.getRole() == Role.ADMIN) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // ① 회원의 장바구니 항목 조회
        List<CartItem> cartItems =
                cartItemRepository.findAllByMember_Id(loggedInMemberId);

        // 장바구니가 비어 있으면 빈 목록 반환
        if (cartItems.isEmpty()) {
            return List.of();
        }

        // ② 담긴 상품들의 ID만 모으기
        List<Long> productIds = cartItems.stream()
                .map(cartItem -> cartItem.getProduct().getId())
                .toList();

        // ③ 사진과 사유를 조회해서 Converter에 전달하고, DTO 목록을 반환
        return CartItemResponseDtoConverter.convertCartItemsToResponseDtos(
                cartItems,
                cartProductImageRepository.findAllByProduct_IdInOrderByIdAsc(productIds),
                cartProductReasonRepository.findAllByProduct_IdInOrderByIdAsc(productIds)
        );
    }
}