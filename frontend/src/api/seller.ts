import { api } from './client'
import type {
  OrderStatus,
  ProductFormRequest,
  ProductStatus,
  SellerOrder,
  SellerProduct,
  SellerSummary,
} from './types'

/** request(JSON) + images(파일) multipart. 리뷰 작성(api/reviews.ts)과 같은 방식 */
function productForm(request: ProductFormRequest, images: File[]) {
  const form = new FormData()
  form.append('request', new Blob([JSON.stringify(request)], { type: 'application/json' }))
  images.forEach((file) => form.append('images', file))
  return form
}

export async function createProduct(request: ProductFormRequest, images: File[]) {
  const { data } = await api.post<{ productId: number }>('/products', productForm(request, images))
  return data
}

export async function updateProduct(productId: number, request: ProductFormRequest, images: File[]) {
  await api.patch(`/products/${productId}`, productForm(request, images))
}

/** 출품 정지 · 재개 */
export async function setProductStatus(productId: number, status: Extract<ProductStatus, 'ON_SALE' | 'STOPPED'>) {
  await api.patch(`/products/${productId}/status`, { status })
}

export async function fetchSellerSummary() {
  const { data } = await api.get<SellerSummary>('/seller/summary')
  return data
}

export async function fetchSellerProducts() {
  const { data } = await api.get<SellerProduct[]>('/seller/products')
  return data
}

/** status를 여러 개 주면 그중 하나인 주문 (status=ORDERED&status=SHIPPING) */
export async function fetchSellerOrders(status: OrderStatus[]) {
  const { data } = await api.get<SellerOrder[]>('/seller/orders', { params: { status } })
  return data
}

/** 분석서: ORDERED → SHIPPING → DELIVERED 순서로만 */
export async function updateSellerOrderStatus(orderId: number, status: Extract<OrderStatus, 'SHIPPING' | 'DELIVERED'>) {
  await api.patch(`/seller/orders/${orderId}/status`, { status })
}
