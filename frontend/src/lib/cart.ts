import type { CartItem } from '@/api/types'

/** 送料 (임시: 주문 1건당 고정). 최종 금액은 주문할 때 서버가 다시 계산한다. */
export const SHIPPING_FEE = 600

/** 화면 설계서 06 합계: 商品合計(할인 전) − 割引 + 送料 = お支払い予定金額 */
export function summarize(items: Pick<CartItem, 'price' | 'originalPrice' | 'quantity'>[]) {
  const subtotal = items.reduce((sum, i) => sum + (i.originalPrice ?? i.price) * i.quantity, 0)
  const discount = items.reduce((sum, i) => sum + ((i.originalPrice ?? i.price) - i.price) * i.quantity, 0)
  const shipping = items.length > 0 ? SHIPPING_FEE : 0
  return { subtotal, discount, shipping, total: subtotal - discount + shipping }
}

export const yen = (n: number) => `¥${n.toLocaleString('ja-JP')}`
