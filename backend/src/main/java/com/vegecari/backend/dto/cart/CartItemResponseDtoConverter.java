package com.vegecari.backend.dto.cart;

import com.vegecari.backend.domain.CartItem;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.ProductImage;
import com.vegecari.backend.domain.ProductReason;
import com.vegecari.backend.domain.enums.Reason;

import java.util.ArrayList;
import java.util.List;

// 장바구니 엔티티를 응답 DTO로 변환하는 클래스
public class CartItemResponseDtoConverter {

    /**
     * 장바구니 엔티티 목록을 받아 응답 DTO 목록으로 변환한다.
     */
    public static List<CartItemResponseDto> convertCartItemsToResponseDtos(
            List<CartItem> cartItems,
            List<ProductImage> productImages,
            List<ProductReason> productReasons
    ) {
        // 변환한 DTO들을 담을 빈 목록 생성
        List<CartItemResponseDto> cartItemResponseDtos = new ArrayList<>();

        // 장바구니 항목을 하나씩 꺼내 변환
        for (CartItem cartItem : cartItems) {

            CartItemResponseDto cartItemResponseDto =
                    convertCartItemToResponseDto(cartItem, productImages, productReasons);

            // 변환한 DTO를 목록에 추가
            cartItemResponseDtos.add(cartItemResponseDto);
        }

        // 완성된 DTO 목록 반환
        return cartItemResponseDtos;
    }

    /**
     * 장바구니 엔티티 하나를 응답 DTO 하나로 변환한다.
     */
    private static CartItemResponseDto convertCartItemToResponseDto(
            CartItem cartItem,
            List<ProductImage> productImages,
            List<ProductReason> productReasons
    ) {
        // 장바구니 항목에 연결된 상품
        Product cartProduct = cartItem.getProduct();

        // 상품을 판매하는 회원
        Member productSeller = cartProduct.getSeller();

        // 농가명이 없으면 판매자 이름 사용
        String sellerFarmName = productSeller.getFarmName();

        String sellerDisplayName =
                sellerFarmName != null && !sellerFarmName.isBlank()
                        ? sellerFarmName
                        : productSeller.getName();

        // 이 상품의 첫 번째 사진을 대표 이미지로 사용 (없으면 null)
        String thumbnailUrl = null;
        for (ProductImage productImage : productImages) {
            if (productImage.getProduct().getId().equals(cartProduct.getId())) {
                thumbnailUrl = productImage.getImageUrl();
                break;
            }
        }

        // 이 상품의 규격외 사유 모으기 (없으면 빈 목록)
        List<Reason> reasons = new ArrayList<>();
        for (ProductReason productReason : productReasons) {
            if (productReason.getProduct().getId().equals(cartProduct.getId())) {
                reasons.add(productReason.getReason());
            }
        }

        // 필요한 데이터를 담아 DTO 생성
        return CartItemResponseDto.builder()
                .cartItemId(cartItem.getId())
                .productId(cartProduct.getId())
                .name(cartProduct.getName())
                .thumbnailUrl(thumbnailUrl)
                .weightGram(cartProduct.getWeightGram())
                .harvestDate(cartProduct.getHarvestDate())
                .reasons(reasons)
                .stock(cartProduct.getStock())
                .sellerName(sellerDisplayName)
                .quantity(cartItem.getQuantity())

                // TODO: 가격 계산 결과 연결
                .build();
    }
}