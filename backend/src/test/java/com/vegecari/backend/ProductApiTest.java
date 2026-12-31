package com.vegecari.backend;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Order;
import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.ProductImage;
import com.vegecari.backend.domain.ProductReason;
import com.vegecari.backend.domain.Review;
import com.vegecari.backend.domain.enums.ProductStatus;
import com.vegecari.backend.domain.enums.Reason;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.domain.enums.TradeType;
import com.vegecari.backend.repository.CategoryRepository;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.OrderItemRepository;
import com.vegecari.backend.repository.OrderRepository;
import com.vegecari.backend.repository.ProductImageRepository;
import com.vegecari.backend.repository.ProductReasonRepository;
import com.vegecari.backend.repository.ProductRepository;
import com.vegecari.backend.repository.ReviewRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * (#30) GET /api/v1/products/{productId} 상품 상세 API 테스트
 * - ReviewApiTest와 같은 방식: 서버 전체를 띄우고, 테스트마다 롤백(@Transactional)
 * - 다른 테스트와 겹치지 않게 이메일 · 품목 이름 · 주문 번호에 product-api / 商品API / PAPI를 붙임
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductApiTest {

    private static final String URL = "/api/v1/products/{productId}";

    @Autowired private MockMvc mockMvc;
    @Autowired private MemberRepository memberRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private ProductImageRepository productImageRepository;
    @Autowired private ProductReasonRepository productReasonRepository;

    private Member seller;
    private Product product;              // 정상 상품 (2일 전 수확, 리뷰 있는 농가)
    private Product orderHarvestProduct;  // 주문 후 수확, 리뷰 없는 농가
    private Product hiddenProduct;        // 관리자가 숨긴 상품
    private Product stoppedProduct;       // 판매 중지 상품
    private Product fixedDiscountProduct; // 고정 할인 30%

    @BeforeEach
    void setUp() {
        Member buyer = memberRepository.save(member("product-api-buyer@example.com", "山田 太郎", Role.USER));
        seller = memberRepository.save(member("product-api-seller@example.com", "佐藤 花子", Role.SELLER));
        Member sellerWithoutReview = memberRepository.save(member("product-api-seller2@example.com", "高橋 次郎", Role.SELLER));
        Category category = categoryRepository.save(Category.builder().name("商品API用きゅうり").sortOrder(98).build());

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        product = productRepository.save(product(seller, category, today.minusDays(2)));
        orderHarvestProduct = productRepository.save(product(sellerWithoutReview, category, null));
        hiddenProduct = productRepository.save(product(seller, category, today));
        ReflectionTestUtils.setField(hiddenProduct, "visible", false); // 숨김 메서드는 05-A에서 추가 예정
        stoppedProduct = productRepository.save(product(seller, category, today));
        ReflectionTestUtils.setField(stoppedProduct, "status", ProductStatus.STOPPED); // 판매 중지 메서드는 화면 13에서
        fixedDiscountProduct = productRepository.save(product(seller, category, today));
        ReflectionTestUtils.setField(fixedDiscountProduct, "fixedDiscountRate", 30); // 고정 할인 30%

        // 정상 상품의 사진 2장 · 규격외 사유 2개
        productImageRepository.save(ProductImage.builder().product(product).imageUrl("https://example.com/p-1.jpg").build());
        productImageRepository.save(ProductImage.builder().product(product).imageUrl("https://example.com/p-2.jpg").build());
        productReasonRepository.save(ProductReason.builder().product(product).reason(Reason.BENT).build());
        productReasonRepository.save(ProductReason.builder().product(product).reason(Reason.SCAR).build());

        // 농가 리뷰 3개: 별점 4 · 5, 숨긴 리뷰 1 → 평균 4.5, 개수 2
        Order order = orderRepository.save(order(buyer, seller));
        int[] ratings = {4, 5, 1};
        for (int i = 0; i < ratings.length; i++) {
            Review review = Review.builder()
                    .member(buyer).orderItem(orderItemRepository.save(orderItem(order, product)))
                    .seller(seller).rating(ratings[i]).content("レビュー" + i)
                    .build();
            if (i == 2) {
                ReflectionTestUtils.setField(review, "visible", false);
            }
            reviewRepository.save(review);
        }
    }

    @Test
    @DisplayName("정상 상품: 상품 · 농가 정보, 평균 별점(숨김 제외), 자동 할인 가격, 사진 · 사유")
    void detail() throws Exception {
        mockMvc.perform(get(URL, product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(product.getId().intValue()))
                .andExpect(jsonPath("$.name").value("曲がりきゅうり"))
                .andExpect(jsonPath("$.categoryName").value("商品API用きゅうり"))
                .andExpect(jsonPath("$.weightGram").value(500))
                .andExpect(jsonPath("$.stock").value(10))
                .andExpect(jsonPath("$.description").value("少し曲がっています"))
                // 농가
                .andExpect(jsonPath("$.sellerId").value(seller.getId().intValue()))
                .andExpect(jsonPath("$.sellerName").value("佐藤 花子農園"))
                .andExpect(jsonPath("$.sellerArea").value("千葉県"))
                .andExpect(jsonPath("$.sellerRating").value(4.5))
                .andExpect(jsonPath("$.sellerReviewCount").value(2))
                // 자동 할인: 수확 2일 후 -10% (300 → 270), 내일(3일 후)은 -20%
                .andExpect(jsonPath("$.price").value(270))
                .andExpect(jsonPath("$.originalPrice").value(300))
                .andExpect(jsonPath("$.nextDiscountRate").value(20))
                // 수확일 · 경과일
                .andExpect(jsonPath("$.harvestDate").isString()) // "YYYY-MM-DD"
                .andExpect(jsonPath("$.daysAfterHarvest").value(2))
                // 사진 · 사유 (등록 순), 대표 사진 = 첫 번째
                .andExpect(jsonPath("$.imageUrls").value(contains("https://example.com/p-1.jpg", "https://example.com/p-2.jpg")))
                .andExpect(jsonPath("$.thumbnailUrl").value("https://example.com/p-1.jpg"))
                .andExpect(jsonPath("$.reasons").value(contains("BENT", "SCAR")));
    }

    @Test
    @DisplayName("고정 할인: 수확일과 상관없이 고정 할인율, 내일 할인 안내 없음")
    void fixedDiscount() throws Exception {
        mockMvc.perform(get(URL, fixedDiscountProduct.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(210)) // 300 × 0.7
                .andExpect(jsonPath("$.originalPrice").value(300))
                .andExpect(jsonPath("$.nextDiscountRate").value(nullValue()));
    }

    @Test
    @DisplayName("주문 후 수확 · 리뷰 없는 농가: 수확일 · 경과일 · 별점 null, 리뷰 수 0")
    void orderHarvestAndNoReviews() throws Exception {
        mockMvc.perform(get(URL, orderHarvestProduct.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.harvestDate").value(nullValue()))
                .andExpect(jsonPath("$.daysAfterHarvest").value(nullValue()))
                .andExpect(jsonPath("$.sellerRating").value(nullValue()))
                .andExpect(jsonPath("$.sellerReviewCount").value(0))
                // 할인 없음 (주문 후 수확은 자동 할인 대상 아님), 사진 · 사유 없음
                .andExpect(jsonPath("$.price").value(300))
                .andExpect(jsonPath("$.originalPrice").value(nullValue()))
                .andExpect(jsonPath("$.nextDiscountRate").value(nullValue()))
                .andExpect(jsonPath("$.imageUrls").value(empty()))
                .andExpect(jsonPath("$.thumbnailUrl").value(nullValue()))
                .andExpect(jsonPath("$.reasons").value(empty()));
    }

    @Test
    @DisplayName("없는 상품 · 숨긴 상품 · 판매 중지 상품: 404 NOT_FOUND")
    void notFound() throws Exception {
        for (Long id : new Long[] {999_999L, hiddenProduct.getId(), stoppedProduct.getId()}) {
            mockMvc.perform(get(URL, id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @Test
    @DisplayName("상품 번호가 숫자가 아니면 400 INVALID_INPUT")
    void invalidId() throws Exception {
        mockMvc.perform(get(URL, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ===== 테스트 데이터 만들기 =====

    private Member member(String email, String name, Role role) {
        return Member.builder()
                .email(email).password("test-password").name(name).phone("090-0000-0000")
                .address("東京都").addressDetail("1-1").role(role)
                .farmName(role == Role.SELLER ? name + "農園" : null)
                .activityArea(role == Role.SELLER ? "千葉県" : null)
                .build();
    }

    private Product product(Member owner, Category category, LocalDate harvestDate) {
        return Product.builder()
                .seller(owner).category(category).name("曲がりきゅうり")
                .weightGram(500).basePrice(300).stock(10)
                .harvestDate(harvestDate).autoDiscount(true).description("少し曲がっています")
                .build();
    }

    private Order order(Member buyer, Member owner) {
        return Order.builder()
                .member(buyer).seller(owner).orderNumber("PAPI-0001").tradeType(TradeType.DELIVERY)
                .itemsPrice(900).discountPrice(0).shippingFee(500).totalPrice(1400)
                .receiverName(buyer.getName()).receiverPhone("090-0000-0000")
                .address("東京都").addressDetail("1-1")
                .build();
    }

    private OrderItem orderItem(Order order, Product product) {
        return OrderItem.builder()
                .order(order).product(product).productName(product.getName())
                .weightGram(product.getWeightGram()).price(product.getBasePrice()).quantity(1)
                .build();
    }
}
