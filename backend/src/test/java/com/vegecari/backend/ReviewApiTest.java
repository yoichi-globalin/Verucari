package com.vegecari.backend;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Order;
import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.Review;
import com.vegecari.backend.domain.ReviewImage;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.domain.enums.TradeType;
import com.vegecari.backend.repository.CategoryRepository;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.OrderItemRepository;
import com.vegecari.backend.repository.OrderRepository;
import com.vegecari.backend.repository.ProductRepository;
import com.vegecari.backend.repository.ReviewImageRepository;
import com.vegecari.backend.repository.ReviewRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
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
 * GET /api/v1/sellers/{sellerId}/reviews API 테스트 (서버 전체를 띄워서 실제 요청 · 응답 JSON 확인)
 * - @Transactional: 테스트마다 넣은 데이터를 끝나면 롤백 (다른 테스트의 deleteAll과 부딪히지 않게)
 */
/*
 * [이 파일의 역할] 프론트가 실제로 받게 될 HTTP 응답(상태 코드 + JSON)을 확인하는 "플레이테스트"
 * - Controller → Service → Repository → DB 전 과정을 한 번에 통과시켜 봄
 * - ReviewRepositoryTest는 "창고지기"만, 이 테스트는 "손님 입장에서 창구에 요청"하는 시험
 *
 * [확인하는 것] 6개
 *   1페이지 내용 · 페이지 정보 / 기본값 / 2페이지 · 사진 없는 리뷰 / 리뷰 없는 농가 / 404 / 400
 *
 * [팀 테스트 방식과 맞춘 점]
 * - @SpringBootTest + @AutoConfigureMockMvc: 팀원 MemberApiTest와 같은 구성
 * - @Transactional: 팀원 MemberApiTest는 시작할 때 memberRepository.deleteAll()을 함.
 *   내 테스트 데이터가 남아 있으면 리뷰 · 주문이 회원을 가리키고 있어서(외래키) 회원을 지울 수 없어 그 테스트가 깨짐
 *   → 테스트마다 롤백해서 아무것도 남기지 않음
 * - 이메일 api-…@example.com, 품목 「API用きゅうり」: 같은 DB를 쓰는 다른 테스트의 데이터와 이름이 겹치면
 *   UNIQUE 제약(이메일 · 품목 이름 · 주문 번호) 때문에 저장이 실패할 수 있어서 따로 지음
 */

// @SpringBootTest: 실제 서버와 똑같이 모든 Bean(Controller, Service, Repository, Security, 예외 처리기)을 띄움
//  - 가장 현실적이지만 가장 느린 테스트 (그래서 세부 검사는 Repository 테스트 · 단위 테스트에서 하고, 여기선 흐름 위주)
@SpringBootTest

// @AutoConfigureMockMvc: 진짜 네트워크 없이 HTTP 요청을 흉내 내는 MockMvc를 준비해 줌
@AutoConfigureMockMvc

// @Transactional (테스트 클래스에 붙이면): 각 테스트가 끝나면 DB 변경을 전부 롤백
//  - MockMvc 요청도 같은 스레드에서 실행돼서, setUp()에서 넣은 (아직 커밋 안 된) 데이터를 API가 볼 수 있음
@Transactional
class ReviewApiTest {

    // 테스트할 주소. {sellerId} 자리는 get(URL, 값)의 두 번째 인자로 채워짐
    private static final String URL = "/api/v1/sellers/{sellerId}/reviews";

    // MockMvc: 가짜 브라우저. perform(get(...))으로 요청을 보내고 andExpect(...)로 응답을 검사
    @Autowired private MockMvc mockMvc;
    @Autowired private MemberRepository memberRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private ReviewImageRepository reviewImageRepository;

    private Member buyer1;
    private Member seller;
    private Member sellerWithoutReview;
    private final List<Review> reviews = new ArrayList<>(); // reviews.get(0) = 1번 리뷰 ... get(6) = 7번 리뷰

    // 각 테스트 직전마다 같은 데이터를 새로 넣음 (끝나면 @Transactional로 롤백되므로 매번 깨끗한 상태에서 시작)
    //  - 회원 4명: 구매자 2(山田 太郎, 鈴木一郎), 판매자 2(리뷰 있는 佐藤 花子 / 리뷰 없는 高橋 次郎)
    //  - 리뷰 7개(6번 숨김), 7번 리뷰에만 사진 2장 · 별점 4 (나머지 별점 5)
    @BeforeEach
    void setUp() {
        buyer1 =memberRepository.save(member("api-buyer1@example.com", "山田 太郎", Role.USER));
        Member buyer2 = memberRepository.save(member("api-buyer2@example.com", "鈴木一郎", Role.USER));
        seller = memberRepository.save(member("api-seller@example.com", "佐藤 花子", Role.SELLER));
        sellerWithoutReview = memberRepository.save(member("api-seller2@example.com", "高橋 次郎", Role.SELLER));

        Category category = categoryRepository.save(Category.builder().name("API用きゅうり").sortOrder(99).build());
        Product product = productRepository.save(product(seller, category));
        Order order1 = orderRepository.save(order(buyer1, seller, "API-0001"));
        Order order2 = orderRepository.save(order(buyer2, seller, "API-0002"));

        // 리뷰 7개: 1~3번 buyer1, 4~7번 buyer2, 6번 숨김. 저장 순서 = 작성 순서
        for (int i = 1; i <= 7; i++) {
            Review review = Review.builder()
                    .member(i <= 3 ? buyer1 : buyer2)
                    .orderItem(orderItemRepository.save(orderItem(i <= 3 ? order1 : order2, product)))
                    .seller(seller).rating(i == 7 ? 4 : 5).content("レビュー" + i)
                    .build();
            if (i == 6) {
                ReflectionTestUtils.setField(review, "visible", false); // 숨김 메서드는 05-A에서 추가 예정
            }
            reviews.add(reviewRepository.save(review));
        }
        reviewImageRepository.save(ReviewImage.builder().review(reviews.get(6)).imageUrl("https://example.com/r7-1.jpg").build());
        reviewImageRepository.save(ReviewImage.builder().review(reviews.get(6)).imageUrl("https://example.com/r7-2.jpg").build());
    }

    // 확인 1: 정상 요청의 응답 JSON 전체 모양
    //  - throws Exception: perform()이 예외를 던질 수 있다고 선언돼 있어서 붙임 (테스트에서는 흔한 방식)
    @Test
    @DisplayName("1페이지: 최신순 5개, 이름 가림, 사진, 페이지 정보가 프론트 Page 모양")
    void firstPage() throws Exception {
        // get(URL, seller.getId()) → GET /api/v1/sellers/{seller의 id}/reviews
        // .param("page", "0")     → ?page=0 (쿼리 값은 문자열로 넣음)
        mockMvc.perform(get(URL, seller.getId()).param("page", "0").param("size", "5"))
                // status().isOk(): HTTP 상태가 200인지
                .andExpect(status().isOk())
                // jsonPath("$.경로"): 응답 JSON에서 값을 찾아 검사. $ = JSON 맨 바깥
                //  - $.content.length(): content 배열의 길이
                //  - $.content[*].reviewId: content 안 모든 항목의 reviewId 목록
                //  - $.content[0].memberName: 첫 번째 항목의 memberName
                //  - contains(...) (Hamcrest): 목록이 이 값들을 이 순서대로 정확히 가지는지
                //  - intValue(): JSON 숫자는 작은 값이면 Integer로 읽혀서 Long id를 int로 맞춰 비교
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.content[*].reviewId").value(contains(
                        idOf(7).intValue(), idOf(5).intValue(), idOf(4).intValue(), idOf(3).intValue(), idOf(2).intValue())))
                // 가장 최신 리뷰(7번) 한 줄 전체
                .andExpect(jsonPath("$.content[0].memberId").value(reviews.get(6).getMember().getId().intValue()))
                .andExpect(jsonPath("$.content[0].memberName").value("購入者 鈴＊＊＊"))
                .andExpect(jsonPath("$.content[0].rating").value(4))
                .andExpect(jsonPath("$.content[0].content").value("レビュー7"))
                .andExpect(jsonPath("$.content[0].imageUrls").value(contains(
                        "https://example.com/r7-1.jpg", "https://example.com/r7-2.jpg")))
                .andExpect(jsonPath("$.content[0].createdAt").isString()) // 숫자 배열이 아니라 ISO 문자열
                // 페이지 정보: types.ts Page<T>와 같은 이름
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.last").value(false));
    }

    // 확인 2: Controller의 @RequestParam(defaultValue = "0" / "5")가 동작하는지 (화면 05는 보통 이 기본값으로 호출)
    @Test
    @DisplayName("page · size를 안 보내면 0페이지 5개")
    void defaultPageAndSize() throws Exception {
        mockMvc.perform(get(URL, seller.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(5));
    }

    // 확인 3: 다음 페이지 + 사진 없는 리뷰는 null이 아니라 [] + 마지막 페이지 표시
    //  - empty() (Hamcrest): 빈 배열인지
    //  - 1번 리뷰 작성자는 山田 太郎 → 공백이 있어서 성 + ＊＊＊
    @Test
    @DisplayName("2페이지: 가장 오래된 1번 리뷰 하나, 사진 없으면 빈 배열, 마지막 페이지")
    void secondPage() throws Exception {
        mockMvc.perform(get(URL, seller.getId()).param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].reviewId").value(idOf(1).intValue()))
                .andExpect(jsonPath("$.content[0].memberName").value("購入者 山田 ＊＊＊"))
                .andExpect(jsonPath("$.content[0].imageUrls").value(empty()))
                .andExpect(jsonPath("$.last").value(true));
    }

    // 확인 4: 판매자는 맞지만 리뷰가 0개 → 오류가 아니라 200 + 빈 목록 (화면에는 「レビューはまだありません」 같은 표시)
    //  - 이때 Service는 사진 조회 쿼리를 보내지 않음 (loadImageUrls의 isEmpty 검사)
    @Test
    @DisplayName("리뷰가 없는 판매자: 200 빈 목록")
    void sellerWithoutReviews() throws Exception {
        mockMvc.perform(get(URL, sellerWithoutReview.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value(empty()))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.last").value(true));
    }

    // 확인 5: Service ② 판매자 확인 규칙
    //  - 없는 번호(999_999L: 숫자 사이 _ 는 읽기 쉽게 끊은 것, 값은 999999) → 404
    //  - 구매자(buyer1) 번호 → 회원은 있지만 SELLER가 아니므로 404
    //  - $.code: 오류 응답 { code, message }의 code 칸 (GlobalExceptionHandler가 ErrorCode 이름을 넣음)
    @Test
    @DisplayName("없는 회원 · 판매자가 아닌 회원: 404 NOT_FOUND")
    void notFoundSeller() throws Exception {
        mockMvc.perform(get(URL, 999_999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(get(URL, buyer1.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    // 확인 6: Service ① 입력 검사 + 숫자가 아닌 값
    //  - {page, size} 쌍 4개를 반복해서 요청: 음수 page / size 0 / size 21(상한 20 초과) / page가 숫자 아님
    //  - 앞의 셋은 ReviewService의 if 검사, "abc"는 Spring이 int로 못 바꿔서 GlobalExceptionHandler가 400으로 바꿈
    //  - new String[][] {{...}, {...}}: 문자열 배열의 배열(2차원 배열). 한 줄에 [page, size]
    //  - (추가 예정) 버그 수정 후 {"200000000", "20"}도 넣기 (지금은 500이 남)
    @Test
    @DisplayName("잘못된 page · size: 400 INVALID_INPUT")
    void invalidPaging() throws Exception {
        for (String[] params : new String[][] {{"-1", "5"}, {"0", "0"}, {"0", "21"}, {"abc", "5"}}) {
            mockMvc.perform(get(URL, seller.getId()).param("page", params[0]).param("size", params[1]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
    }

    // ===== 테스트 데이터 만들기 =====
    // 엔티티마다 필수 칸(NOT NULL)이 많아서 만드는 코드를 도우미 메서드로 뺌
    // (참고) ReviewRepositoryTest에도 같은 도우미가 있음. 테스트가 늘면 공용 테스트 도우미 클래스로 빼면 됨

    // "n번 리뷰"의 실제 DB id (DB가 자동으로 매기는 번호라 저장 결과에서 꺼냄)
    private Long idOf(int reviewNumber) {
        return reviews.get(reviewNumber - 1).getId();
    }

    private Member member(String email, String name, Role role) {
        return Member.builder()
                .email(email).password("test-password").name(name).phone("090-0000-0000")
                .address("東京都").addressDetail("1-1").role(role)
                .farmName(role == Role.SELLER ? name + "農園" : null)
                .activityArea(role == Role.SELLER ? "千葉県" : null)
                .build();
    }

    private Product product(Member owner, Category category) {
        return Product.builder()
                .seller(owner).category(category).name("曲がりきゅうり")
                .weightGram(500).basePrice(300).stock(10)
                .harvestDate(LocalDate.now()).autoDiscount(true)
                .build();
    }

    private Order order(Member buyer, Member owner, String orderNumber) {
        return Order.builder()
                .member(buyer).seller(owner).orderNumber(orderNumber).tradeType(TradeType.DELIVERY)
                .itemsPrice(300).discountPrice(0).shippingFee(500).totalPrice(800)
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
