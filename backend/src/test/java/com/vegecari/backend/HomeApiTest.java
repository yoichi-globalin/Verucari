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
import com.vegecari.backend.domain.enums.OrderStatus;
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
 * GET /api/home 테스트 (서버 전체를 띄워서 실제 요청 · 응답 JSON 확인)
 * - @Transactional: 테스트가 끝나면 넣은 데이터를 전부 롤백 → 매번 빈 DB에서 시작, 다른 테스트와 안 부딪힘
 * - 이메일 home-…, 품목 「HOME用きゅうり」: 다른 테스트 데이터와 UNIQUE 제약이 겹치지 않게 따로 지음
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HomeApiTest {

    private static final String URL = "/api/home";

    @Autowired private MockMvc mockMvc;
    @Autowired private MemberRepository memberRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductReasonRepository productReasonRepository;
    @Autowired private ProductImageRepository productImageRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;

    // 상품 5개 (설계서 카드 값 사용)
    //  - 曲がりきゅうり     오늘 수확, 280円           → 오늘 수확 목록
    //  - 先が黄色いきゅうり  2일 전, 240円 → 10% 216円 → 할인 목록 (두 번째)
    //  - 小さめきゅうり     3일 전, 400円 → 20% 320円 → 할인 목록 (첫 번째, 수확이 더 오래돼서)
    //  - 割引なしきゅうり    3일 전, 자동 할인 OFF      → 어디에도 안 나옴
    //  - 隠したきゅうり     오늘 수확, 관리자가 숨김    → 어디에도 안 나옴
    //  - 固定割引きゅうり    주문 후 수확, 고정 15%, 500円 → 425円 → 할인 목록 (두 번째)
    // 주문: 이번 달 曲がりきゅうり 1kg × 2 + 先が黄色いきゅうり 0.55kg × 1 = 2.55kg → 버림해서 2.5kg
    //       (반올림이면 2.6kg이 돼서 버림이 맞는지 확인할 수 있다), 취소 주문(1kg × 3)은 빼고 셈
    @BeforeEach
    void setUp() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        Member seller = memberRepository.save(member("home-seller@example.com", "山田", Role.SELLER));
        Member buyer = memberRepository.save(member("home-buyer@example.com", "鈴木", Role.USER));
        Category category = categoryRepository.save(Category.builder().name("HOME用きゅうり").sortOrder(99).build());

        Product bent = productRepository.save(product(seller, category, "曲がりきゅうり", 1000, 280, today, true));
        Product yellow = productRepository.save(product(seller, category, "先が黄色いきゅうり", 550, 240, today.minusDays(2), true));
        productRepository.save(product(seller, category, "小さめきゅうり", 1000, 400, today.minusDays(3), true));
        productRepository.save(product(seller, category, "割引なしきゅうり", 1000, 300, today.minusDays(3), false));
        Product hidden = product(seller, category, "隠したきゅうり", 1000, 300, today, true);
        ReflectionTestUtils.setField(hidden, "visible", false); // 숨김 메서드가 아직 없어서 직접 바꿈
        productRepository.save(hidden);
        productRepository.save(Product.builder()                  // 주문 후 수확 + 고정 15% → 500円이 425円
                .seller(seller).category(category).name("固定割引きゅうり")
                .weightGram(1000).basePrice(500).stock(10)
                .harvestDate(null).autoDiscount(false).fixedDiscountRate(15)
                .build());

        productReasonRepository.save(ProductReason.builder().product(bent).reason(Reason.BENT).build());
        productReasonRepository.save(ProductReason.builder().product(yellow).reason(Reason.SMALL).build());
        productReasonRepository.save(ProductReason.builder().product(yellow).reason(Reason.COLOR).build());
        productImageRepository.save(ProductImage.builder().product(bent).imageUrl("https://example.com/bent-1.jpg").build());
        productImageRepository.save(ProductImage.builder().product(bent).imageUrl("https://example.com/bent-2.jpg").build());

        Order order = orderRepository.save(order(buyer, seller, "HOME-0001"));
        orderItemRepository.save(orderItem(order, bent, 2));
        orderItemRepository.save(orderItem(order, yellow, 1));

        Order canceled = order(buyer, seller, "HOME-0002");
        ReflectionTestUtils.setField(canceled, "status", OrderStatus.CANCELED); // 취소 메서드가 아직 없어서 직접 바꿈
        orderRepository.save(canceled);
        orderItemRepository.save(orderItem(canceled, bent, 3));
    }

    @Test
    @DisplayName("오늘 수확 · 할인 중 목록, 카드 내용, 이번 달 kg")
    void home() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rescuedMonthKg").value(2.5))

                // 오늘 수확: 숨긴 상품은 빠지고 曲がりきゅうり 하나만
                .andExpect(jsonPath("$.todayHarvestProducts[*].name").value(contains("曲がりきゅうり")))
                .andExpect(jsonPath("$.todayHarvestProducts[0].price").value(280))
                .andExpect(jsonPath("$.todayHarvestProducts[0].originalPrice").value(nullValue())) // 할인 아니면 null
                .andExpect(jsonPath("$.todayHarvestProducts[0].discountRate").value(0))
                .andExpect(jsonPath("$.todayHarvestProducts[0].categoryName").value("HOME用きゅうり"))
                .andExpect(jsonPath("$.todayHarvestProducts[0].sellerName").value("山田農園"))
                .andExpect(jsonPath("$.todayHarvestProducts[0].reasons").value(contains("BENT")))
                .andExpect(jsonPath("$.todayHarvestProducts[0].thumbnailUrl").value("https://example.com/bent-1.jpg"))

                // 할인 중: 자동 할인 OFF는 빠지고, 고정 할인은 들어오고, 할인율 높은 순 (20% → 15% → 10%)
                .andExpect(jsonPath("$.discountedProducts[*].name")
                        .value(contains("小さめきゅうり", "固定割引きゅうり", "先が黄色いきゅうり")))
                .andExpect(jsonPath("$.discountedProducts[0].discountRate").value(20))
                .andExpect(jsonPath("$.discountedProducts[0].price").value(320))
                .andExpect(jsonPath("$.discountedProducts[0].originalPrice").value(400))
                .andExpect(jsonPath("$.discountedProducts[0].reasons").value(empty()))          // 사유 없으면 빈 목록
                .andExpect(jsonPath("$.discountedProducts[0].thumbnailUrl").value(nullValue())) // 사진 없으면 null
                .andExpect(jsonPath("$.discountedProducts[1].discountRate").value(15))
                .andExpect(jsonPath("$.discountedProducts[1].price").value(425))
                .andExpect(jsonPath("$.discountedProducts[1].originalPrice").value(500))
                .andExpect(jsonPath("$.discountedProducts[2].discountRate").value(10))
                .andExpect(jsonPath("$.discountedProducts[2].price").value(216))
                .andExpect(jsonPath("$.discountedProducts[2].reasons").value(contains("SMALL", "COLOR")));
    }

    private Member member(String email, String name, Role role) {
        return Member.builder()
                .email(email).password("test-password").name(name).phone("090-0000-0000")
                .address("東京都").addressDetail("1-1").role(role)
                .farmName(role == Role.SELLER ? name + "農園" : null)
                .activityArea(role == Role.SELLER ? "千葉県" : null)
                .build();
    }

    private Product product(Member seller, Category category, String name, int weightGram, int basePrice,
                            LocalDate harvestDate, boolean autoDiscount) {
        return Product.builder()
                .seller(seller).category(category).name(name)
                .weightGram(weightGram).basePrice(basePrice).stock(10)
                .harvestDate(harvestDate).autoDiscount(autoDiscount)
                .build();
    }

    private Order order(Member buyer, Member seller, String orderNumber) {
        return Order.builder()
                .member(buyer).seller(seller).orderNumber(orderNumber).tradeType(TradeType.DELIVERY)
                .itemsPrice(0).discountPrice(0).shippingFee(0).totalPrice(0)
                .receiverName(buyer.getName()).receiverPhone("090-0000-0000")
                .address("東京都").addressDetail("1-1")
                .build();
    }

    private OrderItem orderItem(Order order, Product product, int quantity) {
        return OrderItem.builder()
                .order(order).product(product).productName(product.getName())
                .weightGram(product.getWeightGram()).price(product.getBasePrice()).quantity(quantity)
                .build();
    }
}
