import type { AddressResult, Category, Me, OrderDetail, ProductSummary, ReasonCode, Review } from '@/api/types'
import { summarize } from '@/lib/cart'
import { addDays, todayJst } from '@/lib/date'
import { vegeKindOf } from '@/lib/labels'
import { TEST_ACCOUNT } from './testAccount'

/**
 * 목업 데이터. 비밀번호는 목업 전용 테스트 값이다.
 *   buyer@example.com  · 구매자 (리뷰를 쓴 적 있음 → 상세에서 본인 리뷰 삭제 버튼 확인용)
 *   seller@example.com · 판매자 (さとう畑)
 *   admin@example.com  · 관리자 (상세에서 상품·리뷰 삭제 버튼 확인용)
 *   test@example.com   · 임시 테스트 구매자 (주문 · 리뷰 없음, 로그인 화면 하단에 안내)
 *   (공통 비밀번호: vegecari1)
 */
export const MOCK_PASSWORD = 'vegecari1'

const profile = (phone: string, zipcode: string, address: string, addressDetail: string) => ({
  phone,
  zipcode,
  address,
  addressDetail,
})

export const users: (Me & { password: string })[] = [
  {
    id: 1,
    email: 'buyer@example.com',
    name: '山田 太郎',
    role: 'USER',
    password: MOCK_PASSWORD,
    ...profile('090-1234-5678', '1500041', '東京都渋谷区神南', '1-2-3 ベジマンション 101'),
  },
  {
    id: 2,
    email: 'seller@example.com',
    name: '佐藤 花子',
    role: 'SELLER',
    password: MOCK_PASSWORD,
    ...profile('080-2345-6789', '2600013', '千葉県千葉市中央区中央', '4-5-6'),
  },
  {
    id: 3,
    email: 'admin@example.com',
    name: '管理者',
    role: 'ADMIN',
    password: MOCK_PASSWORD,
    ...profile('03-0000-0000', '1000001', '東京都千代田区千代田', '1-1'),
  },
  {
    id: 4,
    email: TEST_ACCOUNT.email,
    name: TEST_ACCOUNT.name,
    role: 'USER',
    password: TEST_ACCOUNT.password,
    ...profile('070-1111-2222', '1500041', '東京都渋谷区神南', '2-2-2'),
  },
]

export const categories: Category[] = ['じゃがいも', 'にんじん', 'きゅうり', 'トマト', '玉ねぎ', '大根'].map(
  (name, i) => ({ id: i + 1, name }),
)

export const addresses: Record<string, Omit<AddressResult, 'zipcode'>> = {
  '1000001': { prefecture: '東京都', city: '千代田区', town: '千代田' },
  '1500041': { prefecture: '東京都', city: '渋谷区', town: '神南' },
  '2600013': { prefecture: '千葉県', city: '千葉市中央区', town: '中央' },
  '5300001': { prefecture: '大阪府', city: '大阪市北区', town: '梅田' },
  '0600001': { prefecture: '北海道', city: '札幌市中央区', town: '北一条西' },
}

/** 판매 농가. id는 회원 id (id 2 = seller@example.com) */
export const sellers = [
  { id: 2, farmName: 'さとう畑', area: '千葉県' },
  { id: 10, farmName: '山田農園', area: '茨城県' },
  { id: 11, farmName: 'みどり農園', area: '長野県' },
]

const REASON_TEXT: Record<ReasonCode, string> = {
  BENT: '曲がりがあるため出荷規格から外れました。',
  SPLIT: '割れや二股があるため出荷できませんでした。',
  SMALL: '規格より小さいため出荷できませんでした。',
  LARGE: '規格より大きく育ったため出荷できませんでした。',
  SCAR: '表面に小さなキズがあるため出荷できませんでした。',
  COLOR: '色ムラがあるため出荷できませんでした。',
  OTHER: '見た目の理由で出荷できませんでした。',
}

type Row = [
  name: string,
  category: string,
  gram: number,
  price: number,
  original: number | null,
  daysAgo: number | null,
  reasons: ReasonCode[],
  stock: number,
]

// daysAgo: null = 注文後に収穫
const rows: Row[] = [
  ['曲がりきゅうり', 'きゅうり', 1000, 280, null, 0, ['BENT'], 12],
  ['二股にんじん', 'にんじん', 1000, 250, null, 0, ['SPLIT'], 8],
  ['太さふぞろいきゅうり', 'きゅうり', 1000, 260, null, 1, ['SMALL'], 10],
  ['小玉ねぎ', '玉ねぎ', 1000, 220, null, 1, ['SMALL'], 15],
  ['小さめトマト', 'トマト', 500, 304, 380, 3, ['SMALL'], 0],
  ['キズあり大根', '大根', 1200, 135, 150, 2, ['SCAR'], 6],
  ['先が黄色いきゅうり', 'きゅうり', 1000, 216, 240, 2, ['COLOR'], 8],
  ['ふぞろいじゃがいも', 'じゃがいも', 2000, 420, null, null, ['LARGE'], 20],
  ['割れトマト', 'トマト', 800, 320, 400, 3, ['SPLIT'], 5],
  ['ミニにんじん', 'にんじん', 500, 180, null, 0, ['SMALL'], 9],
  ['大きすぎ大根', '大根', 2500, 260, null, 1, ['LARGE'], 4],
  ['色ムラじゃがいも', 'じゃがいも', 1500, 300, 330, 2, ['COLOR'], 11],
  ['くねくねきゅうり', 'きゅうり', 800, 230, null, 0, ['BENT', 'SCAR'], 7],
  ['キズありトマト', 'トマト', 1000, 360, null, 1, ['SCAR'], 6],
  ['曲がりにんじん', 'にんじん', 1000, 240, 270, 2, ['BENT'], 10],
  ['皮むけ玉ねぎ', '玉ねぎ', 1500, 280, null, null, ['OTHER'], 12],
  ['大玉トマト', 'トマト', 1000, 400, null, 0, ['LARGE', 'COLOR'], 3],
  ['小粒じゃがいも', 'じゃがいも', 1000, 200, null, 1, ['SMALL'], 14],
  ['二股大根', '大根', 1500, 180, 200, 2, ['SPLIT'], 5],
  ['割れ玉ねぎ', '玉ねぎ', 1000, 190, null, 0, ['SPLIT'], 8],
  ['太短きゅうり', 'きゅうり', 1000, 250, null, null, ['OTHER'], 6],
  ['キズありにんじん', 'にんじん', 1000, 210, null, 1, ['SCAR'], 10],
]

export interface MockProduct extends ProductSummary {
  sellerId: number
  description: string
  reasonDescription: string
  imageUrls: string[]
  /** 관리자 숨김 (05-A) */
  hidden: boolean
  /** 판매자 출품 정지 (13) */
  stopped: boolean
  /** 자동 할인 사용 (12) */
  autoDiscount: boolean
}

/** 규격 외 사유 → 상세 화면 「規格外の理由」 문장 (출품 화면에는 입력칸이 없어서 사유로 만든다) */
export const reasonDescriptionOf = (reasons: ReasonCode[]) =>
  `${reasons.map((r) => REASON_TEXT[r]).join('')}味と栄養は正規品と変わりません。`

/** 배열 앞쪽이 최신 등록 상품 */
export const products: MockProduct[] = rows.map(
  ([name, category, weightGram, price, originalPrice, daysAgo, reasons, stock], i) => {
    const cat = categories.find((c) => c.name === category)!
    const seller = sellers[i % sellers.length]
    const kind = vegeKindOf(cat.name)
    // 사진 장수를 1~4장으로 섞는다 (목업 사진은 handlers의 /mock-images 가 그려 준다)
    const imageUrls = Array.from({ length: (i % 4) + 1 }, (_, n) => `/mock-images/${kind}/${n}.svg`)
    return {
      id: rows.length - i,
      name,
      categoryId: cat.id,
      categoryName: cat.name,
      weightGram,
      price,
      originalPrice,
      stock,
      harvestedAt: daysAgo === null ? null : addDays(todayJst(), -daysAgo),
      reasons,
      thumbnailUrl: imageUrls[0],
      sellerName: seller.farmName,
      sellerId: seller.id,
      description: `${seller.area}の${seller.farmName}で育てた${cat.name}です。見た目は少しちがいますが、味と栄養は正規品と変わりません。`,
      reasonDescription: reasonDescriptionOf(reasons),
      imageUrls,
      hidden: false,
      stopped: false,
      autoDiscount: daysAgo !== null,
    }
  },
)

export interface MockReview extends Review {
  sellerId: number
  hidden: boolean
}

const reviewRows: [
  sellerId: number,
  memberId: number,
  memberName: string,
  rating: number,
  content: string,
  daysAgo: number,
][] = [
  [2, 1, '購入者 山田', 5, '少し曲がっていますが味は普通のきゅうりと同じ。サラダでおいしくいただきました。', 7],
  [2, 4, '購入者 田中', 4, '量もたっぷりで新鮮でした。また買います。', 10],
  [2, 5, '購入者 鈴木', 5, '二股のにんじん、子どもが喜んでいました。甘くておいしいです。', 14],
  [2, 6, '購入者 高橋', 4, '小さめでしたが、お弁当にちょうどいいサイズでした。', 20],
  [10, 1, '購入者 山田', 4, 'キズは気にならない程度でした。煮物に使いました。', 5],
  [10, 7, '購入者 伊藤', 5, '形は不ぞろいでも、とても新鮮でした。', 9],
  [11, 8, '購入者 渡辺', 5, '色ムラがあっても味は濃くておいしかったです。', 3],
]

export const reviews: MockReview[] = reviewRows.map(
  ([sellerId, memberId, memberName, rating, content, daysAgo], i) => ({
    id: i + 1,
    sellerId,
    memberId,
    memberName,
    rating,
    content,
    imageUrls: [],
    createdAt: `${addDays(todayJst(), -daysAgo)}T10:00:00+09:00`,
    hidden: false,
  }),
)

/** 장바구니: 회원 id → 담긴 항목. 새로고침해도 남도록 localStorage에 저장한다. */
const CART_KEY = 'vegecari-mock-cart'
export type MockCartRow = { id: number; productId: number; quantity: number }

export function loadCarts(): Record<number, MockCartRow[]> {
  try {
    return JSON.parse(localStorage.getItem(CART_KEY) ?? '{}')
  } catch {
    return {}
  }
}

export function saveCarts(carts: Record<number, MockCartRow[]>) {
  localStorage.setItem(CART_KEY, JSON.stringify(carts))
}

/* ---------- 주문 ---------- */

export interface MockOrder extends OrderDetail {
  memberId: number
}

const ORDERS_KEY = 'vegecari-mock-orders'

/** YYYY-MM-DD → 20261215 */
const compactDate = (date: string) => date.replaceAll('-', '')

/** 같은 날 주문 순번: 20261215-0001 */
export function nextOrderNumber(orders: MockOrder[], date: string) {
  const prefix = compactDate(date)
  const count = orders.filter((o) => o.orderNumber.startsWith(prefix)).length
  return `${prefix}-${String(count + 1).padStart(4, '0')}`
}

/** 주문 한 건 만들기 (seed와 POST /orders 공용) */
export function buildOrder(
  base: Pick<
    MockOrder,
    | 'id'
    | 'memberId'
    | 'orderNumber'
    | 'status'
    | 'orderedAt'
    | 'receiverName'
    | 'receiverPhone'
    | 'zipcode'
    | 'address'
    | 'addressDetail'
  >,
  lines: { product: MockProduct; quantity: number }[],
): MockOrder {
  const { subtotal, discount, shipping, total } = summarize(
    lines.map(({ product, quantity }) => ({ price: product.price, originalPrice: product.originalPrice, quantity })),
  )
  return {
    ...base,
    itemsPrice: subtotal,
    discountPrice: discount,
    shippingFee: shipping,
    totalPrice: total,
    rescuedGram: lines.reduce((sum, { product, quantity }) => sum + product.weightGram * quantity, 0),
    items: lines.map(({ product, quantity }, i) => ({
      id: base.id * 100 + i,
      productId: product.id,
      name: product.name,
      categoryName: product.categoryName,
      weightGram: product.weightGram,
      price: product.price,
      quantity,
      thumbnailUrl: product.thumbnailUrl,
      sellerName: product.sellerName,
      reviewed: false,
    })),
  }
}

/** buyer@example.com 의 지난 주문 (마이페이지·주문 내역 화면 확인용) */
function seedOrders(): MockOrder[] {
  const buyer = users[0]
  const byName = (name: string) => products.find((p) => p.name === name)!
  const receiver = {
    receiverName: buyer.name,
    receiverPhone: buyer.phone,
    zipcode: buyer.zipcode,
    address: buyer.address,
    addressDetail: buyer.addressDetail,
  }
  const seeds: [daysAgo: number, status: MockOrder['status'], lines: [string, number][]][] = [
    [
      24,
      'DELIVERED',
      [
        ['ふぞろいじゃがいも', 2],
        ['小玉ねぎ', 3],
      ],
    ],
    [
      13,
      'DELIVERED',
      [
        ['小さめトマト', 2],
        ['キズありにんじん', 2],
      ],
    ],
    [8, 'SHIPPING', [['二股にんじん', 2]]],
    [
      3,
      'ORDERED',
      [
        ['くねくねきゅうり', 2],
        ['大きすぎ大根', 1],
      ],
    ],
  ]
  const orders: MockOrder[] = []
  seeds.forEach(([daysAgo, status, lines], i) => {
    const date = addDays(todayJst(), -daysAgo)
    orders.push(
      buildOrder(
        {
          id: i + 1,
          memberId: buyer.id,
          orderNumber: nextOrderNumber(orders, date),
          status,
          orderedAt: `${date}T19:30:00+09:00`,
          ...receiver,
        },
        lines.map(([name, quantity]) => ({ product: byName(name), quantity })),
      ),
    )
  })
  // 첫 주문의 じゃがいも는 리뷰를 이미 쓴 것으로 (상품마다 1번만 쓰는 규칙 확인용)
  orders[0].items[0].reviewed = true
  return orders
}

/** 주문은 새로고침해도 남도록 localStorage에 둔다 (처음에는 seed) */
export function loadOrders(): MockOrder[] {
  try {
    const saved = localStorage.getItem(ORDERS_KEY)
    if (saved) return JSON.parse(saved)
  } catch {
    /* 깨진 값이면 seed로 */
  }
  return seedOrders()
}

export function saveOrders(orders: MockOrder[]) {
  localStorage.setItem(ORDERS_KEY, JSON.stringify(orders))
}
