package com.vegecari.backend.cart;

import com.vegecari.backend.domain.CartItem;
import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.repository.CartItemRepository;
import com.vegecari.backend.repository.CategoryRepository;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;

import com.vegecari.backend.domain.enums.ProductStatus;
import org.springframework.test.util.ReflectionTestUtils;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.vegecari.backend.domain.ProductImage;
import com.vegecari.backend.domain.ProductReason;
import com.vegecari.backend.domain.enums.Reason;

import static org.hamcrest.Matchers.containsInAnyOrder;
// 전체 애플리케이션을 불러오고 장바구니 테스트 전용 메모리 DB 사용
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cart-api-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})

// 서버를 직접 켜지 않고 HTTP 요청을 테스트하는 MockMvc 준비
@AutoConfigureMockMvc

// 각 테스트가 끝나면 테스트 데이터를 롤백
@Transactional
class CartApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private EntityManager entityManager;

    private Member buyer;
    private Product product;

    // 각 테스트 실행 전에 필요한 회원·품목·상품 생성
    @BeforeEach
    void setUp() {
        buyer = createMember("cart-buyer@example.com", Role.USER);

        Member seller = createMember(
                "cart-seller@example.com",
                Role.SELLER
        );

        Category category = categoryRepository.save(
                Category.builder()
                        .name("테스트 채소")
                        .sortOrder(1)
                        .build()
        );

        product = productRepository.save(
                Product.builder()
                        .seller(seller)
                        .category(category)
                        .name("테스트 당근")
                        .weightGram(1000)
                        .basePrice(300)
                        .stock(10)
                        .autoDiscount(false)
                        .description("장바구니 테스트 상품")
                        .build()
        );
    }

    @Test
    @DisplayName("상품 담기·수량 합산·수량 변경·삭제가 DB에 반영된다")
    void addModifyAndDeleteCartItem() throws Exception {

        // 1. 상품을 처음 2개 담으면 201 반환
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": %d,
                                  "quantity": 2
                                }
                                """.formatted(product.getId())))
                .andExpect(status().isCreated())
                .andExpect(content().string(""));

        // DB에서 다시 조회하여 수량이 2인지 확인
        CartItem savedItem = reloadCartItem();
        assertThat(savedItem.getQuantity()).isEqualTo(2);

        Long cartItemId = savedItem.getId();

        // 2. 같은 상품을 3개 더 담으면 수량이 5가 되어야 함
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": %d,
                                  "quantity": 3
                                }
                                """.formatted(product.getId())))
                .andExpect(status().isCreated());

        assertThat(reloadCartItem().getQuantity()).isEqualTo(5);

        // 같은 상품은 두 줄로 늘어나지 않고 한 항목으로 유지
        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .hasSize(1);

        // 3. PATCH로 수량을 3으로 지정하면 최종 수량은 3
        mockMvc.perform(patch(
                        "/api/v1/cart/items/{cartItemId}",
                        cartItemId
                )
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantity": 3
                                }
                                """))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertThat(reloadCartItem().getQuantity()).isEqualTo(3);

        // 4. DELETE 요청 후 장바구니 항목이 없어야 함
        mockMvc.perform(delete(
                        "/api/v1/cart/items/{cartItemId}",
                        cartItemId
                )
                        .with(user(buyer)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findById(cartItemId))
                .isEmpty();

        // 장바구니 작업으로 상품 자체나 재고가 바뀌지 않았는지 확인
        Product remainingProduct = productRepository
                .findById(product.getId())
                .orElseThrow();

        assertThat(remainingProduct.getStock()).isEqualTo(10);
    }

    // 변경 내용을 DB에 반영하고 캐시를 비운 다음 다시 조회
    private CartItem reloadCartItem() {
        entityManager.flush();
        entityManager.clear();

        return cartItemRepository
                .findByMember_IdAndProduct_Id(
                        buyer.getId(),
                        product.getId()
                )
                .orElseThrow();
    }

    // 테스트에서 사용할 회원 생성
    private Member createMember(String email, Role role) {
        return memberRepository.save(
                Member.builder()
                        .email(email)
                        .password("test-only-password")
                        .name("테스트 회원")
                        .phone("090-1234-5678")
                        .address("東京都")
                        .addressDetail("テスト住所")
                        .role(role)
                        .farmName(
                                role == Role.SELLER ? "테스트 농가" : null
                        )
                        .build()
        );
    }
    @Test
    @DisplayName("추가 후 총수량이 재고를 넘으면 거절하고 기존 수량을 유지한다")
    void rejectAddWhenTotalQuantityExceedsStock() throws Exception {

        // 재고 10개인 상품을 이미 2개 담은 상태로 준비
        cartItemRepository.saveAndFlush(
                CartItem.builder()
                        .member(buyer)
                        .product(product)
                        .quantity(2)
                        .build()
        );

        // 저장된 값을 DB에서 다시 읽도록 캐시 비우기
        entityManager.clear();

        // 9개 추가 요청: 기존 2개 + 추가 9개 = 11개로 재고 초과
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d,
                              "quantity": 9
                            }
                            """.formatted(product.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("CART_OUT_OF_STOCK"));

        // 실패한 요청 때문에 기존 수량이 바뀌지 않았는지 확인
        assertThat(reloadCartItem().getQuantity()).isEqualTo(2);

        // 같은 상품의 장바구니 항목이 추가로 생기지 않았는지 확인
        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .hasSize(1);

        // 상품 재고도 그대로인지 확인
        Product remainingProduct = productRepository
                .findById(product.getId())
                .orElseThrow();

        assertThat(remainingProduct.getStock()).isEqualTo(10);
    }
    // 0과 -1을 각각 넣어 같은 테스트를 두 번 실행
    @ParameterizedTest(name = "상품 담기 수량이 {0}이면 거절")
    @ValueSource(ints = {0, -1})
    void rejectInvalidAddQuantity(int quantity) throws Exception {

        // 잘못된 수량으로 상품 담기 요청
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d,
                              "quantity": %d
                            }
                            """.formatted(product.getId(), quantity)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));

        // 잘못된 요청으로 장바구니 항목이 생성되지 않았는지 확인
        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .isEmpty();
    }


    // 0과 -1을 각각 넣어 같은 테스트를 두 번 실행
    @ParameterizedTest(name = "변경할 수량이 {0}이면 거절")
    @ValueSource(ints = {0, -1})
    void rejectInvalidModifyQuantity(int quantity) throws Exception {

        // 기존 수량이 2개인 장바구니 항목 준비
        CartItem cartItem = cartItemRepository.saveAndFlush(
                CartItem.builder()
                        .member(buyer)
                        .product(product)
                        .quantity(2)
                        .build()
        );

        Long cartItemId = cartItem.getId();
        entityManager.clear();

        // 수량을 0 또는 -1로 변경 요청
        mockMvc.perform(patch(
                        "/api/v1/cart/items/{cartItemId}",
                        cartItemId
                )
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "quantity": %d
                            }
                            """.formatted(quantity)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));

        // 변경 요청이 거절되어 기존 수량 2개가 유지되는지 확인
        assertThat(reloadCartItem().getQuantity()).isEqualTo(2);
    }
    @Test
    @DisplayName("다른 회원은 장바구니 항목의 수량을 변경할 수 없다")
    void rejectModifyAnotherMembersCartItem() throws Exception {

        // 다른 회원 준비
        Member otherMember = createMember(
                "cart-other@example.com",
                Role.USER
        );

        // buyer의 장바구니에 상품 2개 저장
        CartItem cartItem = cartItemRepository.saveAndFlush(
                CartItem.builder()
                        .member(buyer)
                        .product(product)
                        .quantity(2)
                        .build()
        );

        Long cartItemId = cartItem.getId();
        entityManager.clear();

        // 다른 회원이 buyer의 장바구니 수량을 변경하려고 요청
        mockMvc.perform(patch(
                        "/api/v1/cart/items/{cartItemId}",
                        cartItemId
                )
                        .with(user(otherMember))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "quantity": 3
                            }
                            """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("NOT_FOUND"));

        // 원래 주인의 장바구니 수량이 유지되는지 확인
        CartItem unchangedItem = reloadCartItem();

        assertThat(unchangedItem.getId()).isEqualTo(cartItemId);
        assertThat(unchangedItem.getQuantity()).isEqualTo(2);

        // 요청한 회원의 장바구니에도 항목이 생기지 않았는지 확인
        assertThat(cartItemRepository.findAllByMember_Id(otherMember.getId()))
                .isEmpty();
    }


    @Test
    @DisplayName("다른 회원은 장바구니 항목을 삭제할 수 없다")
    void rejectDeleteAnotherMembersCartItem() throws Exception {

        // 다른 회원 준비
        Member otherMember = createMember(
                "cart-other@example.com",
                Role.USER
        );

        // buyer의 장바구니에 상품 2개 저장
        CartItem cartItem = cartItemRepository.saveAndFlush(
                CartItem.builder()
                        .member(buyer)
                        .product(product)
                        .quantity(2)
                        .build()
        );

        Long cartItemId = cartItem.getId();
        entityManager.clear();

        // 다른 회원이 buyer의 장바구니 항목을 삭제하려고 요청
        mockMvc.perform(delete(
                        "/api/v1/cart/items/{cartItemId}",
                        cartItemId
                )
                        .with(user(otherMember)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("NOT_FOUND"));

        // 삭제되지 않고 원래 항목과 수량이 유지되는지 확인
        CartItem remainingItem = reloadCartItem();

        assertThat(remainingItem.getId()).isEqualTo(cartItemId);
        assertThat(remainingItem.getQuantity()).isEqualTo(2);
    }
    @Test
    @DisplayName("로그인하지 않으면 상품을 담을 수 없다")
    void rejectAddWithoutLogin() throws Exception {

        // 인증 정보가 없는 사용자로 상품 담기 요청
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(anonymous())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d,
                              "quantity": 1
                            }
                            """.formatted(product.getId())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("UNAUTHORIZED"));

        // 요청이 거절되어 장바구니가 생성되지 않았는지 확인
        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .isEmpty();
    }


    @Test
    @DisplayName("관리자는 상품을 장바구니에 담을 수 없다")
    void rejectAddAsAdmin() throws Exception {

        // 관리자 회원 생성
        Member admin = createMember(
                "cart-admin@example.com",
                Role.ADMIN
        );

        // 관리자로 인증한 상태에서 상품 담기 요청
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d,
                              "quantity": 1
                            }
                            """.formatted(product.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code")
                        .value("FORBIDDEN"));

        // 관리자 장바구니에 항목이 생성되지 않았는지 확인
        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findAllByMember_Id(admin.getId()))
                .isEmpty();
    }


    @Test
    @DisplayName("존재하지 않는 상품은 담을 수 없다")
    void rejectAddNonexistentProduct() throws Exception {

        // 테스트 DB에 없는 상품 ID로 요청
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d,
                              "quantity": 1
                            }
                            """.formatted(Long.MAX_VALUE)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("NOT_FOUND"));

        // 장바구니 항목이 생성되지 않아야 함
        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .isEmpty();
    }


    @Test
    @DisplayName("판매 중지된 상품은 담을 수 없다")
    void rejectAddStoppedProduct() throws Exception {

        // 테스트 상품을 판매 중지 상태로 변경하여 DB에 저장
        ReflectionTestUtils.setField(
                product,
                "status",
                ProductStatus.STOPPED
        );

        productRepository.saveAndFlush(product);
        entityManager.clear();

        // 판매 중지 상품 담기 요청
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d,
                              "quantity": 1
                            }
                            """.formatted(product.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("CART_PRODUCT_UNAVAILABLE"));

        // 장바구니 항목이 생성되지 않아야 함
        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .isEmpty();
    }


    @Test
    @DisplayName("관리자가 숨긴 상품은 담을 수 없다")
    void rejectAddHiddenProduct() throws Exception {

        // 테스트 상품을 숨김 상태로 변경하여 DB에 저장
        ReflectionTestUtils.setField(product, "visible", false);

        productRepository.saveAndFlush(product);
        entityManager.clear();

        // 숨김 상품 담기 요청
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d,
                              "quantity": 1
                            }
                            """.formatted(product.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("NOT_FOUND"));

        // 장바구니 항목이 생성되지 않아야 함
        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .isEmpty();
    }
    @Test
    @DisplayName("변경할 수량이 재고를 넘으면 기존 수량을 유지한다")
    void rejectModifyWhenQuantityExceedsStock() throws Exception {

        Long cartItemId = prepareBuyerCartItem();

        // 재고는 10개인데 수량을 11개로 변경 요청
        mockMvc.perform(patch(
                        "/api/v1/cart/items/{cartItemId}",
                        cartItemId
                )
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "quantity": 11
                            }
                            """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("CART_OUT_OF_STOCK"));

        // 요청이 거절되어 기존 수량 2개가 유지되어야 함
        assertThat(reloadCartItem().getQuantity()).isEqualTo(2);
    }


    @Test
    @DisplayName("상품 담기 요청에 상품 ID가 없으면 거절한다")
    void rejectAddWithoutProductId() throws Exception {

        // productId를 보내지 않음
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "quantity": 1
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));

        entityManager.flush();
        entityManager.clear();

        // 잘못된 요청으로 항목이 생성되지 않아야 함
        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .isEmpty();
    }


    @Test
    @DisplayName("상품 담기 요청에 수량이 없으면 거절한다")
    void rejectAddWithoutQuantity() throws Exception {

        // quantity를 보내지 않음
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "productId": %d
                            }
                            """.formatted(product.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));

        entityManager.flush();
        entityManager.clear();

        assertThat(cartItemRepository.findAllByMember_Id(buyer.getId()))
                .isEmpty();
    }


    @Test
    @DisplayName("수량 변경 요청에 수량이 없으면 거절한다")
    void rejectModifyWithoutQuantity() throws Exception {

        Long cartItemId = prepareBuyerCartItem();

        // quantity가 없는 빈 JSON으로 요청
        mockMvc.perform(patch(
                        "/api/v1/cart/items/{cartItemId}",
                        cartItemId
                )
                        .with(user(buyer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));

        assertThat(reloadCartItem().getQuantity()).isEqualTo(2);
    }


    /**
     * buyer의 장바구니에 상품 2개를 저장하고 항목 ID를 반환한다.
     */
    private Long prepareBuyerCartItem() {

        CartItem cartItem = cartItemRepository.saveAndFlush(
                CartItem.builder()
                        .member(buyer)
                        .product(product)
                        .quantity(2)
                        .build()
        );

        Long cartItemId = cartItem.getId();
        entityManager.clear();

        return cartItemId;
    }
    @Test
    @DisplayName("장바구니 상품 목록과 임시 규칙에 따른 결제 예정 금액을 조회한다")
    void getCartWithItems() throws Exception {

        // 기존 도우미 메서드로 상품 2개를 담은 장바구니 준비
        // 테스트 상품은 개당 300엔, 재고 10개
        Long cartItemId = prepareBuyerCartItem();

        // 로그인한 구매자로 장바구니 조회 요청
        mockMvc.perform(get("/api/v1/cart")
                        .with(user(buyer)))
                .andExpect(status().isOk())

                // 상품 목록에 본인이 담은 항목 한 개가 있어야 함
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].cartItemId")
                        .value(cartItemId.intValue()))
                .andExpect(jsonPath("$.items[0].productId")
                        .value(product.getId().intValue()))

                // 상품 정보와 담은 수량 확인
                .andExpect(jsonPath("$.items[0].name")
                        .value("테스트 당근"))
                .andExpect(jsonPath("$.items[0].weightGram").value(1000))
                .andExpect(jsonPath("$.items[0].price").value(300))
                .andExpect(jsonPath("$.items[0].stock").value(10))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].sellerName")
                        .value("테스트 농가"))

                // 등록한 규격외 사유가 없으면 빈 배열 반환
                .andExpect(jsonPath("$.items[0].reasons").isArray())
                .andExpect(jsonPath("$.items[0].reasons").isEmpty())

                // TODO(CART_POLICY): 할인·배송비 규칙 확정 시 기대값 변경
                // 상품 300엔 × 2개 = 600엔
                .andExpect(jsonPath("$.itemsPrice").value(600))

                // 임시 규칙: 할인 없음, 판매자 한 명의 배송비 600엔
                .andExpect(jsonPath("$.discountPrice").value(0))
                .andExpect(jsonPath("$.shippingFee").value(600))

                // 결제 예정 금액: 600 - 0 + 600 = 1200엔
                .andExpect(jsonPath("$.totalPrice").value(1200));
    }

    @Test
    @DisplayName("빈 장바구니는 빈 상품 목록과 모든 금액을 0으로 반환한다")
    void getEmptyCart() throws Exception {

        // 상품을 담지 않은 구매자로 조회 요청
        mockMvc.perform(get("/api/v1/cart")
                        .with(user(buyer)))
                .andExpect(status().isOk())

                // 상품 목록은 null이 아닌 빈 배열이어야 함
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items").isEmpty())

                // 상품이 없으므로 배송비를 포함한 모든 금액은 0
                .andExpect(jsonPath("$.itemsPrice").value(0))
                .andExpect(jsonPath("$.discountPrice").value(0))
                .andExpect(jsonPath("$.shippingFee").value(0))
                .andExpect(jsonPath("$.totalPrice").value(0));
    }
    @ParameterizedTest
    @DisplayName("임시 배송비는 상품 종류가 아닌 판매자 수를 기준으로 계산한다")
// TODO(CART_POLICY): 배송비 규칙 확정 시 기대값 변경
// 다른 판매자인지, 예상 배송비, 예상 총금액
    @CsvSource({
            "false, 600, 1700",
            "true, 1200, 2300"
    })
    void calculateShippingFeePerSeller(
            boolean differentSeller,
            int expectedShippingFee,
            int expectedTotalPrice
    ) throws Exception {

        // 조건에 따라 다른 판매자를 생성하거나 기존 판매자를 사용
        Member secondSeller = differentSeller
                ? createMember("cart-second-seller@example.com", Role.SELLER)
                : product.getSeller();

        // 개당 500엔인 두 번째 상품 준비
        Product secondProduct = productRepository.save(
                Product.builder()
                        .seller(secondSeller)
                        .category(product.getCategory())
                        .name("테스트 감자")
                        .weightGram(1000)
                        .basePrice(500)
                        .stock(10)
                        .autoDiscount(false)
                        .description("배송비 테스트 상품")
                        .build()
        );

        // 첫 번째 상품: 300엔 × 2개 = 600엔
        cartItemRepository.save(
                CartItem.builder()
                        .member(buyer)
                        .product(product)
                        .quantity(2)
                        .build()
        );

        // 두 번째 상품: 500엔 × 1개 = 500엔
        cartItemRepository.save(
                CartItem.builder()
                        .member(buyer)
                        .product(secondProduct)
                        .quantity(1)
                        .build()
        );

        // 데이터를 DB에 반영하고 다시 조회하도록 캐시 비우기
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/v1/cart")
                        .with(user(buyer)))
                .andExpect(status().isOk())

                // 판매자가 같아도 상품 종류는 두 개
                .andExpect(jsonPath("$.items.length()").value(2))

                // 상품 합계: 600 + 500 = 1100엔
                .andExpect(jsonPath("$.itemsPrice").value(1100))
                .andExpect(jsonPath("$.discountPrice").value(0))

                // 판매자 수에 따른 배송비와 총금액 확인
                .andExpect(jsonPath("$.shippingFee")
                        .value(expectedShippingFee))
                .andExpect(jsonPath("$.totalPrice")
                        .value(expectedTotalPrice));
    }
    @Test
    @DisplayName("로그인하지 않으면 장바구니를 조회할 수 없다")
    void rejectGetCartWithoutLogin() throws Exception {

        // 인증 정보 없이 장바구니 조회
        mockMvc.perform(get("/api/v1/cart")
                        .with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("관리자는 장바구니를 조회할 수 없다")
    void rejectGetCartAsAdmin() throws Exception {

        // 관리자 회원 준비
        Member admin = createMember(
                "cart-get-admin@example.com",
                Role.ADMIN
        );

        // 관리자로 조회하면 403 반환
        mockMvc.perform(get("/api/v1/cart")
                        .with(user(admin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @ParameterizedTest(name = "조회 회원의 역할: {0}")
    @EnumSource(value = Role.class, names = {"USER", "SELLER"})
    @DisplayName("구매자와 판매자는 본인의 장바구니만 조회한다")
    void getOnlyOwnCart(Role role) throws Exception {

        // 조회할 회원을 구매자 또는 판매자로 준비
        Member owner = createMember(
                "cart-owner@example.com",
                role
        );

        // 조회할 회원의 장바구니에는 상품 3개 저장
        CartItem ownItem = cartItemRepository.save(
                CartItem.builder()
                        .member(owner)
                        .product(product)
                        .quantity(3)
                        .build()
        );

        Long ownCartItemId = ownItem.getId();

        // 다른 회원인 buyer의 장바구니에도 상품 2개 저장
        // 이 도우미 메서드에서 DB 반영과 캐시 비우기도 수행
        prepareBuyerCartItem();

        // owner로 조회했을 때 buyer의 항목이 섞이지 않아야 함
        mockMvc.perform(get("/api/v1/cart")
                        .with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].cartItemId")
                        .value(ownCartItemId.intValue()))
                .andExpect(jsonPath("$.items[0].quantity").value(3));
    }
    @Test
    @DisplayName("장바구니 조회 시 대표 이미지와 규격외 사유 목록을 반환한다")
    void getCartWithThumbnailAndReasons() throws Exception {

        // 테스트용 이미지 주소: 실제 이미지를 다운로드하지는 않음
        String firstImageUrl = "https://example.com/carrot-1.jpg";
        String secondImageUrl = "https://example.com/carrot-2.jpg";

        // 첫 번째 이미지 저장
        entityManager.persist(
                ProductImage.builder()
                        .product(product)
                        .imageUrl(firstImageUrl)
                        .build()
        );

        // 같은 상품에 두 번째 이미지도 저장
        entityManager.persist(
                ProductImage.builder()
                        .product(product)
                        .imageUrl(secondImageUrl)
                        .build()
        );

        // 상품의 규격외 사유 두 개 저장
        entityManager.persist(
                ProductReason.builder()
                        .product(product)
                        .reason(Reason.BENT)
                        .build()
        );

        entityManager.persist(
                ProductReason.builder()
                        .product(product)
                        .reason(Reason.SMALL)
                        .build()
        );

        // 장바구니 준비와 함께 DB 반영 및 캐시 비우기 수행
        prepareBuyerCartItem();

        mockMvc.perform(get("/api/v1/cart")
                        .with(user(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))

                // 현재 구현 기준: 이미지 ID가 가장 작은 사진을 사용
                .andExpect(jsonPath("$.items[0].thumbnailUrl")
                        .value(firstImageUrl))

                // 규격외 사유 두 개가 빠짐없이 반환되는지 확인
                // 목록의 순서는 검사하지 않음
                .andExpect(jsonPath("$.items[0].reasons.length()").value(2))
                .andExpect(jsonPath("$.items[0].reasons")
                        .value(containsInAnyOrder("BENT", "SMALL")));
    }
}