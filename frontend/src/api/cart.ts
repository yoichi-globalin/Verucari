import { useQuery } from '@tanstack/react-query'
import { useAuth } from '@/stores/auth'
import { api } from './client'
import type { CartItem } from './types'

export async function fetchCart() {
  const { data } = await api.get<CartItem[]>('/cart')
  return data
}

export async function addCartItem(productId: number, quantity: number) {
  await api.post('/cart/items', { productId, quantity })
}

export async function updateCartItem(cartItemId: number, quantity: number) {
  await api.patch(`/cart/items/${cartItemId}`, { quantity })
}

export async function removeCartItem(cartItemId: number) {
  await api.delete(`/cart/items/${cartItemId}`)
}

/** 계정을 바꿔 로그인해도 다른 사람 장바구니가 보이지 않게 회원 id를 키에 넣는다 */
export const cartKey = (userId: number | undefined) => ['cart', userId] as const

/** 장바구니 조회. 구매자·판매자만 (관리자는 장바구니 없음) */
export function useCart() {
  const user = useAuth((s) => s.user)
  return useQuery({
    queryKey: cartKey(user?.id),
    queryFn: fetchCart,
    enabled: user?.role === 'USER' || user?.role === 'SELLER',
  })
}
