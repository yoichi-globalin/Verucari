import { api } from './client'
import type { Category, Page, ProductDetail, ProductSearchParams, ProductSummary, Review } from './types'

export async function fetchCategories() {
  const { data } = await api.get<Category[]>('/categories')
  return data
}

export async function fetchProducts({ discounted, ...params }: ProductSearchParams) {
  const { data } = await api.get<Page<ProductSummary>>('/products', {
    // discounted=false는 보내지 않는다 (조건 없음)
    params: { ...params, discounted: discounted || undefined },
  })
  return data
}

export async function fetchProduct(productId: number) {
  const { data } = await api.get<ProductDetail>(`/products/${productId}`)
  return data
}

export async function fetchSellerReviews(sellerId: number, page = 0, size = 3) {
  const { data } = await api.get<Page<Review>>(`/sellers/${sellerId}/reviews`, { params: { page, size } })
  return data
}

/** 본인 리뷰 삭제 */
export async function deleteReview(reviewId: number) {
  await api.delete(`/reviews/${reviewId}`)
}

/* ---------- 관리자 (05-A: 화면에서는 「削除」, API는 숨김 처리) ---------- */

export async function hideProduct(productId: number) {
  await api.patch(`/admin/products/${productId}/visibility`, { visible: false })
}

export async function hideReview(reviewId: number) {
  await api.patch(`/admin/reviews/${reviewId}/visibility`, { visible: false })
}
