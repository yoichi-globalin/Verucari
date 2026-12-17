import { api } from './client'
import type {
  CreateOrderRequest,
  CreateOrderResponse,
  OrderDetail,
  OrderSearchParams,
  Page,
  RescueStats,
} from './types'

export async function createOrder(request: CreateOrderRequest) {
  const { data } = await api.post<CreateOrderResponse>('/orders', request)
  return data
}

export async function fetchOrders(params: OrderSearchParams) {
  const { data } = await api.get<Page<OrderDetail>>('/orders', { params })
  return data
}

export async function fetchOrder(orderId: number) {
  const { data } = await api.get<OrderDetail>(`/orders/${orderId}`)
  return data
}

/** 주문 완료(ORDERED) 상태에서만 가능. 서버가 재고를 되돌린다. */
export async function cancelOrder(orderId: number) {
  await api.patch(`/orders/${orderId}/cancel`)
}

export async function fetchRescueStats() {
  const { data } = await api.get<RescueStats>('/members/me/rescue')
  return data
}
