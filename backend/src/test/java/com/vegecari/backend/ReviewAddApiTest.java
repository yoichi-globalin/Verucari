package com.vegecari.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Order;
import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.Review;
import com.vegecari.backend.domain.enums.OrderStatus;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.domain.enums.TradeType;
import com.vegecari.backend.repository.CategoryRepository;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.OrderItemRepository;
import com.vegecari.backend.repository.OrderRepository;
import com.vegecari.backend.repository.ProductRepository;
import com.vegecari.backend.repository.ReviewRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * 화면 11 리뷰 작성 API 테스트
 * - GET  /api/v1/order-items/{orderItemId}/review-target (리뷰를 쓸 주문 상품 정보)
 * - POST /api/v1/reviews (리뷰 작성, multipart/form-data)
 *
 * ReviewApiTest와 같은 방식: 서버 전체를 띄우고 MockMvc로 요청, @Transactional로 테스트마다 롤백.
 * .with(user(회원))은 "이 회원이 로그인했다"고 치고 요청을 보낸다는 뜻이다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewAddApiTest {

    private static final String TARGET_URL = "/api/v1/order-items/{orderItemId}/review-target";
    private static final String ADD_URL = "/api/v1/reviews";
    private static final LocalDateTime DELIVERED_AT = LocalDateTime.of(2026, 12, 20, 15, 30);

    @Autowired private MockMvc mockMvc;
    @Autowired private MemberRepository memberRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private ReviewRepository reviewRepository;

    private Member buyer;            // 리뷰를 쓰는 회원
    private Member seller;           // 판매 농가
    private OrderItem deliveredItem; // buyer의 거래 완료 주문 상품 → 리뷰를 쓸 수 있다
    private OrderItem orderedItem;   // buyer의 주문 완료(발송 전) 주문 상품 → 아직 못 쓴다
    private OrderItem othersItem;    // 다른 회원의 거래 완료 주문 상품 → 남의 것이라 못 쓴다

    @BeforeEach
    void setUp() {
        buyer = memberRepository.save(member("review-add-buyer@example.com", "山田 太郎", Role.USER));
        Member other = memberRepository.save(member("review-add-other@example.com", "佐藤 一郎", Role.USER));
        seller = memberRepository.save(member("review-add-seller@example.com", "田中 花子", Role.SELLER));

        Category category = categoryRepository.save(Category.builder().name("レビュー用トマト").sortOrder(98).build());
        Product product = productRepository.save(Product.builder()
                .seller(seller).category(category).name("ふぞろいトマト")
                .weightGram(500).basePrice(300).stock(10)
                .build());

        deliveredItem = saveOrderItem(order(buyer, "RADD-0001", OrderStatus.DELIVERED), product);
        orderedItem = saveOrderItem(order(buyer, "RADD-0002", OrderStatus.ORDERED), product);
        othersItem = saveOrderItem(order(other, "RADD-0003", OrderStatus.DELIVERED), product);
    }

    // ===== 리뷰 대상 조회 =====

    @Test
    @DisplayName("리뷰 대상 조회: 거래 완료된 내 주문 상품이면 200과 상품 정보")
    void getReviewTarget() throws Exception {
        mockMvc.perform(get(TARGET_URL, deliveredItem.getId()).with(user(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderItemId").value(deliveredItem.getId().intValue()))
                .andExpect(jsonPath("$.productName").value("ふぞろいトマト"))
                .andExpect(jsonPath("$.weightGram").value(500))
                .andExpect(jsonPath("$.farmName").value("田中 花子農園"))
                .andExpect(jsonPath("$.deliveredAt").value("2026-12-20T15:30:00"))
                .andExpect(jsonPath("$.thumbnailUrl").doesNotExist()); // 지금은 null
    }

    @Test
    @DisplayName("리뷰 대상 조회: 거래 완료 전이면 403 REVIEW_NOT_ALLOWED")
    void getReviewTargetNotDelivered() throws Exception {
        mockMvc.perform(get(TARGET_URL, orderedItem.getId()).with(user(buyer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REVIEW_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("리뷰 대상 조회: 없는 주문 상품이면 404 NOT_FOUND")
    void getReviewTargetNotFound() throws Exception {
        mockMvc.perform(get(TARGET_URL, 999_999_999L).with(user(buyer)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("리뷰 대상 조회: 다른 회원의 주문 상품이면 404 NOT_FOUND")
    void getReviewTargetOthers() throws Exception {
        mockMvc.perform(get(TARGET_URL, othersItem.getId()).with(user(buyer)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("리뷰 대상 조회: 로그인하지 않으면 401 UNAUTHORIZED")
    void getReviewTargetNotLoggedIn() throws Exception {
        mockMvc.perform(get(TARGET_URL, deliveredItem.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // ===== 리뷰 작성 =====

    @Test
    @DisplayName("리뷰 작성: 201과 reviewId, DB에 주문의 농가로 저장된다")
    void addReview() throws Exception {
        mockMvc.perform(addRequest(deliveredItem.getId(), 5, "甘くておいしかったです。").with(user(buyer)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewId").isNumber());

        List<Review> saved = reviewRepository.findAll().stream()
                .filter(review -> review.getOrderItem().getId().equals(deliveredItem.getId()))
                .toList();
        assertThat(saved).hasSize(1);
        Review review = saved.get(0);
        assertThat(review.getMember().getId()).isEqualTo(buyer.getId());
        assertThat(review.getSeller().getId()).isEqualTo(seller.getId()); // 리뷰의 농가 = 주문의 농가
        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getContent()).isEqualTo("甘くておいしかったです。");
        assertThat(review.isVisible()).isTrue();
    }

    @Test
    @DisplayName("리뷰 작성: 같은 주문 상품에 두 번 쓰면 409 REVIEW_ALREADY_EXISTS")
    void addReviewTwice() throws Exception {
        mockMvc.perform(addRequest(deliveredItem.getId(), 5, "1回目").with(user(buyer)))
                .andExpect(status().isCreated());

        mockMvc.perform(addRequest(deliveredItem.getId(), 4, "2回目").with(user(buyer)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_ALREADY_EXISTS"));
    }

    @Test
    @DisplayName("리뷰 작성: 거래 완료 전이면 403 REVIEW_NOT_ALLOWED")
    void addReviewNotDelivered() throws Exception {
        mockMvc.perform(addRequest(orderedItem.getId(), 5, "まだ届いていません").with(user(buyer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REVIEW_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("리뷰 작성: 없는 주문 상품이면 404 NOT_FOUND")
    void addReviewNotFound() throws Exception {
        mockMvc.perform(addRequest(999_999_999L, 5, "ありません").with(user(buyer)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("리뷰 작성: 다른 회원의 주문 상품이면 404 NOT_FOUND")
    void addReviewOthers() throws Exception {
        mockMvc.perform(addRequest(othersItem.getId(), 5, "他人の注文").with(user(buyer)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("리뷰 작성: 별점이 1~5 밖이면 400과 일본어 안내")
    void addReviewInvalidRating() throws Exception {
        mockMvc.perform(addRequest(deliveredItem.getId(), 9, "おいしい").with(user(buyer)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("評価は1〜5で選択してください。"));
    }

    @Test
    @DisplayName("리뷰 작성: 내용이 비어 있으면 400과 일본어 안내")
    void addReviewBlankContent() throws Exception {
        mockMvc.perform(addRequest(deliveredItem.getId(), 5, "").with(user(buyer)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("レビュー内容を入力してください。"));
    }

    @Test
    @DisplayName("리뷰 작성: request 파트가 없으면 400 INVALID_INPUT")
    void addReviewWithoutRequestPart() throws Exception {
        mockMvc.perform(multipart(ADD_URL).with(user(buyer)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("리뷰 작성: 사진이 같이 오면 400 (사진 저장은 아직 없음), 리뷰도 저장되지 않는다")
    void addReviewWithImage() throws Exception {
        MockMultipartFile image = new MockMultipartFile(
                "images", "tomato.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[] {1, 2, 3});

        mockMvc.perform(addRequest(deliveredItem.getId(), 5, "写真つき").file(image).with(user(buyer)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        assertThat(reviewRepository.existsByOrderItem_Id(deliveredItem.getId())).isFalse();
    }

    @Test
    @DisplayName("리뷰 작성: 로그인하지 않으면 401 UNAUTHORIZED")
    void addReviewNotLoggedIn() throws Exception {
        mockMvc.perform(addRequest(deliveredItem.getId(), 5, "ログインなし"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // ===== 도우미 =====

    /** multipart 요청 만들기: request 파트에 JSON을 넣는다 (프론트가 보내는 모양과 같다) */
    private MockMultipartHttpServletRequestBuilder addRequest(Long orderItemId, int rating, String content) {
        String json = """
                { "orderItemId": %d, "rating": %d, "content": "%s" }
                """.formatted(orderItemId, rating, content);
        MockMultipartFile requestPart = new MockMultipartFile(
                "request", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes(StandardCharsets.UTF_8));
        return multipart(ADD_URL).file(requestPart);
    }

    private Member member(String email, String name, Role role) {
        return Member.builder()
                .email(email).password("test-password").name(name).phone("090-0000-0000")
                .address("東京都").addressDetail("1-1").role(role)
                .farmName(role == Role.SELLER ? name + "農園" : null)
                .activityArea(role == Role.SELLER ? "千葉県" : null)
                .build();
    }

    /** 주문 만들기. Order에 아직 상태를 바꾸는 메서드가 없어서 테스트에서만 필드를 직접 넣는다. */
    private Order order(Member orderer, String orderNumber, OrderStatus status) {
        Order order = Order.builder()
                .member(orderer).seller(seller).orderNumber(orderNumber).tradeType(TradeType.DELIVERY)
                .itemsPrice(300).discountPrice(0).shippingFee(500).totalPrice(800)
                .receiverName(orderer.getName()).receiverPhone("090-0000-0000")
                .address("東京都").addressDetail("1-1")
                .build();
        ReflectionTestUtils.setField(order, "status", status);
        if (status == OrderStatus.DELIVERED) {
            ReflectionTestUtils.setField(order, "deliveredAt", DELIVERED_AT);
        }
        return orderRepository.save(order);
    }

    private OrderItem saveOrderItem(Order order, Product product) {
        return orderItemRepository.save(OrderItem.builder()
                .order(order).product(product).productName(product.getName())
                .weightGram(product.getWeightGram()).price(product.getBasePrice()).quantity(1)
                .build());
    }
}
