package com.vegecari.backend.service;

import com.vegecari.backend.repository.CartItemRepository;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.ProductImageRepository;
import com.vegecari.backend.repository.ProductReasonRepository;
import com.vegecari.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vegecari.backend.domain.CartItem;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.enums.ProductStatus;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.dto.cart.CartAddRequestDto;
import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.dto.cart.CartModifyRequestDto;

import com.vegecari.backend.domain.enums.Reason;
import com.vegecari.backend.dto.cart.CartItemResponseDto;
import java.util.List;

import com.vegecari.backend.domain.ProductImage;
import com.vegecari.backend.domain.ProductReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import com.vegecari.backend.dto.cart.CartResponseDto;
import java.util.HashSet;
import java.util.Set;

// 장바구니 처리를 담당하는 서비스 객체로 Spring에 등록
@Service

// final 필드를 받는 생성자를 자동 생성하여 Repository를 주입받도록 함
@RequiredArgsConstructor

// 기본 트랜잭션을 조회용으로 설정
// 저장·수정·삭제 메서드에는 @Transactional을 별도로 선언
@Transactional(readOnly = true)
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductReasonRepository productReasonRepository;
    // 상품 재고를 조회하는 공통 서비스
    private final ProductStockService productStockService;

    // TODO(CART_POLICY): 팀의 배송비 규칙이 확정되면 변경
// 임시 규칙: 판매자별 600엔
    private static final int TEMP_SHIPPING_FEE_PER_SELLER = 600;
    /**
     * 장바구니에 상품을 담는다.
     * 같은 상품이 있으면 기존 수량에 요청 수량을 더한다.
     */
    @Transactional
    public void addCartItem(Long memberId, CartAddRequestDto request) {

        // 로그인한 회원 정보가 있는지 확인
        if (memberId == null || memberId < 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 서비스가 직접 호출되는 경우에도 입력값을 검사
        if (request == null
                || request.getProductId() == null
                || request.getProductId() < 1
                || request.getQuantity() == null
                || request.getQuantity() < 1) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 같은 회원의 장바구니 변경 요청이 동시에 처리되지 않도록 잠금 조회
        Member member = memberRepository.findByIdForCartUpdate(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.UNAUTHORIZED));

        // 장바구니는 구매자와 판매자만 이용 가능
        if (member.getRole() != Role.USER
                && member.getRole() != Role.SELLER) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 담으려는 상품 조회
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOT_FOUND));

        // 관리자가 숨긴 상품은 이용할 수 없음
        if (!product.isVisible()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        // 판매 중인 상품인지 확인
        if (product.getStatus() != ProductStatus.ON_SALE) {
            throw new BusinessException(ErrorCode.CART_PRODUCT_UNAVAILABLE);
        }

        // 같은 회원의 장바구니에 동일 상품이 있는지 조회
        CartItem cartItem = cartItemRepository
                .findByMember_IdAndProduct_Id(memberId, product.getId())
                .orElse(null);

        // 합산 과정에서 int 범위를 넘을 수 있어 long으로 계산
        long currentQuantity = cartItem == null ? 0L : cartItem.getQuantity();
        long totalQuantity = currentQuantity + request.getQuantity();

        // 공통 서비스를 통해 DB에서 재고 조회
        int stock = productStockService.getStock(product.getId());

        // 기존 수량과 추가 수량의 합계가 재고를 넘는지 확인
        if (totalQuantity > stock) {
            throw new BusinessException(ErrorCode.CART_OUT_OF_STOCK);
        }

        // 재고가 int이므로 위 검사를 통과한 수량은 int 범위 안에 있음
        int newQuantity = (int) totalQuantity;

        if (cartItem == null) {
            // 처음 담는 상품이면 새로운 장바구니 항목 생성
            cartItem = CartItem.builder()
                    .member(member)
                    .product(product)
                    .quantity(newQuantity)
                    .build();
        } else {
            // 이미 담긴 상품이면 합산한 수량으로 변경
            cartItem.changeQuantity(newQuantity);
        }

        cartItemRepository.save(cartItem);
    }
        /**
         * 로그인한 회원의 장바구니 전체와 결제 예정 금액을 조회한다.
         * 클래스의 읽기 전용 트랜잭션 설정을 사용한다.
         */
        public CartResponseDto getCart(Long memberId){

            // 로그인한 회원 정보 확인
            if (memberId == null || memberId < 1) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED);
            }

            // 조회만 하므로 장바구니 변경용 잠금은 사용하지 않음
            Member member = memberRepository.findById(memberId)
                    .orElseThrow(() ->
                            new BusinessException(ErrorCode.UNAUTHORIZED));

            // 구매자와 판매자만 장바구니 이용 가능
            if (member.getRole() != Role.USER
                    && member.getRole() != Role.SELLER) {
                throw new BusinessException(ErrorCode.FORBIDDEN);
            }

            // 본인의 장바구니 항목과 연결된 상품·판매자 조회
            List<CartItem> cartItems = cartItemRepository
                    .findAllByMember_Id(memberId);

            // 이미지와 규격외 사유를 한 번에 조회할 상품 ID 목록 준비
            List<Long> productIds = new ArrayList<>();

            for (CartItem cartItem : cartItems) {
                productIds.add(cartItem.getProduct().getId());
            }

            // 앞에서 만든 메서드로 상품별 이미지와 사유 목록 준비
            Map<Long, String> thumbnailUrls = loadThumbnailUrls(productIds);
            Map<Long, List<Reason>> reasonsByProductId = loadReasons(productIds);

            // 응답으로 보낼 장바구니 상품 목록
            List<CartItemResponseDto> items = new ArrayList<>();

            // 같은 판매자는 한 번만 집계하기 위해 Set 사용
            Set<Long> sellerIds = new HashSet<>();

            // 곱셈과 합산 중 int 범위를 넘지 않도록 long으로 계산
            long itemsPrice = 0L;
            long discountPrice = 0L;

            for (CartItem cartItem : cartItems) {
                Product product = cartItem.getProduct();

                int basePrice = product.getBasePrice();
                int quantity = cartItem.getQuantity();

                // TODO(CART_POLICY): 자동할인 규칙이 확정되면 이 부분 변경
                // 현재는 autoDiscount 값과 관계없이 기본 가격을 그대로 사용
                int price = basePrice;

                // 임시로 할인하지 않으므로 할인 전 가격 표시는 없음
                Integer originalPrice = null;

                // 할인 전 상품 금액과 할인 금액을 수량만큼 합산
                itemsPrice += (long) basePrice * quantity;
                discountPrice += ((long) basePrice - price) * quantity;

                // 상품 한 항목을 응답 DTO로 변환하여 목록에 추가
                items.add(toCartItemResponseDto(
                        cartItem,
                        price,
                        originalPrice,
                        thumbnailUrls.get(product.getId()),
                        reasonsByProductId.get(product.getId())
                ));

                // 판매자 ID가 같으면 중복으로 추가되지 않음
                sellerIds.add(product.getSeller().getId());
            }

            // TODO(CART_POLICY): 판매자별 배송비 부과 규칙이 확정되면 변경
            // 상품이 없으면 판매자 수도 0이므로 배송비는 0엔
            long shippingFee =
                    (long) sellerIds.size() * TEMP_SHIPPING_FEE_PER_SELLER;

            // 장바구니 전체 상품을 기준으로 결제 예정 금액 계산
            long totalPrice = itemsPrice - discountPrice + shippingFee;

            // DTO의 int 범위를 넘으면 예외를 발생시켜 잘못된 금액 반환 방지
            return CartResponseDto.builder()
                    .items(items)
                    .itemsPrice(Math.toIntExact(itemsPrice))
                    .discountPrice(Math.toIntExact(discountPrice))
                    .shippingFee(Math.toIntExact(shippingFee))
                    .totalPrice(Math.toIntExact(totalPrice))
                    .build();


    }
    /**
     * 본인 장바구니 항목의 수량을 요청한 값으로 변경한다.
     */
    @Transactional
    public void modifyCartItem(
            Long memberId,
            Long cartItemId,
            CartModifyRequestDto request

    ) {

        // 로그인한 회원 정보 확인
        if (memberId == null || memberId < 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 장바구니 항목 ID와 변경할 수량 검사
        if (cartItemId == null
                || cartItemId < 1
                || request == null
                || request.getQuantity() == null
                || request.getQuantity() < 1) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 같은 회원의 장바구니 변경 요청을 순서대로 처리
        Member member = memberRepository.findByIdForCartUpdate(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.UNAUTHORIZED));

        // 구매자와 판매자만 이용 가능
        if (member.getRole() != Role.USER
                && member.getRole() != Role.SELLER) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 항목 ID와 회원 ID를 함께 검사하여 본인 항목만 조회
        CartItem cartItem = cartItemRepository
                .findByIdAndMember_Id(cartItemId, memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOT_FOUND));

        Product product = cartItem.getProduct();

        // 관리자가 숨긴 상품인지 확인
        if (!product.isVisible()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        // 판매 중인 상품인지 확인
        if (product.getStatus() != ProductStatus.ON_SALE) {
            throw new BusinessException(ErrorCode.CART_PRODUCT_UNAVAILABLE);
        }

        int quantity = request.getQuantity();

        // 공통 서비스를 통해 DB에서 재고 조회
        int stock = productStockService.getStock(product.getId());

        // 변경할 수량이 재고를 넘는지 확인
        if (quantity > stock) {
            throw new BusinessException(ErrorCode.CART_OUT_OF_STOCK);
        }

        // 기존 수량을 요청한 수량으로 변경
        cartItem.changeQuantity(quantity);

        cartItemRepository.save(cartItem);
    }

    /**
     * 본인 장바구니에서 지정한 항목을 삭제한다.
     */
    @Transactional
    public void deleteCartItem(Long memberId, Long cartItemId) {

        // 로그인한 회원 정보 확인
        if (memberId == null || memberId < 1) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 삭제할 장바구니 항목 ID 검사
        if (cartItemId == null || cartItemId < 1) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 같은 회원의 장바구니 변경 요청을 순서대로 처리
        Member member = memberRepository.findByIdForCartUpdate(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.UNAUTHORIZED));

        // 구매자와 판매자만 이용 가능
        if (member.getRole() != Role.USER
                && member.getRole() != Role.SELLER) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 본인 소유의 장바구니 항목인지 확인
        CartItem cartItem = cartItemRepository
                .findByIdAndMember_Id(cartItemId, memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOT_FOUND));

        // 장바구니 항목 삭제
        cartItemRepository.delete(cartItem);
    }

    /**
     * 장바구니 상품 한 항목을 조회 응답 DTO로 변환한다.
     * 가격은 별도로 계산된 값을 전달받는다.
     */
    private CartItemResponseDto toCartItemResponseDto(
            CartItem cartItem,
            int price,
            Integer originalPrice,
            String thumbnailUrl,
            List<Reason> reasons
    ) {
        Product product = cartItem.getProduct();
        Member seller = product.getSeller();

        // 농가명이 없으면 판매자 이름을 사용
        String farmName = seller.getFarmName();
        String sellerName = farmName != null && !farmName.isBlank()
                ? farmName
                : seller.getName();

        return CartItemResponseDto.builder()
                .cartItemId(cartItem.getId())
                .productId(product.getId())
                .name(product.getName())
                .thumbnailUrl(thumbnailUrl)
                .weightGram(product.getWeightGram())
                .harvestDate(product.getHarvestDate())
                .reasons(reasons == null ? List.of() : reasons)
                .price(price)
                .originalPrice(originalPrice)
                .stock(product.getStock())
                .quantity(cartItem.getQuantity())
                .sellerName(sellerName)
                .build();
    }
    /**
     * 여러 상품의 이미지 URL을 상품 ID별로 묶는다.
     * 현재는 이미지 ID가 가장 작은 이미지를 대표 이미지로 사용한다.
     */
    private Map<Long, String> loadThumbnailUrls(List<Long> productIds) {

        // 상품 ID를 키로, 이미지 URL을 값으로 저장
        Map<Long, String> thumbnailUrls = new HashMap<>();

        // 장바구니가 비어 있으면 DB 조회 없이 빈 결과 반환
        if (productIds.isEmpty()) {
            return thumbnailUrls;
        }

        // 대상 상품들의 이미지를 이미지 ID 오름차순으로 한 번에 조회
        List<ProductImage> images = productImageRepository
                .findAllByProduct_IdInOrderByIdAsc(productIds);

        for (ProductImage image : images) {
            Long productId = image.getProduct().getId();

            // 같은 상품의 이미지가 여러 장이어도 첫 번째 URL만 저장
            thumbnailUrls.putIfAbsent(productId, image.getImageUrl());
        }

        return thumbnailUrls;
    }

    /**
     * 여러 상품의 규격외 사유를 상품 ID별 목록으로 묶는다.
     */
    private Map<Long, List<Reason>> loadReasons(List<Long> productIds) {

        // 상품 ID를 키로, 해당 상품의 사유 목록을 값으로 저장
        Map<Long, List<Reason>> reasonsByProductId = new HashMap<>();

        // 장바구니가 비어 있으면 DB 조회 없이 빈 결과 반환
        if (productIds.isEmpty()) {
            return reasonsByProductId;
        }

        // 대상 상품들의 규격외 사유를 한 번에 조회
        List<ProductReason> productReasons = productReasonRepository
                .findAllByProduct_IdInOrderByIdAsc(productIds);

        for (ProductReason productReason : productReasons) {
            Long productId = productReason.getProduct().getId();

            // 처음 만나는 상품이면 사유를 담을 빈 목록 생성
            reasonsByProductId.putIfAbsent(productId, new ArrayList<>());

            // 해당 상품의 목록에 규격외 사유 추가
            reasonsByProductId.get(productId).add(productReason.getReason());
        }

        return reasonsByProductId;
    }
}