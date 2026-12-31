# ベジカリ frontend

베지카리 웹 프론트엔드. 화면은 `docs/ヨイチ＿vegecari＿화면설계.pdf`, API는 `docs/ヨイチ＿vegecari_분석서_수정본.docx` 기준.

## 스택

| 영역        | 사용                                                      |
| ----------- | --------------------------------------------------------- |
| 기본        | React 19 · TypeScript · Vite                              |
| 라우팅      | React Router (`src/router.tsx`)                           |
| 서버 데이터 | TanStack Query                                            |
| 로그인 상태 | Zustand (`src/stores/auth.ts`)                            |
| 스타일      | Tailwind CSS v4, 디자인 토큰은 `src/index.css`의 `@theme` |
| 폼          | React Hook Form + Zod                                     |
| API         | axios (`src/api/client.ts`)                               |
| 목업        | MSW (`src/mocks/handlers.ts`)                             |

## 실행

```powershell
npm install
npm run dev
```

- `http://localhost:5173`
- `.env.development`의 `VITE_USE_MOCK`
  - `true`(기본): MSW 목업 API로 동작. 백엔드 없이 개발 가능.
    목업 계정: `buyer@example.com` / `seller@example.com` / `admin@example.com`, 비밀번호 `vegecari1`
    임시 테스트 계정: `test@example.com` (구매자, 주문·리뷰 없음). 로그인 화면 하단에 「入力する」 버튼과 함께 보인다. 개발 서버 + 목업일 때만 나오고 운영 빌드에는 들어가지 않는다 (`src/mocks/testAccount.ts`).
  - `false`: `/api` 요청을 `http://localhost:8080`(Spring Boot)으로 프록시.

```powershell
npm run build   # 타입 검사 + dist/ 생성
npm run lint
```

## 화면 ↔ 경로

| No.       | 화면                               | 경로                                                        | 권한          |
| --------- | ---------------------------------- | ----------------------------------------------------------- | ------------- |
| 01        | ログイン                           | `/login`                                                    | 누구나        |
| 02        | 新規会員登録                       | `/signup`                                                   | 누구나        |
| 03        | トップ                             | `/`                                                         | 누구나        |
| 04        | 商品一覧・検索                     | `/products?q=`                                              | 누구나        |
| 05 / 05-A | 商品詳細 (관리자는 삭제 버튼 추가) | `/products/:productId`                                      | 누구나        |
| 06        | カート                             | `/cart`                                                     | USER · SELLER |
| 07        | ご注文手続き                       | `/checkout`                                                 | USER · SELLER |
| 08        | 注文完了                           | `/orders/:orderId/complete`                                 | USER · SELLER |
| 09        | マイページ                         | `/mypage`                                                   | 로그인        |
| 10        | 注文履歴                           | `/mypage/orders`                                            | USER · SELLER |
| 11        | レビューを書く                     | `/orders/:orderId/items/:orderItemId/review`                | USER · SELLER |
| 12        | 商品を出品 (수정은 같은 폼)        | `/seller/products/new` · `/seller/products/:productId/edit` | SELLER        |
| 13        | 出品者メニュー                     | `/seller`                                                   | SELLER        |

## 백엔드와 맞춰야 할 API 계약

프론트가 지금 가정하고 있는 형식. 다르게 구현하면 `src/api/`와 목업을 같이 고친다.

### 인증 (JWT: access는 메모리, refresh는 HttpOnly 쿠키)

| API                         | 요청                                  | 응답                                                                                                                                                   |
| --------------------------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `POST /api/v1/auth/login`   | `{ email, password }`                 | `200 { accessToken }` + `Set-Cookie: refreshToken=...; HttpOnly; Secure; SameSite=Lax; Path=/api/v1/auth`                                              |
| `POST /api/v1/auth/reissue` | 본문 없음, refresh 쿠키               | `200 { accessToken }` (refresh 회전 시 쿠키 재설정) / 만료 시 `401`                                                                                    |
| `POST /api/v1/auth/logout`  | refresh 쿠키                          | `204` + 쿠키 삭제                                                                                                                                      |
| `GET /api/v1/members/me`    | `Authorization: Bearer {accessToken}` | `200 { id, email, name, role, phone, zipcode, address, addressDetail }` (`role`: `USER` · `SELLER` · `ADMIN`, 주소는 주문서 「登録住所と同じ」에 사용) |

- access 토큰이 만료되면 `401`을 주면 된다. 프론트가 `/auth/reissue`로 재발급한 뒤 원래 요청을 다시 보낸다.
- 새로고침 시 프론트는 `/auth/reissue` → `/members/me` 순서로 로그인 상태를 복구한다.

### 회원가입 (화면 02)

| API                                     | 요청                                                                                                | 응답                                                   |
| --------------------------------------- | --------------------------------------------------------------------------------------------------- | ------------------------------------------------------ |
| `POST /api/v1/members/email-check`      | `{ email }` (개인정보라 쿼리가 아닌 본문)                                                           | `200 { available: boolean }`                           |
| `POST /api/v1/members`                  | `{ role, email, password, name, phone, zipcode, address, addressDetail, farmName?, activityArea? }` | `201 { id }` / 이메일 중복 `409`                       |
| `GET /api/v1/addresses?zipcode=1000001` | 하이픈 없는 7자리                                                                                   | `200 { zipcode, prefecture, city, town }` / 없음 `404` |

- `role`은 `USER` 또는 `SELLER`. 화면 설계서대로 **가입할 때 판매자를 고르고**, `SELLER`면 `farmName`·`activityArea`를 같이 보낸다.
  분석서의 `POST /members/me/seller`(가입 후 판매자 등록)와 다르니 어느 쪽으로 갈지 정해야 한다.
- 주소 검색은 백엔드가 zipcloud 같은 외부 API를 대신 호출하는 것으로 가정했다.
- 분석서 ERD는 `address` 한 칸이지만, 화면은 `address`(都道府県・市区町村)와 `addressDetail`(番地・建物名)로 나눈다.

### 상품 목록·검색 (화면 04)

`GET /api/v1/products` → `Page<ProductSummary>` (Spring Data `Page` 그대로: `content`, `totalElements`, `totalPages`, `number`, `size`, `last`)

| 쿼리           | 값                                                             | 비고                                    |
| -------------- | -------------------------------------------------------------- | --------------------------------------- |
| `keyword`      | 문자열                                                         | 상품명·품목명 검색                      |
| `categoryId`   | 여러 번                                                        | `categoryId=1&categoryId=3`             |
| `reason`       | 여러 번, `BENT` `SPLIT` `SMALL` `LARGE` `SCAR` `COLOR` `OTHER` | 하나라도 맞으면 포함                    |
| `harvest`      | 여러 번, `TODAY` `YESTERDAY` `AFTER_ORDER`                     | 서버가 `harvestedAt`과 오늘(JST)을 비교 |
| `discounted`   | `true`                                                         | `originalPrice > price`인 상품만        |
| `sort`         | `LATEST`(기본) `PRICE_ASC` `DISCOUNT`                          |                                         |
| `page`, `size` | 0부터, 기본 12                                                 |                                         |

`ProductSummary`: `{ id, name, categoryId, categoryName, weightGram, price, originalPrice | null, stock, harvestedAt | null, reasons[], thumbnailUrl | null, sellerName }`

- **`harvestedAt`(YYYY-MM-DD, null이면 注文後に収穫)을 제안한다.** 화면에 「2日前収穫」처럼 날짜 기준 표시가 있고 자동 할인도 날짜로 계산해야 해서, ERD의 `harvest_type` enum만으로는 부족하다.
- 할인 표시는 `originalPrice`(정상품 시세 또는 할인 전 가격)와 `price`로 프론트가 계산한다.

### 상품 상세 (화면 05 / 05-A)

`GET /api/v1/products/{productId}` → 아래 항목. 없는 상품 · 숨긴 상품 · 판매 중지 상품은 `404 NOT_FOUND`, id가 숫자가 아니면 `400 INVALID_INPUT`. 로그인 없이 볼 수 있다.

`{ productId, name, categoryName, weightGram, price, originalPrice | null, stock, harvestDate | null, reasons[], thumbnailUrl | null, sellerName, sellerId, sellerArea, sellerRating | null, sellerReviewCount, description | null, imageUrls[], daysAfterHarvest | null, nextDiscountRate | null }`

| 항목                                | 설명                                                                           |
| ----------------------------------- | ------------------------------------------------------------------------------ |
| `harvestDate`, `daysAfterHarvest`   | 수확일(YYYY-MM-DD), 수확 후 경과일(JST). 주문 후 수확이면 둘 다 null           |
| `sellerName`                        | 농가 이름 (없으면 회원 이름)                                                   |
| `sellerId`, `sellerArea`            | 판매 농가 회원 id(리뷰 목록 조회에 사용), 활동 지역                            |
| `sellerRating`, `sellerReviewCount` | 농가 평균 별점(소수 1자리, 리뷰 없으면 null), 리뷰 수. 숨긴 리뷰 제외          |
| `imageUrls`, `thumbnailUrl`         | 사진 1~5장 저장 순서, 대표 사진 = 첫 번째                                      |
| `nextDiscountRate`                  | 자동 할인: **내일** 적용될 할인율(%) 또는 null → 「明日は-20%になります」 안내 |

- 자동 할인 규칙(임시: 수확 2일 후 -10%, 3일 후 -20%)은 서버가 계산해서 `price`·`originalPrice`·`nextDiscountRate`에 반영한다. 판매자가 고정 할인율을 정한 상품은 날짜와 상관없이 그 할인율이고 `nextDiscountRate`는 null. `originalPrice`는 할인 중일 때만 값이 있다.
- 판매자가 자기 상품을 보면 구매 버튼이 막힌다(`sellerId === me.id`). 서버도 막아야 한다.
- 프론트 `types.ts`의 `id`·`harvestedAt`은 화면 연결 단계에서 `productId`·`harvestDate`로 맞춘다.

`GET /api/v1/sellers/{sellerId}/reviews?page=0&size=5` → `Page<Review>` (최신순, 숨긴 리뷰 제외)

- `page` 0 이상, `size` 1~20 (기본 0 · 5). 범위 밖이면 `400 INVALID_INPUT`, 없는 회원 · 판매자가 아닌 회원이면 `404 NOT_FOUND`.
- 페이지 모양은 공용 `PageResponseDto`: `{ content, totalElements, totalPages, number, size, last }`

`Review` (백엔드 `ReviewResponseDto`): `{ reviewId, memberId, memberName, rating(1~5), content, imageUrls[], createdAt }`

- `memberName`은 서버가 가린 표시용 이름: `購入者 山田 ＊＊＊` (성 + 별표 3개 고정, 공백 없는 이름은 `購入者 山＊＊＊`).
- `imageUrls`는 사진이 없으면 빈 배열, `createdAt`은 ISO 8601 문자열.
- 프론트 `types.ts`의 `Review.id`는 화면 연결 때 `reviewId`로 맞춘다.

| 동작             | API                                                                                | 권한                                                |
| ---------------- | ---------------------------------------------------------------------------------- | --------------------------------------------------- |
| 본인 리뷰 삭제   | `DELETE /api/v1/reviews/{reviewId}` → `204`                                        | 작성자 본인 (`memberId === me.id`일 때만 버튼 표시) |
| 관리자 상품 삭제 | `PATCH /api/v1/admin/products/{productId}/visibility` `{ visible: false }` → `204` | ADMIN                                               |
| 관리자 리뷰 삭제 | `PATCH /api/v1/admin/reviews/{reviewId}/visibility` `{ visible: false }` → `204`   | ADMIN                                               |

화면 설계서는 「削除」, 분석서 API는 숨김(visibility)이라 화면 문구는 削除, 호출은 숨김 API로 했다.

### 장바구니 (화면 06)

| API                                      | 요청                      | 응답                                                       |
| ---------------------------------------- | ------------------------- | ---------------------------------------------------------- |
| `GET /api/v1/cart`                       |                           | `200 CartItem[]`                                           |
| `POST /api/v1/cart/items`                | `{ productId, quantity }` | `201` · 이미 담긴 상품이면 수량을 더한다 · 재고 초과 `409` |
| `PATCH /api/v1/cart/items/{cartItemId}`  | `{ quantity }`            | `204` · 재고 초과 `409`                                    |
| `DELETE /api/v1/cart/items/{cartItemId}` |                           | `204`                                                      |

`CartItem`: `{ id(cartItemId), productId, name, categoryName, weightGram, price, originalPrice, stock, harvestedAt, reasons[], thumbnailUrl, sellerName, quantity }` — 가격·재고는 **조회 시점 값**.

- 관리자는 장바구니 API에 `403` (권한표: 관리자 X).
- 합계: 商品合計(할인 전 가격 × 수량) − 割引 + 送料 = お支払い予定金額. **送料는 임시로 주문당 ¥600 고정**이고, 최종 금액은 주문할 때 서버가 다시 계산해야 한다.
- 주문서(07)로는 장바구니에서 고른 `cartItemIds`, 또는 상세 「購入する」의 상품 한 건을 넘긴다. → 아래 `POST /orders` 참고.

### 주문 (화면 07 · 08)

`POST /api/v1/orders` → `201 { orderId, orderNumber }`

```json
{
  "cartItemIds": [12, 15],
  "directItem": { "productId": 16, "quantity": 2 },
  "tradeType": "DELIVERY",
  "receiverName": "山田 太郎",
  "receiverPhone": "090-1234-5678",
  "zipcode": "1500041",
  "address": "東京都渋谷区神南",
  "addressDetail": "1-2-3 ベジマンション 101"
}
```

- `cartItemIds`(장바구니에서 주문)와 `directItem`(상세에서 바로 구매) 중 **하나만** 보낸다.
- 서버가 할 일 (분석서 「설계에서 특히 신경 쓸 부분」): 재고 확인 → 재고 차감 → 주문·주문 상품 저장(주문 당시 가격) → 주문한 장바구니 항목 삭제를 **한 트랜잭션**으로. 금액도 서버가 다시 계산한다(프론트 합계는 표시용).
- 오류: 재고 부족 `409 ORDER_OUT_OF_STOCK`(message에 상품명·남은 수량), 판매 종료 `409`, 자기 상품 `409`. 프론트는 message를 그대로 보여주고 장바구니를 다시 불러온다.
- `tradeType`은 화면에 택배만 있어서 `DELIVERY` 고정. 동네 직거래(LOCAL)는 화면 설계가 없다.
- 주문 번호 형식은 화면 설계서 예시대로 `YYYYMMDD-NNNN`(그날 순번)으로 가정했다.

`GET /api/v1/orders/{orderId}` → `OrderDetail` (본인 주문만, 아니면 `404`)

`{ id, orderNumber, status, orderedAt, itemsPrice, discountPrice, shippingFee, totalPrice, rescuedGram, receiverName, receiverPhone, zipcode, address, addressDetail, items: [{ id(orderItemId), productId, name, categoryName, weightGram, price(주문 당시), quantity, thumbnailUrl, sellerName }] }`

`GET /api/v1/orders?status=&page=&size=` → `Page<OrderDetail>` (화면 09 최근 주문 · 10 주문 내역)

- 본인 주문만, **최신 주문부터**. `status`를 빼면 전체. 탭 문구: `ORDERED` 注文完了 · `SHIPPING` 発送準備中 · `DELIVERED` 取引完了 · `CANCELED` キャンセル.
- 목록 한 건은 상세와 같은 `OrderDetail` (카드에서 펼치면 상품·금액·배송지를 보여줘서 `items`가 필요하다).
- `items[].reviewed` (boolean): 그 주문 상품에 리뷰를 이미 썼는지. 거래 완료 주문의 「レビューを書く」 버튼을 숨기는 데 쓴다. 분석서 규칙 「주문 상품 1건당 1번」.

`PATCH /api/v1/orders/{orderId}/cancel` → `204`

- `ORDERED`일 때만. 그 밖에는 `409 ORDER_NOT_CANCELABLE`. 취소하면 재고를 되돌린다 (분석서).

`GET /api/v1/members/me/mypage` → `{ name, email, role, totalRescuedGram, monthRescuedGram, monthOrderCount }` — 회원 정보 + 「わたしが救った野菜」. 취소 주문은 빼고, 이번 달은 주문한 날 · JST 기준. 주문 완료(08)와 마이페이지(09)에서 쓴다.

- 엑셀 API 명세서 기준 (2026-12-22 결정). 전에는 `GET /members/me/rescue` → `{ totalGram, monthGram, monthOrderCount }`였다.
- `monthOrderCount`는 농가별로 나뉜 주문을 각각 1건으로 센다.
- **프론트 코드는 아직 예전 주소 · 이름을 쓴다** (`api/orders.ts`, `api/types.ts`의 `RescueStats`, `mocks/handlers.ts`, `MyPage.tsx`, `OrderCompletePage.tsx`). 실제 서버와 연결할 때 맞춘다.

- `rescuedGram` = Σ(weightGram × quantity). 분석서 API 목록에 없는 값이라 새로 필요하다.

### 리뷰 작성 (화면 11)

`GET /api/v1/order-items/{orderItemId}/review-target` → `200 { orderItemId, productName, weightGram, farmName, deliveredAt, thumbnailUrl | null }` — 화면 위쪽에 보여 줄 "리뷰를 쓸 주문 상품" 정보 (엑셀 API 명세서 기준, #27에서 추가)

- 로그인한 회원의 주문 상품만. 없거나 남의 주문이면 `404 NOT_FOUND`, 주문이 `DELIVERED`가 아니면 `403 REVIEW_NOT_ALLOWED`, 로그인하지 않았으면 `401 UNAUTHORIZED`.
- `thumbnailUrl`은 아직 항상 `null` (상품 사진 조회 연결 후 채운다). `deliveredAt`은 ISO 8601.
- 프론트 코드는 아직 이 API를 부르지 않는다. 화면 연결 때 맞춘다.

`POST /api/v1/reviews` — **multipart/form-data** → `201 { reviewId }`

| 파트      | 내용                                                                                   |
| --------- | -------------------------------------------------------------------------------------- |
| `request` | JSON `{ orderItemId, rating(1~5), content(1~500자) }` (Content-Type: application/json) |
| `images`  | 사진 파일 0~5장, JPEG · PNG · WebP, 1장 5MB 이하 (없으면 파트 자체가 없음)             |

```java
@PostMapping(value = "/reviews", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ResponseEntity<CreateReviewResponse> create(
    @RequestPart("request") @Valid CreateReviewRequest request,
    @RequestPart(value = "images", required = false) List<MultipartFile> images) { ... }
```

- 사진 업로드 API 형식이 분석서에 없어서 이 방식을 가정했다. 화면 12(출품)도 같은 방식으로 맞추면 프론트의 사진 고르기 부품을 그대로 쓴다. (다른 방식, 예: presigned URL로 정하면 알려 주세요)
- 서버 검사 (분석서): 본인 주문 상품인지, 주문이 `DELIVERED`인지(아니면 `403 REVIEW_NOT_ALLOWED`), 이미 썼는지(`409 REVIEW_ALREADY_EXISTS`), 파일 종류·크기. 오류 message는 화면에 그대로 보여준다.
- **백엔드 구현 상태 (#27)**: `request` 파트만 처리한다. **사진(`images`)이 같이 오면 `400 INVALID_INPUT`** — 사진 저장은 S3 설정 후 다른 이슈에서 만든다. 로그인하지 않았으면 `401 UNAUTHORIZED`, 주문 상품이 없거나 남의 주문이면 `404 NOT_FOUND`.
- 작성 후 `GET /sellers/{sellerId}/reviews`의 `imageUrls`에 S3 주소가 들어오면 상세 화면 리뷰에 사진이 보인다. `memberName`은 화면 설계대로 「購入者 〇〇」 형식.
- 화면에 수확·배송 완료 날짜 대신 주문 날짜를 보여준다(「12/2注文・取引完了」). 거래 완료 날짜를 보여주려면 `OrderDetail`에 `deliveredAt`이 필요하다.

### 출품 · 판매자 관리 (화면 12 · 13)

`POST /api/v1/products` (판매자) · `PATCH /api/v1/products/{productId}` (본인) — **multipart/form-data**, 리뷰 작성과 같은 방식

| 파트      | 내용                                                                             |
| --------- | -------------------------------------------------------------------------------- |
| `request` | JSON `ProductFormRequest` (아래)                                                 |
| `images`  | 새 사진 파일. 등록은 1~5장 필수, 수정은 `keepImageUrls` + 새 사진이 합쳐서 1~5장 |

```json
{
  "categoryId": 3,
  "name": "曲がりきゅうり",
  "reasons": ["BENT", "SCAR"],
  "harvest": "TODAY",
  "weightGram": 1000,
  "basePrice": 280,
  "stock": 10,
  "autoDiscount": true,
  "description": "朝どれです。",
  "keepImageUrls": ["https://...s3.../a.jpg"]
}
```

- `harvest`는 등록할 때만(`TODAY` · `YESTERDAY` · `AFTER_ORDER` → 서버가 `harvestedAt` 날짜로 저장). 수정 화면에서는 바꾸지 않는다.
- `keepImageUrls`는 수정할 때만: 남겨 둘 기존 사진(순서대로). 빠진 사진은 서버가 S3에서 지워도 된다. 새 사진은 그 뒤에 붙고, 첫 사진이 표지(`thumbnailUrl`).
- **가격 · 자동 할인**: 화면 설계대로 판매자는 `basePrice` 하나만 넣고 「自動値下げを使う」를 고른다. 서버가 수확일로부터 할인 가격을 계산해 `price`(현재가) · `originalPrice`(=basePrice, 할인 중일 때만)로 내려준다. 규칙은 화면 설계의 임시값 「수확 2일 후 -10%, 3일 후 -20%」.
  - 분석서의 「기준 시세 · 시세 기준일」 입력과 `GET /products/price-guide`(시세 가이드)는 화면 설계에 없어서 넣지 않았다.
- **설명**: 화면 설계에는 설명 입력칸이 없지만 상세 화면에 설명이 나와서 선택 입력 「ひとこと（任意）」(`description`, 300자)를 추가했다. 상세의 「規格外の理由」 문장(`reasonDescription`)은 입력칸이 없어 서버가 사유로 만든다고 가정했다.

`PATCH /api/v1/products/{productId}/status` `{ status: "ON_SALE" | "STOPPED" }` → `204` — 출품 정지 · 재개

- 분석서의 `PATCH /products/{id}`(수정 · 판매 중지)에서 따로 뺐다. 수정은 multipart, 정지는 JSON이라 같은 주소에 두면 Spring에서 나누기 번거롭다.
- 정지한 상품은 목록 · 검색 · 장바구니 · 주문에서 빠지고, 상세(`GET /products/{id}`)는 판매자 본인에게만 보인다.

`GET /api/v1/seller/products` → `SellerProduct[]` — **분석서에 없음, 새로 필요**

- 내 상품 전부(정지 포함), 최신순. `{ id, categoryId, categoryName, name, reasons, harvestedAt, weightGram, basePrice, price, originalPrice, stock, autoDiscount, description, imageUrls, thumbnailUrl, status }`
- `status`: `ON_SALE` 出品中 · `SOLD_OUT` 売り切れ(재고 0, 서버 계산) · `STOPPED` 出品停止中. 수정 화면도 이 목록에서 값을 채운다.

`GET /api/v1/seller/orders?status=ORDERED&status=SHIPPING` → `SellerOrder[]`

- 내 상품이 들어 있는 주문, 최신순. `items`는 **내 상품만**. 「届いた注文」은 `ORDERED` · `SHIPPING`만 부른다.
- `{ id, orderNumber, status, orderedAt, buyerName(「購入者 〇〇」), receiverName, receiverPhone, zipcode, address, addressDetail, items: [{ id, productId, name, categoryName, weightGram, price, quantity, thumbnailUrl }] }` — 발송하려면 배송지가 필요하다.

`PATCH /api/v1/seller/orders/{orderId}/status` `{ status: "SHIPPING" | "DELIVERED" }` → `204`

- `ORDERED → SHIPPING → DELIVERED` 순서가 아니면 `409 ORDER_STATUS_CONFLICT`. 내 상품이 없는 주문이면 `404`.
- ⚠ **한 주문에 여러 농가의 상품이 섞이면** 상태가 주문 하나에 하나라서 먼저 발송한 농가가 다른 농가 몫까지 「発送済み」로 바꿔 버린다. 정해야 한다:
  - (추천) 주문할 때 **농가별로 주문을 나눠** 만든다. 송료(지금 주문당 ¥600)도 농가별로 받는 게 자연스럽다.
  - 또는 상태를 `order_item`마다 둔다 (주문 내역 화면의 상태 표시도 바뀐다).
  - 목업은 지금 주문 전체의 상태를 바꾼다.

`GET /api/v1/seller/summary` → `{ onSaleCount, newOrderCount, monthSales }` — **분석서에 없음, 새로 필요**

- 出品中(정지 아님 · 재고 있음) 수, 新しい注文(`ORDERED`) 수, 今月の売上(JST 이번 달, 취소 제외, 내 상품 금액 합계).

### 마이페이지 (화면 09)

- `DELETE /api/v1/members/me` → `204` + refresh 쿠키 삭제. 프론트는 확인 창 → 탈퇴 → 메인으로 이동.
  - 진행 중인 주문(ORDERED · SHIPPING)이 있거나 판매 중 상품이 있는 판매자의 탈퇴를 막을지 정해야 한다. 막는다면 `409` + message로 주면 그대로 보여준다.
- 메뉴의 「投稿したレビュー」 「会員情報の変更」 「パスワード変更」는 화면 설계서에 화면이 없어 자리표시만 있다.
  - 「投稿したレビュー」에 필요한 **내 리뷰 목록 API가 분석서에 없다** (예: `GET /members/me/reviews`).
- 관리자에게는 구한 채소·주문 내역·리뷰·탈퇴 메뉴를 보여주지 않는다.

### 공통

- 성공 응답은 감싸지 않은 JSON 본문 그대로.
- 오류 응답: `{ "code": "AUTH_INVALID_CREDENTIALS", "message": "画面に表示する日本語メッセージ" }` — `message`를 화면에 그대로 보여준다.
- 금액은 엔 정수, 날짜는 JST 기준 ISO 8601.

## 배포 (같은 저장소, 같은 출처)

`npm run build` 결과(`dist/`)를 Spring Boot `src/main/resources/static/`에 넣어 함께 서빙하면 CORS 설정이 필요 없다.
React Router 경로(`/products/1` 등)를 새로고침해도 열리도록, 백엔드는 `/api/**`와 정적 파일이 아닌 GET 요청을 `index.html`로 forward 해야 한다.

## API 타입 생성 (Swagger 준비 후)

`openapi-typescript`는 아직 TypeScript 7을 지원하지 않아 의존성에 넣지 않았다. 백엔드 Swagger가 뜨면 아래처럼 생성한다.

```powershell
npx -y openapi-typescript http://localhost:8080/v3/api-docs -o src/api/schema.d.ts
```
