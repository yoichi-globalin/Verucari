package com.vegecari.backend;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vegecari.backend.domain.CartItem;
import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.ProductImage;
import com.vegecari.backend.domain.ProductReason;
import com.vegecari.backend.domain.enums.Reason;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.repository.CartItemRepository;
import com.vegecari.backend.repository.CartProductImageRepository;
import com.vegecari.backend.repository.CartProductReasonRepository;
import com.vegecari.backend.repository.CategoryRepository;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** GET /api/v1/cart 테스트. 테스트마다 넣은 데이터는 끝나면 롤백된다. */
@SpringBootTest
@Transactional
public class CartApiTest {

    private MockMvc mockMvc;

    @Autowired private WebApplicationContext context;
    @Autowired private MemberRepository memberRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private CartProductImageRepository cartProductImageRepository;
    @Autowired private CartProductReasonRepository cartProductReasonRepository;

    private Member buyer;            // 오이 2팩, 당근 3팩을 담은 회원
    private Member buyerWithoutCart; // 장바구니가 빈 회원
    private Member admin;

    // 각 테스트 직전에 데이터 준비
    @BeforeEach
    public void setUp() {
        // springSecurity(): 로그인한 회원 정보를 컨트롤러까지 전달하기 위해 필요
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        buyer = memberRepository.save(member("cart-buyer@example.com", "山田 太郎", Role.USER));
        buyerWithoutCart = memberRepository.save(member("cart-empty@example.com", "鈴木 一郎", Role.USER));
        admin = memberRepository.save(member("cart-admin@example.com", "管理者", Role.ADMIN));
        Member otherBuyer = memberRepository.save(member("cart-other@example.com", "高橋 次郎", Role.USER));
        Member seller = memberRepository.save(member("cart-seller@example.com", "佐藤 花子", Role.SELLER));

        Category category = categoryRepository.save(
                Category.builder().name("CART用野菜").sortOrder(99).build());

        // 오이: 사진 2장, 사유 2개
        Product cucumber = productRepository.save(product(seller, category, "曲がりきゅうり"));
        cartProductImageRepository.save(image(cucumber, "https://example.com/cucumber-1.jpg"));
        cartProductImageRepository.save(image(cucumber, "https://example.com/cucumber-2.jpg"));
        cartProductReasonRepository.save(reason(cucumber, Reason.BENT));
        cartProductReasonRepository.save(reason(cucumber, Reason.SCAR));

        // 당근: 사진과 사유 없음
        Product carrot = productRepository.save(product(seller, category, "にんじん"));

        cartItemRepository.save(cartItem(buyer, cucumber, 2));
        cartItemRepository.save(cartItem(buyer, carrot, 3));

        // 다른 회원의 장바구니: buyer의 목록에 나오면 안 됨
        cartItemRepository.save(cartItem(otherBuyer, cucumber, 9));
    }

    // 본인이 담은 상품만 수량, 사진, 사유와 함께 조회된다
    @DisplayName("cart list test")
    @Test
    public void cartItems() throws Exception {
        final String url = "/api/v1/cart";

        // with(user(buyer)): buyer로 로그인한 것처럼 요청
        ResultActions resultActions = mockMvc.perform(get(url).with(user(buyer)));

        resultActions
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].name", contains("曲がりきゅうり", "にんじん")))
                .andExpect(jsonPath("$[*].quantity", contains(2, 3)))
                .andExpect(jsonPath("$[0].sellerName").value("佐藤 花子農園"))
                // 첫 번째 사진이 대표 이미지
                .andExpect(jsonPath("$[0].thumbnailUrl").value("https://example.com/cucumber-1.jpg"))
                .andExpect(jsonPath("$[0].reasons", contains("BENT", "SCAR")))
                // 사진이 없으면 null, 사유가 없으면 빈 목록
                .andExpect(jsonPath("$[1].thumbnailUrl").value(nullValue()))
                .andExpect(jsonPath("$[1].reasons", empty()));
    }

    // 장바구니가 비어 있으면 빈 목록
    @DisplayName("empty cart test")
    @Test
    public void emptyCart() throws Exception {
        final String url = "/api/v1/cart";

        ResultActions resultActions = mockMvc.perform(get(url).with(user(buyerWithoutCart)));

        resultActions
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    // 로그인하지 않으면 401
    @DisplayName("cart without login test")
    @Test
    public void withoutLogin() throws Exception {
        final String url = "/api/v1/cart";

        ResultActions resultActions = mockMvc.perform(get(url));

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // 관리자는 403
    @DisplayName("cart admin forbidden test")
    @Test
    public void adminForbidden() throws Exception {
        final String url = "/api/v1/cart";

        ResultActions resultActions = mockMvc.perform(get(url).with(user(admin)));

        resultActions
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    // ---------- 테스트 데이터 만드는 메서드 ----------

    private Member member(String email, String name, Role role) {
        return Member.builder()
                .email(email).password("test-password").name(name).phone("090-0000-0000")
                .address("東京都").addressDetail("1-1").role(role)
                .farmName(role == Role.SELLER ? name + "農園" : null)
                .build();
    }

    private Product product(Member seller, Category category, String name) {
        return Product.builder()
                .seller(seller).category(category).name(name)
                .weightGram(500).basePrice(300).stock(10)
                .autoDiscount(false)
                .build();
    }

    private ProductImage image(Product product, String imageUrl) {
        return ProductImage.builder().product(product).imageUrl(imageUrl).build();
    }

    private ProductReason reason(Product product, Reason reason) {
        return ProductReason.builder().product(product).reason(reason).build();
    }

    private CartItem cartItem(Member member, Product product, int quantity) {
        return CartItem.builder().member(member).product(product).quantity(quantity).build();
    }
}
