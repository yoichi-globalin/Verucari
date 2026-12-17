import type { OrderDetail, OrderStatus, Role } from '@/api/types'

/** 화면 설계서 10의 탭 문구 (SHIPPING은 분석서의 「발송 · 거래 예정」) */
export const ORDER_STATUS_LABEL: Record<OrderStatus, string> = {
  ORDERED: '注文完了',
  SHIPPING: '発送準備中',
  DELIVERED: '取引完了',
  CANCELED: 'キャンセル',
}

export const ORDER_TABS: { value: OrderStatus | undefined; label: string }[] = [
  { value: undefined, label: 'すべて' },
  { value: 'ORDERED', label: ORDER_STATUS_LABEL.ORDERED },
  { value: 'SHIPPING', label: ORDER_STATUS_LABEL.SHIPPING },
  { value: 'DELIVERED', label: ORDER_STATUS_LABEL.DELIVERED },
  { value: 'CANCELED', label: ORDER_STATUS_LABEL.CANCELED },
]

export const isOrderStatus = (s: string | null): s is OrderStatus =>
  s === 'ORDERED' || s === 'SHIPPING' || s === 'DELIVERED' || s === 'CANCELED'

/** 「曲がりきゅうり ほか 2点」 — 첫 상품 + 나머지 상품 종류 수 */
export const orderTitle = (order: OrderDetail) => {
  const [first, ...rest] = order.items
  return rest.length ? `${first.name} ほか ${rest.length}点` : first.name
}

export const ROLE_LABEL: Record<Role, string> = {
  USER: '購入者',
  SELLER: '出品者',
  ADMIN: '管理者',
}
