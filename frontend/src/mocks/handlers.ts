import { delay, http, HttpResponse } from 'msw'
import type {
  AddressResult,
  ApiError,
  CartItem,
  Category,
  CreateOrderRequest,
  CreateReviewRequest,
  CreateReviewResponse,
  CreateOrderResponse,
  EmailCheckResponse,
  Me,
  OrderDetail,
  OrderStatus,
  Page,
  ProductFormRequest,
  ProductStatus,
  ProductDetail,
  ProductSummary,
  RescueStats,
  Review,
  SellerOrder,
  SellerProduct,
  SellerSummary,
  SignupRequest,
  TokenResponse,
} from '@/api/types'
import type { VegeKind } from '@/components/VegeIcon'
import { addDays, daysBetween, toJstDate, todayJst } from '@/lib/date'
import { imageProblem, MAX_IMAGES } from '@/lib/images'
import {
  addresses,
  buildOrder,
  categories,
  loadCarts,
  loadOrders,
  nextOrderNumber,
  products,
  reasonDescriptionOf,
  reviews,
  saveCarts,
  saveOrders,
  sellers,
  users,
  type MockOrder,
  type MockProduct,
  type MockReview,
} from './data'
import { mockImageSvg } from './images'

/**
 * 백엔드 없이 화면을 개발하기 위한 목업 API. 계정은 ./data.ts 참고.
 * 실제 서버는 refresh 토큰을 HttpOnly 쿠키로 내려주지만, 목업에서는 localStorage로 흉내 낸다.
 * 가입한 회원·숨김 처리는 메모리에만 있어서 새로고침하면 되돌아간다. 장바구니는 localStorage에 남는다.
 */
const SESSION_KEY = 'vegecari-mock-session'
const BASE = '/api/v1'

const toMe = ({ id, email, name, role, phone, zipcode, address, addressDetail }: Me): Me => ({
  id,
  email,
  name,
  role,
  phone,
  zipcode,
  address,
  addressDetail,
})
const tokenFor = (user: Me) => `mock-access-${user.id}`
const userFromAuth = (request: Request) => {
  const token = request.headers.get('Authorization')?.replace('Bearer ', '')
  return users.find((u) => tokenFor(u) === token)
}
const error = (status: number, code: string, message: string) =>
  HttpResponse.json<ApiError>({ code, message }, { status })
const unauthorized = () => error(401, 'AUTH_TOKEN_INVALID', 'ログインが必要です。')
const forbidden = () => error(403, 'FORBIDDEN', 'この操作を行う権限がありません。')
const productNotFound = () => error(404, 'PRODUCT_NOT_FOUND', '商品が見つかりませんでした。')

type NoParams = Record<string, never>

/* ---------- 판매자 목업 도우미 ---------- */

const sellerIdOf = (productId: number) => products.find((p) => p.id === productId)?.sellerId

const statusOf = (p: MockProduct): ProductStatus => (p.stopped ? 'STOPPED' : p.stock === 0 ? 'SOLD_OUT' : 'ON_SALE')

const toSellerProduct = (p: MockProduct): SellerProduct => ({
  id: p.id,
  categoryId: p.categoryId,
  categoryName: p.categoryName,
  name: p.name,
  reasons: p.reasons,
  harvestedAt: p.harvestedAt,
  weightGram: p.weightGram,
  basePrice: p.originalPrice ?? p.price,
  price: p.price,
  originalPrice: p.originalPrice,
  stock: p.stock,
  autoDiscount: p.autoDiscount,
  description: p.description,
  imageUrls: p.imageUrls,
  thumbnailUrl: p.thumbnailUrl,
  status: statusOf(p),
})

/** 내 상품이 들어 있는 주문 (items는 내 상품만) */
function sellerOrdersOf(sellerId: number): SellerOrder[] {
  return loadOrders().flatMap((o) => {
    const items = o.items.filter((i) => sellerIdOf(i.productId) === sellerId)
    if (items.length === 0) return []
    const buyer = users.find((u) => u.id === o.memberId)
    return [
      {
        id: o.id,
        orderNumber: o.orderNumber,
        status: o.status,
        orderedAt: o.orderedAt,
        buyerName: `購入者 ${(buyer?.name ?? o.receiverName).split(' ')[0]}`,
        receiverName: o.receiverName,
        receiverPhone: o.receiverPhone,
        zipcode: o.zipcode,
        address: o.address,
        addressDetail: o.addressDetail,
        items: items.map(({ id, productId, name, categoryName, weightGram, price, quantity, thumbnailUrl }) => ({
          id,
          productId,
          name,
          categoryName,
          weightGram,
          price,
          quantity,
          thumbnailUrl,
        })),
      },
    ]
  })
}

/** multipart의 request(JSON) · images(파일) 파트를 읽는다 */
async function readProductForm(request: Request) {
  const form = await request.formData()
  const part = form.get('request')
  if (!(part instanceof Blob)) return { error: error(400, 'INVALID_REQUEST', 'リクエストの形式が正しくありません。') }
  const body = JSON.parse(await part.text()) as ProductFormRequest
  const images = form.getAll('images').filter((v): v is File => v instanceof File)
  const bad = images.map(imageProblem).find(Boolean)
  if (bad) return { error: error(400, 'INVALID_IMAGE', bad) }
  return { body, images }
}

/** 서버 검사 흉내 (프론트 검사와 같은 규칙) */
function validateProduct(body: ProductFormRequest, imageCount: number) {
  if (imageCount < 1 || imageCount > MAX_IMAGES) return error(400, 'INVALID_IMAGES', `写真は1〜${MAX_IMAGES}枚です。`)
  if (!categories.some((c) => c.id === body.categoryId)) return error(400, 'INVALID_CATEGORY', '品目を選んでください。')
  if (!body.name?.trim() || body.name.trim().length > 40) return error(400, 'INVALID_NAME', '商品名は1〜40文字です。')
  if (!body.reasons?.length) return error(400, 'INVALID_REASONS', '規格外の理由を1つ以上選んでください。')
  const ints = [body.weightGram, body.basePrice, body.stock]
  if (ints.some((n) => !Number.isInteger(n)) || body.weightGram < 1 || body.basePrice < 1 || body.stock < 0) {
    return error(400, 'INVALID_NUMBER', '重さ・価格・在庫を正しく入力してください。')
  }
  return null
}

const discountRate = (p: ProductSummary) => (p.originalPrice ? (p.originalPrice - p.price) / p.originalPrice : 0)
const daysSinceHarvest = (p: ProductSummary) => (p.harvestedAt ? daysBetween(p.harvestedAt, todayJst()) : null)

const harvestOf = (p: ProductSummary) => {
  const days = daysSinceHarvest(p)
  if (days === null) return 'AFTER_ORDER'
  return days <= 0 ? 'TODAY' : days === 1 ? 'YESTERDAY' : 'OLDER'
}

const toSummary = (p: MockProduct): ProductSummary => ({
  id: p.id,
  name: p.name,
  categoryId: p.categoryId,
  categoryName: p.categoryName,
  weightGram: p.weightGram,
  price: p.price,
  originalPrice: p.originalPrice,
  stock: p.stock,
  harvestedAt: p.harvestedAt,
  reasons: p.reasons,
  thumbnailUrl: p.thumbnailUrl,
  sellerName: p.sellerName,
})

const visibleReviewsOf = (sellerId: number) => reviews.filter((r) => r.sellerId === sellerId && !r.hidden)
/** 구매자에게 보이는 상품: 관리자 숨김·출품 정지가 아닌 것 */
const findProduct = (id: number) => products.find((p) => p.id === id && !p.hidden && !p.stopped)

/** 자동 할인 규칙 (임시): 수확 2일 후 -10%, 3일 후 -20% → 내일 적용될 할인율 */
const nextDiscountRate = (p: MockProduct) => {
  const days = daysSinceHarvest(p)
  return days === 1 ? 10 : days === 2 ? 20 : null
}

const toDetail = (p: MockProduct): ProductDetail => {
  const seller = sellers.find((s) => s.id === p.sellerId)!
  const sellerReviews = visibleReviewsOf(p.sellerId)
  const avg = sellerReviews.length ? sellerReviews.reduce((s, r) => s + r.rating, 0) / sellerReviews.length : null
  return {
    ...toSummary(p),
    sellerId: p.sellerId,
    sellerArea: seller.area,
    sellerRating: avg === null ? null : Math.round(avg * 10) / 10,
    sellerReviewCount: sellerReviews.length,
    description: p.description,
    reasonDescription: p.reasonDescription,
    imageUrls: p.imageUrls,
    nextDiscountRate: nextDiscountRate(p),
  }
}

const toReview = ({ sellerId: _s, hidden: _h, ...r }: MockReview): Review => r

/** 장바구니는 구매자·판매자만 */
const cartOwner = (request: Request) => {
  const user = userFromAuth(request)
  if (!user) return { response: unauthorized() }
  if (user.role === 'ADMIN') return { response: forbidden() }
  return { user }
}

export const handlers = [
  /* ---------- 인증 ---------- */

  http.post<NoParams, { email: string; password: string }, TokenResponse | ApiError>(
    `${BASE}/auth/login`,
    async ({ request }) => {
      const { email, password } = await request.json()
      const user = users.find((u) => u.email === email)
      if (!user || user.password !== password) {
        return error(401, 'AUTH_INVALID_CREDENTIALS', 'メールアドレスまたはパスワードが正しくありません。')
      }
      localStorage.setItem(SESSION_KEY, String(user.id))
      return HttpResponse.json({ accessToken: tokenFor(user) })
    },
  ),

  http.post<NoParams, never, TokenResponse | ApiError>(`${BASE}/auth/reissue`, () => {
    const user = users.find((u) => String(u.id) === localStorage.getItem(SESSION_KEY))
    if (!user) return error(401, 'AUTH_REFRESH_INVALID', 'ログインが必要です。')
    return HttpResponse.json({ accessToken: tokenFor(user) })
  }),

  http.post(`${BASE}/auth/logout`, () => {
    localStorage.removeItem(SESSION_KEY)
    return new HttpResponse(null, { status: 204 })
  }),

  /* ---------- 회원 ---------- */

  http.get<NoParams, never, Me | ApiError>(`${BASE}/members/me`, ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    return HttpResponse.json(toMe(user))
  }),

  http.post<NoParams, { email: string }, EmailCheckResponse>(`${BASE}/members/email-check`, async ({ request }) => {
    const { email } = await request.json()
    await delay(300)
    return HttpResponse.json({ available: !users.some((u) => u.email === email) })
  }),

  http.post<NoParams, SignupRequest, { id: number } | ApiError>(`${BASE}/members`, async ({ request }) => {
    const body = await request.json()
    await delay(400)
    if (users.some((u) => u.email === body.email)) {
      return error(409, 'MEMBER_EMAIL_DUPLICATED', 'このメールアドレスはすでに登録されています。')
    }
    const id = Math.max(...users.map((u) => u.id)) + 1
    const { email, name, role, password, phone, zipcode, address, addressDetail } = body
    users.push({ id, email, name, role, password, phone, zipcode, address, addressDetail })
    return HttpResponse.json({ id }, { status: 201 })
  }),

  http.get<NoParams, never, AddressResult | ApiError>(`${BASE}/addresses`, async ({ request }) => {
    const zipcode = new URL(request.url).searchParams.get('zipcode') ?? ''
    await delay(300)
    const found = addresses[zipcode]
    if (!found) return error(404, 'ADDRESS_NOT_FOUND', '該当する住所が見つかりませんでした。')
    return HttpResponse.json({ zipcode, ...found })
  }),

  /* ---------- 상품 ---------- */

  http.get(`${BASE}/categories`, () => HttpResponse.json<Category[]>(categories)),

  http.get<NoParams, never, Page<ProductSummary>>(`${BASE}/products`, async ({ request }) => {
    const q = new URL(request.url).searchParams
    const keyword = q.get('keyword')?.trim()
    const categoryIds = q.getAll('categoryId').map(Number)
    const reasons = q.getAll('reason')
    const harvests = q.getAll('harvest')
    const discounted = q.get('discounted') === 'true'
    const sort = q.get('sort') ?? 'LATEST'
    const page = Number(q.get('page') ?? 0)
    const size = Number(q.get('size') ?? 12)

    let list = products.filter(
      (p) =>
        !p.hidden &&
        !p.stopped &&
        (!keyword || p.name.includes(keyword) || p.categoryName.includes(keyword)) &&
        (categoryIds.length === 0 || categoryIds.includes(p.categoryId)) &&
        (reasons.length === 0 || p.reasons.some((r) => reasons.includes(r))) &&
        (harvests.length === 0 || harvests.includes(harvestOf(p))) &&
        (!discounted || discountRate(p) > 0),
    )

    list = [...list].sort((a, b) =>
      sort === 'PRICE_ASC' ? a.price - b.price : sort === 'DISCOUNT' ? discountRate(b) - discountRate(a) : b.id - a.id,
    )

    await delay(350)
    const totalPages = Math.ceil(list.length / size)
    return HttpResponse.json({
      content: list.slice(page * size, page * size + size).map(toSummary),
      totalElements: list.length,
      totalPages,
      number: page,
      size,
      last: page >= totalPages - 1,
    })
  }),

  http.get<{ productId: string }, never, ProductDetail | ApiError>(
    `${BASE}/products/:productId`,
    async ({ params, request }) => {
      await delay(300)
      // 출품 정지한 상품은 판매자 본인만 볼 수 있다
      const product = products.find((p) => p.id === Number(params.productId) && !p.hidden)
      const visible = product && (!product.stopped || product.sellerId === userFromAuth(request)?.id)
      return visible ? HttpResponse.json(toDetail(product)) : productNotFound()
    },
  ),

  /* ---------- 리뷰 ---------- */

  http.get<{ sellerId: string }, never, Page<Review>>(
    `${BASE}/sellers/:sellerId/reviews`,
    async ({ params, request }) => {
      const q = new URL(request.url).searchParams
      const page = Number(q.get('page') ?? 0)
      const size = Number(q.get('size') ?? 10)
      const list = visibleReviewsOf(Number(params.sellerId)).sort((a, b) => b.createdAt.localeCompare(a.createdAt))
      const totalPages = Math.ceil(list.length / size)
      await delay(250)
      return HttpResponse.json({
        content: list.slice(page * size, page * size + size).map(toReview),
        totalElements: list.length,
        totalPages,
        number: page,
        size,
        last: page >= totalPages - 1,
      })
    },
  ),

  /** multipart: request(JSON) + images(파일 0~5장). 목업은 사진을 blob: 주소로만 보관한다 (새로고침하면 사라짐). */
  http.post<NoParams, never, CreateReviewResponse | ApiError>(`${BASE}/reviews`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    if (user.role === 'ADMIN') return forbidden()
    const form = await request.formData()
    const part = form.get('request')
    if (!(part instanceof Blob)) return error(400, 'INVALID_REQUEST', 'リクエストの形式が正しくありません。')
    const body = JSON.parse(await part.text()) as CreateReviewRequest
    const images = form.getAll('images').filter((v): v is File => v instanceof File)
    await delay(600)

    // 분석서: 거래 완료된 주문 상품에만, 주문 상품 1건당 1번
    const orders = loadOrders()
    const order = orders.find((o) => o.memberId === user.id && o.items.some((i) => i.id === body.orderItemId))
    const item = order?.items.find((i) => i.id === body.orderItemId)
    if (!order || !item) return error(404, 'ORDER_ITEM_NOT_FOUND', '注文した商品が見つかりませんでした。')
    if (order.status !== 'DELIVERED') return error(403, 'REVIEW_NOT_ALLOWED', '取引完了後にレビューを書けます。')
    if (item.reviewed) return error(409, 'REVIEW_ALREADY_EXISTS', 'この商品のレビューは投稿済みです。')

    const content = body.content?.trim() ?? ''
    if (!Number.isInteger(body.rating) || body.rating < 1 || body.rating > 5) {
      return error(400, 'INVALID_RATING', '評価は1〜5で選んでください。')
    }
    if (content.length < 1 || content.length > 500)
      return error(400, 'INVALID_CONTENT', 'レビュー内容は1〜500文字です。')
    if (images.length > MAX_IMAGES) return error(400, 'TOO_MANY_IMAGES', `写真は${MAX_IMAGES}枚までです。`)
    const bad = images.map(imageProblem).find(Boolean)
    if (bad) return error(400, 'INVALID_IMAGE', bad)

    const product = products.find((p) => p.id === item.productId)
    if (!product) return error(404, 'PRODUCT_NOT_FOUND', '商品が見つかりませんでした。')
    const review: MockReview = {
      id: Math.max(0, ...reviews.map((r) => r.id)) + 1,
      sellerId: product.sellerId,
      memberId: user.id,
      // 화면 설계: 「購入者 〇〇」 (성만)
      memberName: `購入者 ${user.name.split(' ')[0]}`,
      rating: body.rating,
      content,
      imageUrls: images.map((f) => URL.createObjectURL(f)),
      createdAt: new Date().toISOString(),
      hidden: false,
    }
    reviews.unshift(review)
    item.reviewed = true
    saveOrders(orders)
    return HttpResponse.json({ reviewId: review.id }, { status: 201 })
  }),

  http.delete<{ reviewId: string }>(`${BASE}/reviews/:reviewId`, ({ params, request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    const review = reviews.find((r) => r.id === Number(params.reviewId) && !r.hidden)
    if (!review) return error(404, 'REVIEW_NOT_FOUND', 'レビューが見つかりませんでした。')
    if (review.memberId !== user.id) return forbidden()
    review.hidden = true
    return new HttpResponse(null, { status: 204 })
  }),

  /* ---------- 관리자 ---------- */

  http.patch<{ productId: string }, { visible: boolean }>(
    `${BASE}/admin/products/:productId/visibility`,
    async ({ params, request }) => {
      if (userFromAuth(request)?.role !== 'ADMIN') return forbidden()
      const product = products.find((p) => p.id === Number(params.productId))
      if (!product) return productNotFound()
      product.hidden = !(await request.json()).visible
      return new HttpResponse(null, { status: 204 })
    },
  ),

  http.patch<{ reviewId: string }, { visible: boolean }>(
    `${BASE}/admin/reviews/:reviewId/visibility`,
    async ({ params, request }) => {
      if (userFromAuth(request)?.role !== 'ADMIN') return forbidden()
      const review = reviews.find((r) => r.id === Number(params.reviewId))
      if (!review) return error(404, 'REVIEW_NOT_FOUND', 'レビューが見つかりませんでした。')
      review.hidden = !(await request.json()).visible
      return new HttpResponse(null, { status: 204 })
    },
  ),

  /* ---------- 장바구니 ---------- */

  http.get<NoParams, never, CartItem[] | ApiError>(`${BASE}/cart`, async ({ request }) => {
    const { user, response } = cartOwner(request)
    if (!user) return response
    await delay(250)
    const rows = loadCarts()[user.id] ?? []
    const items = rows.flatMap((row): CartItem[] => {
      const p = findProduct(row.productId)
      return p ? [{ ...toSummary(p), id: row.id, productId: p.id, quantity: row.quantity }] : []
    })
    return HttpResponse.json(items)
  }),

  http.post<NoParams, { productId: number; quantity: number }>(`${BASE}/cart/items`, async ({ request }) => {
    const { user, response } = cartOwner(request)
    if (!user) return response
    const { productId, quantity } = await request.json()
    const product = findProduct(productId)
    if (!product) return productNotFound()

    const carts = loadCarts()
    const rows = carts[user.id] ?? []
    const existing = rows.find((r) => r.productId === productId)
    const nextQuantity = (existing?.quantity ?? 0) + quantity
    if (nextQuantity > product.stock) {
      return error(409, 'CART_STOCK_EXCEEDED', `在庫が足りません（残り${product.stock}点）。`)
    }
    if (existing) existing.quantity = nextQuantity
    else rows.push({ id: Date.now(), productId, quantity })
    carts[user.id] = rows
    saveCarts(carts)
    await delay(250)
    return new HttpResponse(null, { status: 201 })
  }),

  http.patch<{ cartItemId: string }, { quantity: number }>(
    `${BASE}/cart/items/:cartItemId`,
    async ({ params, request }) => {
      const { user, response } = cartOwner(request)
      if (!user) return response
      const { quantity } = await request.json()
      const carts = loadCarts()
      const row = carts[user.id]?.find((r) => r.id === Number(params.cartItemId))
      if (!row) return error(404, 'CART_ITEM_NOT_FOUND', 'カートの商品が見つかりませんでした。')
      const product = findProduct(row.productId)
      if (!product || quantity < 1 || quantity > product.stock) {
        return error(409, 'CART_STOCK_EXCEEDED', `在庫が足りません（残り${product?.stock ?? 0}点）。`)
      }
      row.quantity = quantity
      saveCarts(carts)
      await delay(200)
      return new HttpResponse(null, { status: 204 })
    },
  ),

  http.delete<{ cartItemId: string }>(`${BASE}/cart/items/:cartItemId`, async ({ params, request }) => {
    const { user, response } = cartOwner(request)
    if (!user) return response
    const carts = loadCarts()
    carts[user.id] = (carts[user.id] ?? []).filter((r) => r.id !== Number(params.cartItemId))
    saveCarts(carts)
    await delay(200)
    return new HttpResponse(null, { status: 204 })
  }),

  /* ---------- 주문 ---------- */

  http.post<NoParams, CreateOrderRequest, CreateOrderResponse | ApiError>(`${BASE}/orders`, async ({ request }) => {
    const { user, response } = cartOwner(request)
    if (!user) return response
    const body = await request.json()
    await delay(500)

    // 장바구니에서 고른 항목 또는 바로 구매 한 건
    const carts = loadCarts()
    const cartRows = carts[user.id] ?? []
    const requested = body.directItem
      ? [body.directItem]
      : (body.cartItemIds ?? []).flatMap((id) => cartRows.filter((r) => r.id === id))
    if (requested.length === 0) return error(400, 'ORDER_EMPTY', '注文する商品がありません。')

    const lines: { product: MockProduct; quantity: number }[] = []
    for (const { productId, quantity } of requested) {
      const product = findProduct(productId)
      if (!product) return error(409, 'ORDER_PRODUCT_UNAVAILABLE', '販売が終了した商品が含まれています。')
      if (product.sellerId === user.id) return error(409, 'ORDER_OWN_PRODUCT', '自分が出品した商品は注文できません。')
      if (quantity < 1 || quantity > product.stock) {
        return error(409, 'ORDER_OUT_OF_STOCK', `「${product.name}」の在庫が足りません（残り${product.stock}点）。`)
      }
      lines.push({ product, quantity })
    }

    // 실제 서버: 재고 차감 + 주문 저장 + 장바구니 삭제를 한 트랜잭션으로
    lines.forEach(({ product, quantity }) => (product.stock -= quantity))
    if (body.cartItemIds) {
      carts[user.id] = cartRows.filter((r) => !body.cartItemIds!.includes(r.id))
      saveCarts(carts)
    }

    const orders = loadOrders()
    const order = buildOrder(
      {
        id: Math.max(0, ...orders.map((o) => o.id)) + 1,
        memberId: user.id,
        orderNumber: nextOrderNumber(orders, todayJst()),
        status: 'ORDERED',
        orderedAt: new Date().toISOString(),
        receiverName: body.receiverName,
        receiverPhone: body.receiverPhone,
        zipcode: body.zipcode,
        address: body.address,
        addressDetail: body.addressDetail,
      },
      lines,
    )
    saveOrders([...orders, order])
    return HttpResponse.json({ orderId: order.id, orderNumber: order.orderNumber }, { status: 201 })
  }),

  http.get<NoParams, never, Page<OrderDetail> | ApiError>(`${BASE}/orders`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    await delay(300)
    const url = new URL(request.url)
    const status = url.searchParams.get('status') as OrderStatus | null
    const page = Number(url.searchParams.get('page') ?? 0)
    const size = Number(url.searchParams.get('size') ?? 10)
    const mine = loadOrders()
      .filter((o) => o.memberId === user.id && (!status || o.status === status))
      .sort((a, b) => b.orderedAt.localeCompare(a.orderedAt))
      .map(({ memberId: _m, ...detail }) => detail)
    const content = mine.slice(page * size, (page + 1) * size)
    return HttpResponse.json({
      content,
      totalElements: mine.length,
      totalPages: Math.max(1, Math.ceil(mine.length / size)),
      number: page,
      size,
      last: (page + 1) * size >= mine.length,
    })
  }),

  http.patch<{ orderId: string }, never, ApiError | null>(
    `${BASE}/orders/:orderId/cancel`,
    async ({ params, request }) => {
      const user = userFromAuth(request)
      if (!user) return unauthorized()
      await delay(400)
      const orders = loadOrders()
      const order = orders.find((o) => o.id === Number(params.orderId) && o.memberId === user.id)
      if (!order) return error(404, 'ORDER_NOT_FOUND', '注文が見つかりませんでした。')
      if (order.status !== 'ORDERED') {
        return error(409, 'ORDER_NOT_CANCELABLE', '発送準備に入った注文はキャンセルできません。')
      }
      order.status = 'CANCELED'
      // 실제 서버: 상태 변경과 재고 복구를 한 트랜잭션으로
      order.items.forEach((item) => {
        const product = products.find((p) => p.id === item.productId)
        if (product) product.stock += item.quantity
      })
      saveOrders(orders)
      return new HttpResponse(null, { status: 204 })
    },
  ),

  http.delete<NoParams, never, ApiError | null>(`${BASE}/members/me`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    await delay(400)
    users.splice(users.indexOf(user), 1)
    localStorage.removeItem(SESSION_KEY)
    return new HttpResponse(null, { status: 204 })
  }),

  http.get<{ orderId: string }, never, OrderDetail | ApiError>(
    `${BASE}/orders/:orderId`,
    async ({ params, request }) => {
      const user = userFromAuth(request)
      if (!user) return unauthorized()
      await delay(250)
      const order = loadOrders().find((o) => o.id === Number(params.orderId) && o.memberId === user.id)
      if (!order) return error(404, 'ORDER_NOT_FOUND', '注文が見つかりませんでした。')
      const { memberId: _m, ...detail } = order
      return HttpResponse.json(detail)
    },
  ),

  http.get<NoParams, never, RescueStats | ApiError>(`${BASE}/members/me/rescue`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    await delay(200)
    const month = todayJst().slice(0, 7)
    const mine = loadOrders().filter((o: MockOrder) => o.memberId === user.id && o.status !== 'CANCELED')
    const thisMonth = mine.filter((o) => toJstDate(o.orderedAt).startsWith(month))
    return HttpResponse.json({
      totalGram: mine.reduce((s, o) => s + o.rescuedGram, 0),
      monthGram: thisMonth.reduce((s, o) => s + o.rescuedGram, 0),
      monthOrderCount: thisMonth.length,
    })
  }),

  /* ---------- 판매자 (화면 12 · 13) ---------- */

  http.post<NoParams, never, { productId: number } | ApiError>(`${BASE}/products`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    if (user.role !== 'SELLER') return forbidden()
    const parsed = await readProductForm(request)
    if ('error' in parsed) return parsed.error
    const { body, images } = parsed
    if (!body.harvest) return error(400, 'INVALID_HARVEST', '収穫日を選んでください。')
    const problem = validateProduct(body, images.length)
    if (problem) return problem
    await delay(700)

    const category = categories.find((c) => c.id === body.categoryId)!
    const seller = sellers.find((s) => s.id === user.id)
    const imageUrls = images.map((f) => URL.createObjectURL(f))
    const product: MockProduct = {
      id: Math.max(...products.map((p) => p.id)) + 1,
      name: body.name.trim(),
      categoryId: category.id,
      categoryName: category.name,
      weightGram: body.weightGram,
      price: body.basePrice,
      originalPrice: null,
      stock: body.stock,
      harvestedAt: body.harvest === 'AFTER_ORDER' ? null : addDays(todayJst(), body.harvest === 'TODAY' ? 0 : -1),
      reasons: body.reasons,
      thumbnailUrl: imageUrls[0],
      sellerName: seller?.farmName ?? user.name,
      sellerId: user.id,
      description: body.description.trim(),
      reasonDescription: reasonDescriptionOf(body.reasons),
      imageUrls,
      hidden: false,
      stopped: false,
      autoDiscount: body.autoDiscount,
    }
    products.unshift(product)
    return HttpResponse.json({ productId: product.id }, { status: 201 })
  }),

  http.patch<{ productId: string }, never, ApiError | null>(
    `${BASE}/products/:productId`,
    async ({ params, request }) => {
      const user = userFromAuth(request)
      if (!user) return unauthorized()
      const product = products.find((p) => p.id === Number(params.productId) && !p.hidden)
      if (!product) return productNotFound()
      if (product.sellerId !== user.id) return forbidden()
      const parsed = await readProductForm(request)
      if ('error' in parsed) return parsed.error
      const { body, images } = parsed
      const kept = (body.keepImageUrls ?? []).filter((url) => product.imageUrls.includes(url))
      const problem = validateProduct(body, kept.length + images.length)
      if (problem) return problem
      await delay(600)

      const category = categories.find((c) => c.id === body.categoryId)!
      // 할인 중이면 같은 비율을 새 기본 가격에 적용한다 (실제 규칙은 서버가 날짜로 계산)
      const ratio = product.originalPrice ? product.price / product.originalPrice : 1
      const discounted = body.autoDiscount && ratio < 1
      Object.assign(product, {
        name: body.name.trim(),
        categoryId: category.id,
        categoryName: category.name,
        reasons: body.reasons,
        weightGram: body.weightGram,
        price: discounted ? Math.round(body.basePrice * ratio) : body.basePrice,
        originalPrice: discounted ? body.basePrice : null,
        stock: body.stock,
        autoDiscount: body.autoDiscount,
        description: body.description.trim(),
        reasonDescription: reasonDescriptionOf(body.reasons),
        imageUrls: [...kept, ...images.map((f) => URL.createObjectURL(f))],
      })
      product.thumbnailUrl = product.imageUrls[0]
      return new HttpResponse(null, { status: 204 })
    },
  ),

  http.patch<{ productId: string }, { status: ProductStatus }, ApiError | null>(
    `${BASE}/products/:productId/status`,
    async ({ params, request }) => {
      const user = userFromAuth(request)
      if (!user) return unauthorized()
      const product = products.find((p) => p.id === Number(params.productId) && !p.hidden)
      if (!product) return productNotFound()
      if (product.sellerId !== user.id) return forbidden()
      const { status } = await request.json()
      if (status !== 'ON_SALE' && status !== 'STOPPED') return error(400, 'INVALID_STATUS', '状態が正しくありません。')
      await delay(300)
      product.stopped = status === 'STOPPED'
      return new HttpResponse(null, { status: 204 })
    },
  ),

  http.get<NoParams, never, SellerProduct[] | ApiError>(`${BASE}/seller/products`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    if (user.role !== 'SELLER') return forbidden()
    await delay(300)
    return HttpResponse.json(
      products
        .filter((p) => p.sellerId === user.id && !p.hidden)
        .sort((a, b) => b.id - a.id)
        .map(toSellerProduct),
    )
  }),

  http.get<NoParams, never, SellerOrder[] | ApiError>(`${BASE}/seller/orders`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    if (user.role !== 'SELLER') return forbidden()
    const statuses = new URL(request.url).searchParams.getAll('status')
    await delay(300)
    return HttpResponse.json(
      sellerOrdersOf(user.id)
        .filter((o) => statuses.length === 0 || statuses.includes(o.status))
        .sort((a, b) => b.orderedAt.localeCompare(a.orderedAt)),
    )
  }),

  http.patch<{ orderId: string }, { status: OrderStatus }, ApiError | null>(
    `${BASE}/seller/orders/:orderId/status`,
    async ({ params, request }) => {
      const user = userFromAuth(request)
      if (!user) return unauthorized()
      if (user.role !== 'SELLER') return forbidden()
      const { status } = await request.json()
      const orders = loadOrders()
      const order = orders.find((o) => o.id === Number(params.orderId))
      if (!order || !order.items.some((i) => sellerIdOf(i.productId) === user.id)) {
        return error(404, 'ORDER_NOT_FOUND', '注文が見つかりませんでした。')
      }
      // 분석서: ORDERED → SHIPPING → DELIVERED 순서로만
      const next: Partial<Record<OrderStatus, OrderStatus>> = { ORDERED: 'SHIPPING', SHIPPING: 'DELIVERED' }
      if (next[order.status] !== status) {
        return error(409, 'ORDER_STATUS_CONFLICT', 'この注文の状態は変更できません。画面を更新してください。')
      }
      await delay(300)
      order.status = status
      saveOrders(orders)
      return new HttpResponse(null, { status: 204 })
    },
  ),

  http.get<NoParams, never, SellerSummary | ApiError>(`${BASE}/seller/summary`, async ({ request }) => {
    const user = userFromAuth(request)
    if (!user) return unauthorized()
    if (user.role !== 'SELLER') return forbidden()
    await delay(200)
    const month = todayJst().slice(0, 7)
    const mine = sellerOrdersOf(user.id)
    return HttpResponse.json({
      onSaleCount: products.filter((p) => p.sellerId === user.id && !p.hidden && !p.stopped && p.stock > 0).length,
      newOrderCount: mine.filter((o) => o.status === 'ORDERED').length,
      monthSales: mine
        .filter((o) => o.status !== 'CANCELED' && toJstDate(o.orderedAt).startsWith(month))
        .reduce((sum, o) => sum + o.items.reduce((s, i) => s + i.price * i.quantity, 0), 0),
    })
  }),

  /* ---------- 목업 사진 (실제로는 S3 주소) ---------- */

  http.get<{ kind: string; file: string }>('/mock-images/:kind/:file', ({ params }) => {
    const variant = Number.parseInt(params.file, 10) || 0
    return new HttpResponse(mockImageSvg(params.kind as VegeKind, variant), {
      headers: { 'Content-Type': 'image/svg+xml', 'Cache-Control': 'max-age=3600' },
    })
  }),
]
