package com.vegecari.backend.mypage;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Order;
import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.domain.enums.TradeType;
import com.vegecari.backend.repository.CategoryRepository;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.OrderItemRepository;
import com.vegecari.backend.repository.OrderRepository;
import com.vegecari.backend.repository.ProductRepository;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 화면 09 마이페이지 API 테스트. 진짜 서버를 띄우지 않고 MockMvc로 요청을 보내 응답을 확인한다.
 * 테스트마다 DB를 비우고 회원 · 상품 · 주문을 새로 넣는다.
 * .with(user(회원))은 "이 회원이 로그인했다"고 치고 요청을 보낸다는 뜻이다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MyPageApiTest {

    private static final String URL = "/api/v1/members/me/mypage";

    /** 테스트가 남긴 데이터를 지우는 순서. 다른 테이블이 가리키는 쪽(회원 등)을 나중에 지워야 한다. */
    private static final List<String> TABLES = List.of(
            "review_image", "review", "order_item", "orders", "cart_item",
            "product_image", "product_reason", "product", "category", "member");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderItemRepository orderItemRepository;

    private Member buyer;   // 로그인해서 마이페이지를 보는 회원
    private Member seller;
    private Product tomato; // 500g
    private Product cucumber; // 1000g
    private int orderSeq;

    @BeforeEach
    void setUp() {
        clearTables();

        buyer = saveMember("yamada@example.com", "山田", Role.USER);
        seller = saveMember("tanaka@example.com", "田中", Role.SELLER);

        Category category = categoryRepository.save(Category.builder().name("野菜").sortOrder(1).build());
        tomato = saveProduct(category, "トマト", 500);
        cucumber = saveProduct(category, "きゅうり", 1000);
    }

    @AfterEach
    void tearDown() {
        clearTables(); // 다른 테스트에 데이터가 남지 않게
    }

    @DisplayName("회원 정보와 구한 채소 집계를 돌려준다")
    @Test
    void getMyPage() throws Exception {
        // 주문 1: トマト 500g × 2 + きゅうり 1000g × 1 = 2000g
        Order first = saveOrder(buyer);
        saveOrderItem(first, tomato, 2);
        saveOrderItem(first, cucumber, 1);
        // 주문 2: トマト 500g × 1 = 500g
        Order second = saveOrder(buyer);
        saveOrderItem(second, tomato, 1);

        mockMvc.perform(get(URL).with(user(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("山田"))
                .andExpect(jsonPath("$.email").value("yamada@example.com"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.totalRescuedGram").value(2500))
                .andExpect(jsonPath("$.monthRescuedGram").value(2500))
                .andExpect(jsonPath("$.monthOrderCount").value(2));
    }

    @DisplayName("취소한 주문은 세지 않는다")
    @Test
    void excludeCanceledOrder() throws Exception {
        Order kept = saveOrder(buyer);
        saveOrderItem(kept, tomato, 1); // 500g
        Order canceled = saveOrder(buyer);
        saveOrderItem(canceled, cucumber, 3); // 3000g 이지만 취소
        // Order에 아직 상태를 바꾸는 메서드가 없어서 DB를 직접 고친다.
        jdbcTemplate.update("UPDATE orders SET status = 'CANCELED' WHERE id = ?", canceled.getId());

        mockMvc.perform(get(URL).with(user(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRescuedGram").value(500))
                .andExpect(jsonPath("$.monthRescuedGram").value(500))
                .andExpect(jsonPath("$.monthOrderCount").value(1));
    }

    @DisplayName("지난달 주문은 누적에만 들어가고 이번 달에는 들어가지 않는다")
    @Test
    void lastMonthOrderCountsOnlyInTotal() throws Exception {
        Order thisMonth = saveOrder(buyer);
        saveOrderItem(thisMonth, tomato, 1); // 500g
        Order lastMonth = saveOrder(buyer);
        saveOrderItem(lastMonth, cucumber, 2); // 2000g
        // 주문 시각(created_at)은 저장할 때 자동으로 "지금"이 들어가므로, 지난달 15일로 직접 고친다.
        LocalDateTime lastMonth15th = YearMonth.now(ZoneId.of("Asia/Tokyo")).minusMonths(1).atDay(15).atTime(12, 0);
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE id = ?", lastMonth15th, lastMonth.getId());

        mockMvc.perform(get(URL).with(user(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRescuedGram").value(2500))
                .andExpect(jsonPath("$.monthRescuedGram").value(500))
                .andExpect(jsonPath("$.monthOrderCount").value(1));
    }

    @DisplayName("다른 회원의 주문은 세지 않는다")
    @Test
    void excludeOtherMembersOrder() throws Exception {
        Member other = saveMember("sato@example.com", "佐藤", Role.USER);
        Order othersOrder = saveOrder(other);
        saveOrderItem(othersOrder, cucumber, 5);

        mockMvc.perform(get(URL).with(user(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRescuedGram").value(0))
                .andExpect(jsonPath("$.monthRescuedGram").value(0))
                .andExpect(jsonPath("$.monthOrderCount").value(0));
    }

    @DisplayName("로그인하지 않으면 401 UNAUTHORIZED")
    @Test
    void notLoggedIn() throws Exception {
        mockMvc.perform(get(URL)) // .with(user(...)) 없이 요청
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @DisplayName("로그인은 했지만 회원이 DB에 없으면 401 UNAUTHORIZED")
    @Test
    void memberNotFound() throws Exception {
        clearTables(); // 로그인한 회원까지 지운다 (탈퇴한 경우)

        mockMvc.perform(get(URL).with(user(buyer)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // ---- 테스트 데이터를 만드는 도우미 ----

    private void clearTables() {
        TABLES.forEach(table -> jdbcTemplate.update("DELETE FROM " + table));
    }

    private Member saveMember(String email, String name, Role role) {
        return memberRepository.save(Member.builder()
                .email(email)
                .password("test-password")
                .name(name)
                .phone("090-0000-0000")
                .address("東京都渋谷区")
                .addressDetail("1-2-3")
                .role(role)
                .build());
    }

    private Product saveProduct(Category category, String name, int weightGram) {
        return productRepository.save(Product.builder()
                .seller(seller)
                .category(category)
                .name(name)
                .weightGram(weightGram)
                .basePrice(300)
                .stock(100)
                .build());
    }

    private Order saveOrder(Member member) {
        orderSeq++;
        return orderRepository.save(Order.builder()
                .member(member)
                .seller(seller)
                .orderNumber("20261222-%04d".formatted(orderSeq))
                .tradeType(TradeType.DELIVERY)
                .itemsPrice(300)
                .discountPrice(0)
                .shippingFee(0)
                .totalPrice(300)
                .receiverName(member.getName())
                .receiverPhone("090-0000-0000")
                .address("東京都渋谷区")
                .addressDetail("1-2-3")
                .build());
    }

    private void saveOrderItem(Order order, Product product, int quantity) {
        orderItemRepository.save(OrderItem.builder()
                .order(order)
                .product(product)
                .productName(product.getName())
                .weightGram(product.getWeightGram())
                .price(product.getBasePrice())
                .quantity(quantity)
                .build());
    }
}
