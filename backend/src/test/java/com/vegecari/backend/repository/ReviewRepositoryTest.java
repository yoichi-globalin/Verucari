package com.vegecari.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.vegecari.backend.config.JpaConfig;
import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Order;
import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.Review;
import com.vegecari.backend.domain.ReviewImage;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.domain.enums.TradeType;
import com.vegecari.backend.service.MemberNameMasker;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 판매 농가 리뷰 조회 Repository 테스트 (H2 콘솔에서 확인한 SQL과 같은 데이터 · 같은 기대 결과)
 * - @DataJpaTest: JPA · Repository만 띄우고, 테스트마다 끝나면 데이터 롤백
 * - @AutoConfigureTestDatabase(NONE): 기본으로 새로 만드는 임시 H2 대신 application.yml의 H2(testdb)를 사용
 *   (임시 H2에서는 member.role 검사 제약에서 「Check constraint invalid」 오류가 나서, 다른 테스트와 같은 DB 설정으로 맞춤)
 * - @Import(JpaConfig): createdAt 자동 기록(Auditing)을 켜기 위해
 */
/*
 * [이 파일의 역할] ReviewRepository · ReviewImageRepository 메서드가 맞는 데이터를 맞는 순서로 가져오는지 확인
 * - Service · Controller는 띄우지 않고 "창고지기"만 따로 시험 → 빠르고, 실패하면 원인이 Repository라는 게 바로 보임
 * - API 전체(요청 → JSON)는 ReviewApiTest가 따로 확인
 *
 * [테스트 기본 구조]
 * - @BeforeEach: 각 @Test 실행 "직전마다" 실행 → 매번 같은 데이터로 시작
 * - @Test: 테스트 하나. 메서드 안 assertThat(...)이 하나라도 틀리면 그 테스트는 실패(빨간불)
 * - @DisplayName: 테스트 결과 창에 메서드 이름 대신 보일 설명
 *
 * [준비 데이터] (H2 콘솔에서 넣어 봤던 것과 같은 구성)
 *   회원: buyer1(山田 太郎) · buyer2(鈴木一郎) · seller(佐藤 花子, 판매자) · otherSeller(다른 판매자)
 *   리뷰: seller에게 7개 (1~3번 buyer1, 4~7번 buyer2, 6번은 숨김) + otherSeller에게 1개
 *   사진: 7번 리뷰에 2장
 *   → 리뷰는 주문 상품(OrderItem)이 있어야 만들 수 있어서(외래키) 품목 · 상품 · 주문 · 주문 상품도 같이 만듦
 */

// @DataJpaTest: JPA 관련 부분(엔티티, Repository, DB 연결)만 띄우는 가벼운 테스트
//  - 테스트 메서드 하나가 끝날 때마다 자동으로 롤백 → 넣은 데이터가 남지 않아 다른 테스트에 영향 없음
//  - @Service, @Controller, @Configuration 클래스는 읽지 않음 (그래서 아래 @Import가 필요)
@DataJpaTest

// @AutoConfigureTestDatabase(replace = Replace.NONE)
//  - 기본값이면 @DataJpaTest가 이름 없는 임시 H2를 새로 만들어 씀
//  - NONE = "바꾸지 말고 application.yml에 적힌 DB(jdbc:h2:mem:testdb)를 그대로 써라"
@AutoConfigureTestDatabase(replace = Replace.NONE)

// @Import(JpaConfig.class)
//  - JpaConfig(#10)에 있는 @EnableJpaAuditing을 켠다 = 저장할 때 createdAt · updatedAt을 자동으로 채움
//  - 없으면 createdAt이 null → 컬럼이 NOT NULL이라 저장 실패, 그리고 최신순 정렬도 확인할 수 없음
@Import(JpaConfig.class)
class ReviewRepositoryTest {

    // @Autowired: Spring이 만들어 둔 객체를 이 필드에 자동으로 넣어 줌
    //  (테스트 클래스는 생성자 주입 대신 필드 주입을 흔히 씀)
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private ReviewImageRepository reviewImageRepository;
    @Autowired private MemberRepository memberRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    // EntityManager: JPA의 핵심 객체. 저장한 엔티티를 메모리(1차 캐시)에 들고 있다가 DB에 반영함
    //  - 아래 setUp() 끝에서 flush · clear를 직접 부르려고 받아 둠
    @Autowired private EntityManager em;

    // 여러 테스트에서 같이 쓰는 값. setUp()에서 채움
    private Member seller;
    private final List<Review> reviews = new ArrayList<>(); // reviews.get(0) = 1번 리뷰 ... get(6) = 7번 리뷰

    @BeforeEach
    void setUp() {
        Member buyer1 = memberRepository.save(member("buyer1@example.com", "山田 太郎", Role.USER));
        Member buyer2 = memberRepository.save(member("buyer2@example.com", "鈴木一郎", Role.USER));
        seller = memberRepository.save(member("seller@example.com", "佐藤 花子", Role.SELLER));
        Member otherSeller = memberRepository.save(member("other@example.com", "高橋 次郎", Role.SELLER));

        Category category = categoryRepository.save(Category.builder().name("きゅうり").sortOrder(1).build());
        Product product = productRepository.save(product(seller, category));
        Product otherProduct = productRepository.save(product(otherSeller, category));

        Order order1 = orderRepository.save(order(buyer1, seller, "20261222-0001"));
        Order order2 = orderRepository.save(order(buyer2, seller, "20261222-0002"));
        Order otherOrder = orderRepository.save(order(buyer1, otherSeller, "20261222-0003"));

        // 농가(seller) 리뷰 7개: 1~3번은 buyer1, 4~7번은 buyer2, 6번은 숨김. 저장 순서 = 작성 순서
        //  - 저장할 때마다 createdAt이 조금씩 늦어지고 id도 커짐 → 최신순 = 7, 6, 5, ... 순서가 됨
        //  - 리뷰 하나당 주문 상품(OrderItem)이 하나씩 필요 (review.order_item_id가 UNIQUE = 주문 상품 1건당 리뷰 1개 규칙)
        //  - 조건 ? A : B 는 삼항 연산자: 조건이 참이면 A, 거짓이면 B
        for (int i = 1; i <= 7; i++) {
            Member writer = i <= 3 ? buyer1 : buyer2;
            Order order = i <= 3 ? order1 : order2;
            Review review = review(writer, orderItemRepository.save(orderItem(order, product)), seller, "レビュー" + i);
            if (i == 6) {
                // Review에 숨김 메서드가 아직 없어서(05-A에서 추가 예정) 테스트에서만 직접 값 변경
                //  - ReflectionTestUtils.setField(객체, "필드 이름", 값): private 필드도 강제로 값을 바꾸는 테스트 전용 도구
                //  - 팀 공용 엔티티(Review, #10)를 고치지 않으려고 이 방법을 씀
                ReflectionTestUtils.setField(review, "visible", false);
                ReflectionTestUtils.setField(review, "rating", 1); // (#30) 숨긴 리뷰가 평균에 섞이면 값이 달라지게
            }
            if (i == 7) {
                ReflectionTestUtils.setField(review, "rating", 4); // (#30) 평균 별점 확인용 (나머지는 5)
            }
            reviews.add(reviewRepository.save(review));
        }

        // 다른 농가 리뷰 1개 (조회에 섞이면 안 됨)
        reviewRepository.save(review(buyer1, orderItemRepository.save(orderItem(otherOrder, otherProduct)), otherSeller, "他の農家"));

        // 7번 리뷰에 사진 2장
        reviewImageRepository.save(ReviewImage.builder().review(reviews.get(6)).imageUrl("https://example.com/r7-1.jpg").build());
        reviewImageRepository.save(ReviewImage.builder().review(reviews.get(6)).imageUrl("https://example.com/r7-2.jpg").build());

        // save()만 하면 JPA가 INSERT를 바로 보내지 않고 메모리에 모아 둘 수 있음
        em.flush(); // 지금까지 저장한 것을 DB에 실제로 반영
        // 메모리에 엔티티가 남아 있으면 조회 때 DB 대신 메모리 것을 돌려줘서, @EntityGraph가 진짜 동작하는지 확인이 안 됨
        em.clear(); // 메모리(1차 캐시)를 비워서, 아래 조회가 진짜 DB에서 읽게 함
    }

    // 확인 1: 숨김(6번) · 다른 농가 리뷰가 빠지고, 최신순으로 5개, 전체 개수 · 쪽수가 맞는지
    @Test
    @DisplayName("1페이지: 숨김 · 다른 농가 제외, 최신순 5개, 전체 6개 · 2페이지")
    void firstPage() {
        // PageRequest.of(0, 5) = 첫 페이지(0)를 5개씩
        Page<Review> page = reviewRepository.findBySeller_IdAndVisibleTrueOrderByCreatedAtDescIdDesc(
                seller.getId(), PageRequest.of(0, 5));

        // assertThat(실제값).검사(기대값): 다르면 테스트 실패
        //  - extracting(Review::getId): 리뷰 목록에서 id만 뽑아서 비교
        //  - containsExactly(...): 개수와 "순서"까지 정확히 같아야 통과 → 정렬 확인
        assertThat(page.getContent()).extracting(Review::getId)
                .containsExactly(idOf(7), idOf(5), idOf(4), idOf(3), idOf(2)); // 6번(숨김) 없음
        assertThat(page.getTotalElements()).isEqualTo(6); // 7개 중 숨김 1개 제외 (다른 농가 리뷰도 안 셈)
        assertThat(page.getTotalPages()).isEqualTo(2);    // 6개를 5개씩 → 2페이지
        assertThat(page.hasNext()).isTrue();              // 다음 페이지 있음
    }

    // 확인 2: 두 번째 페이지(1)에는 남은 1개(가장 오래된 1번)만 있고, 다음 페이지가 없는지
    @Test
    @DisplayName("2페이지: 가장 오래된 1번 리뷰 하나")
    void secondPage() {
        Page<Review> page = reviewRepository.findBySeller_IdAndVisibleTrueOrderByCreatedAtDescIdDesc(
                seller.getId(), PageRequest.of(1, 5));

        assertThat(page.getContent()).extracting(Review::getId).containsExactly(idOf(1));
        assertThat(page.hasNext()).isFalse();
    }

    // 확인 3: @EntityGraph로 작성자(Member)가 같이 와서 이름을 꺼낼 수 있고, 가린 이름이 순서대로 맞는지
    //  - 7 · 5 · 4번은 鈴木一郎(공백 없음 → 鈴＊＊＊), 3 · 2번은 山田 太郎(→ 山田 ＊＊＊)
    @Test
    @DisplayName("작성자 이름을 같이 가져와서 가린 이름으로 바꿀 수 있다")
    void writerNameMasked() {
        Page<Review> page = reviewRepository.findBySeller_IdAndVisibleTrueOrderByCreatedAtDescIdDesc(
                seller.getId(), PageRequest.of(0, 5));

        List<String> names = page.getContent().stream()
                .map(review -> MemberNameMasker.buyerName(review.getMember().getName()))
                .toList();
        assertThat(names).containsExactly(
                "購入者 鈴＊＊＊", "購入者 鈴＊＊＊", "購入者 鈴＊＊＊", "購入者 山田 ＊＊＊", "購入者 山田 ＊＊＊");
    }

    // 확인 4: 리뷰 id 여러 개를 넘기면 그 리뷰들의 사진을 한 번에, 등록 순으로 가져오는지
    //  - 7 · 5 · 4번 중 사진은 7번에만 2장 → 그 2장만 r7-1, r7-2 순서로
    @Test
    @DisplayName("여러 리뷰의 사진을 한 번에, 등록 순으로 가져온다")
    void imagesOfReviews() {
        List<ReviewImage> images = reviewImageRepository.findAllByReview_IdInOrderByIdAsc(
                List.of(idOf(7), idOf(5), idOf(4)));

        assertThat(images).extracting(ReviewImage::getImageUrl)
                .containsExactly("https://example.com/r7-1.jpg", "https://example.com/r7-2.jpg");
    }

    // (#30) 확인 5: 농가 평균 별점 · 리뷰 수 — 숨긴 6번(별점 1)은 빼고 계산
    //  - 보이는 리뷰 6개: 1~5번 별점 5, 7번 별점 4 → (5×5 + 4) / 6 = 4.833...
    //  - 숨긴 리뷰까지 넣으면 (29 + 1) / 7 = 4.28... 이 나와서 틀린 걸 알 수 있음
    @Test
    @DisplayName("농가 평균 별점 · 리뷰 수: 숨긴 리뷰 제외")
    void sellerRatingAndCount() {
        assertThat(reviewRepository.findAverageRatingBySellerId(seller.getId())).isCloseTo(29 / 6.0, within(0.0001));
        assertThat(reviewRepository.countBySeller_IdAndVisibleTrue(seller.getId())).isEqualTo(6);
    }

    // (#30) 확인 6: 리뷰가 없으면 평균은 null, 개수는 0
    @Test
    @DisplayName("리뷰가 없는 회원: 평균 null, 개수 0")
    void noReviews() {
        Long noReviewId = memberRepository.save(member("none@example.com", "伊藤 三郎", Role.SELLER)).getId();

        assertThat(reviewRepository.findAverageRatingBySellerId(noReviewId)).isNull();
        assertThat(reviewRepository.countBySeller_IdAndVisibleTrue(noReviewId)).isZero();
    }

    // ===== 테스트 데이터 만들기 =====
    // 엔티티마다 필수 칸(NOT NULL)이 많아서, 테스트 본문이 길어지지 않게 만드는 코드를 도우미 메서드로 뺌
    // (참고) ReviewApiTest에도 같은 도우미가 있음. 테스트가 더 늘면 공용 테스트 도우미 클래스로 빼면 됨

    // "n번 리뷰"의 실제 DB id. id는 DB가 자동으로 매겨서 1~7이 아닐 수 있으므로 저장 결과에서 꺼냄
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

    private Review review(Member writer, OrderItem orderItem, Member owner, String content) {
        return Review.builder().member(writer).orderItem(orderItem).seller(owner).rating(5).content(content).build();
    }
}
