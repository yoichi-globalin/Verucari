/**
 * 백엔드와 맞춰야 하는 API 타입.
 * Swagger(springdoc)가 나오면 openapi-typescript로 생성한 타입으로 바꾼다. (README 참고)
 */

/** ERD member.role */
export type Role = 'USER' | 'SELLER' | 'ADMIN'

/** GET /members/me — 주문서의 「登録住所と同じ」에 주소를 쓴다 */
export interface Me {
  id: number
  email: string
  name: string
  role: Role
  phone: string
  /** 하이픈 없는 7자리 */
  zipcode: string
  address: string
  addressDetail: string
}

/** POST /auth/login, POST /auth/reissue 응답 본문. refresh 토큰은 HttpOnly 쿠키로 받는다. */
export interface TokenResponse {
  accessToken: string
}

/** 공통 오류 응답 (비기능 요구사항: 공통 오류 응답) */
export interface ApiError {
  code: string
  message: string
}

/** Spring Data Page 응답 */
export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  /** 0부터 시작하는 현재 페이지 */
  number: number
  size: number
  last: boolean
}

/* ---------- 회원 ---------- */

/** 회원가입 때 고르는 유형. 관리자는 가입으로 만들지 않는다. */
export type MemberType = Extract<Role, 'USER' | 'SELLER'>

/** POST /members */
export interface SignupRequest {
  role: MemberType
  email: string
  password: string
  name: string
  phone: string
  /** 하이픈 없는 7자리 */
  zipcode: string
  /** 都道府県・市区町村 */
  address: string
  /** 番地・建物名 */
  addressDetail: string
  /** role === 'SELLER'일 때만 */
  farmName?: string
  activityArea?: string
}

/** POST /members/email-check */
export interface EmailCheckResponse {
  available: boolean
}

/** GET /addresses?zipcode= */
export interface AddressResult {
  zipcode: string
  prefecture: string
  city: string
  town: string
}

/* ---------- 상품 ---------- */

/** GET /categories */
export interface Category {
  id: number
  name: string
}

/** 규격 외 사유 (여러 개 선택 가능) */
export type ReasonCode = 'BENT' | 'SPLIT' | 'SMALL' | 'LARGE' | 'SCAR' | 'COLOR' | 'OTHER'

/** 수확 시점 검색 조건. 서버가 harvestedAt과 오늘(JST)을 비교해 거른다. */
export type HarvestFilter = 'TODAY' | 'YESTERDAY' | 'AFTER_ORDER'

export type ProductSort = 'LATEST' | 'PRICE_ASC' | 'DISCOUNT'

/** GET /products 목록 한 줄 */
export interface ProductSummary {
  id: number
  name: string
  categoryId: number
  categoryName: string
  weightGram: number
  /** 현재 판매가 (엔) */
  price: number
  /** 비교 가격 (정상품 시세 또는 할인 전 가격). 없으면 null → 할인 표시 안 함 */
  originalPrice: number | null
  stock: number
  /** 수확일 YYYY-MM-DD (JST). null이면 「注文後に収穫」 */
  harvestedAt: string | null
  reasons: ReasonCode[]
  /** S3 이미지 주소. 없으면 null */
  thumbnailUrl: string | null
  sellerName: string
}

/** GET /products 쿼리 */
export interface ProductSearchParams {
  keyword?: string
  categoryId?: number[]
  reason?: ReasonCode[]
  harvest?: HarvestFilter[]
  discounted?: boolean
  sort?: ProductSort
  page?: number
  size?: number
}

/** GET /products/{productId} */
export interface ProductDetail extends ProductSummary {
  sellerId: number
  /** 판매 농가 활동 지역 (예: 千葉県) */
  sellerArea: string
  /** 판매 농가 평균 별점. 리뷰가 없으면 null */
  sellerRating: number | null
  sellerReviewCount: number
  /** 판매자가 쓴 상품 설명 */
  description: string
  /** 규격 외 사유 설명 (예: 先端が少し黄色くなり出荷できませんでした…) */
  reasonDescription: string
  /** S3 이미지 주소 1~5장, 순서대로 */
  imageUrls: string[]
  /** 자동 할인: 내일 적용될 할인율(%). 자동 할인을 안 쓰거나 더 내려가지 않으면 null */
  nextDiscountRate: number | null
}

/* ---------- 리뷰 ---------- */

/** GET /sellers/{sellerId}/reviews 한 줄 */
export interface Review {
  id: number
  memberId: number
  /** 화면에 보일 작성자 이름 (서버에서 가린 값) */
  memberName: string
  /** 1~5 */
  rating: number
  content: string
  imageUrls: string[]
  /** ISO 8601 */
  createdAt: string
}

/* ---------- 장바구니 ---------- */

/** GET /cart 한 줄. 상품 정보는 조회 시점 값 (가격·재고가 바뀌었을 수 있다) */
export interface CartItem {
  /** cartItemId */
  id: number
  productId: number
  name: string
  categoryName: string
  weightGram: number
  price: number
  originalPrice: number | null
  stock: number
  harvestedAt: string | null
  reasons: ReasonCode[]
  thumbnailUrl: string | null
  sellerName: string
  quantity: number
}

/**
 * 주문서(07)로 넘기는 값 (router state).
 * 장바구니에서 고른 항목, 또는 상품 상세의 「購入する」로 바로 구매.
 */
export type CheckoutState = { cartItemIds: number[] } | { direct: { productId: number; quantity: number } }

/* ---------- 주문 ---------- */

/** 분석서: ORDERED → SHIPPING → DELIVERED, 발송 전에는 CANCELED 가능 */
export type OrderStatus = 'ORDERED' | 'SHIPPING' | 'DELIVERED' | 'CANCELED'

/** POST /orders — cartItemIds와 directItem 중 하나만 보낸다 */
export interface CreateOrderRequest {
  cartItemIds?: number[]
  directItem?: { productId: number; quantity: number }
  /** 화면에는 아직 택배만 있다 (동네 직거래 LOCAL은 화면 설계에 없음) */
  tradeType: 'DELIVERY'
  receiverName: string
  receiverPhone: string
  zipcode: string
  address: string
  addressDetail: string
}

export interface CreateOrderResponse {
  orderId: number
  /** 예: 20261215-0012 */
  orderNumber: string
}

/** 주문 상품 한 줄. price는 주문 당시 가격 (분석서: order_item.price) */
export interface OrderItem {
  /** orderItemId (리뷰 작성 대상) */
  id: number
  productId: number
  name: string
  categoryName: string
  weightGram: number
  price: number
  quantity: number
  thumbnailUrl: string | null
  sellerName: string
  /** 이 주문 상품에 리뷰를 이미 썼는지 (주문 상품 1건당 1번) */
  reviewed: boolean
}

/** GET /orders/{orderId}, GET /orders 목록의 한 건 */
export interface OrderDetail {
  id: number
  orderNumber: string
  status: OrderStatus
  /** ISO 8601 */
  orderedAt: string
  /** 商品合計 (할인 전) */
  itemsPrice: number
  discountPrice: number
  shippingFee: number
  totalPrice: number
  /** 이 주문으로 구한 채소 무게 (g) = Σ weightGram × quantity */
  rescuedGram: number
  receiverName: string
  receiverPhone: string
  zipcode: string
  address: string
  addressDetail: string
  items: OrderItem[]
}

/** GET /orders?status=&page=&size= — 최신 주문부터 */
export interface OrderSearchParams {
  status?: OrderStatus
  page?: number
  size?: number
}

/** GET /members/me/rescue — 「わたしが救った野菜」 (취소 주문 제외) */
export interface RescueStats {
  totalGram: number
  monthGram: number
  monthOrderCount: number
}

/* ---------- 리뷰 작성 ---------- */

/** POST /reviews 의 request 파트 (사진은 images 파트로 따로) */
export interface CreateReviewRequest {
  orderItemId: number
  /** 1~5 */
  rating: number
  content: string
}

export interface CreateReviewResponse {
  reviewId: number
}

/* ---------- 판매자 (화면 12 · 13) ---------- */

/** 출품 상태. SOLD_OUT은 재고 0일 때 서버가 계산한다 (저장값은 ON_SALE / STOPPED) */
export type ProductStatus = 'ON_SALE' | 'SOLD_OUT' | 'STOPPED'

/** POST /products · PATCH /products/{id} 의 request 파트 (사진은 images 파트로 따로) */
export interface ProductFormRequest {
  categoryId: number
  name: string
  reasons: ReasonCode[]
  /** 등록할 때만. 수정에서는 보내지 않는다 (수확일은 바꾸지 않음) */
  harvest?: HarvestFilter
  weightGram: number
  /** 판매자가 정한 기본 가격. 자동 할인이 켜져 있으면 서버가 날짜에 따라 내린다 */
  basePrice: number
  stock: number
  autoDiscount: boolean
  /** 화면 설계에는 없는 선택 입력 「ひとこと」 */
  description: string
  /** 수정할 때만: 남겨 둘 기존 사진 주소 (순서대로). 새 사진은 그 뒤에 붙는다 */
  keepImageUrls?: string[]
}

/** GET /seller/products — 내 상품 (출품 정지 포함) */
export interface SellerProduct {
  id: number
  categoryId: number
  categoryName: string
  name: string
  reasons: ReasonCode[]
  harvestedAt: string | null
  weightGram: number
  basePrice: number
  /** 지금 판매가 (자동 할인 반영) */
  price: number
  /** 할인 중이면 basePrice, 아니면 null */
  originalPrice: number | null
  stock: number
  autoDiscount: boolean
  description: string
  imageUrls: string[]
  thumbnailUrl: string | null
  status: ProductStatus
}

/** GET /seller/orders — 내 상품이 들어 있는 주문 (items는 내 상품만) */
export interface SellerOrder {
  id: number
  orderNumber: string
  status: OrderStatus
  orderedAt: string
  /** 화면 설계: 「購入者 〇〇」 */
  buyerName: string
  receiverName: string
  receiverPhone: string
  zipcode: string
  address: string
  addressDetail: string
  items: {
    id: number
    productId: number
    name: string
    categoryName: string
    weightGram: number
    price: number
    quantity: number
    thumbnailUrl: string | null
  }[]
}

/** GET /seller/summary — 화면 13 위쪽 숫자 */
export interface SellerSummary {
  /** 출품 중 (재고 있음 · 정지 아님) */
  onSaleCount: number
  /** ORDERED 상태의 주문 수 */
  newOrderCount: number
  /** 이번 달(JST) 내 상품 판매액, 취소 제외 */
  monthSales: number
}
