import { keepPreviousData, useInfiniteQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft } from 'lucide-react'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { errorMessage } from '@/api/client'
import { cancelOrder, fetchOrders } from '@/api/orders'
import type { OrderDetail, OrderStatus } from '@/api/types'
import { MyPageSidebar } from '@/components/mypage/MyPageMenu'
import { OrderCard } from '@/components/mypage/OrderCard'
import { Button, ConfirmDialog } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { isOrderStatus, ORDER_STATUS_LABEL, ORDER_TABS, orderTitle } from '@/lib/orders'
import { toast } from '@/stores/toast'

const PAGE_SIZE = 10

/** 거래 완료 주문의 리뷰 버튼: 아직 안 쓴 주문 상품마다 하나 */
function ReviewActions({ order }: { order: OrderDetail }) {
  const pending = order.items.filter((i) => !i.reviewed)
  if (pending.length === 0) {
    return <p className="text-center text-xs text-ink-soft">レビュー投稿済みです。ありがとうございました。</p>
  }
  if (order.items.length === 1) {
    return (
      <Link
        to={`/orders/${order.id}/items/${pending[0].id}/review`}
        className="flex h-11 items-center justify-center rounded-full bg-brown text-sm font-bold text-white hover:bg-brown-dark"
      >
        レビューを書く
      </Link>
    )
  }
  return (
    <ul className="space-y-1.5">
      {order.items.map((item) => (
        <li key={item.id} className="flex items-center justify-between gap-3 rounded-2xl bg-beige/60 px-3 py-2 text-xs">
          <span>{item.name}</span>
          {item.reviewed ? (
            <span className="text-ink-soft">投稿済み</span>
          ) : (
            <Link
              to={`/orders/${order.id}/items/${item.id}/review`}
              className="inline-flex h-8 shrink-0 items-center rounded-full bg-brown px-3 font-bold text-white hover:bg-brown-dark"
            >
              レビューを書く
            </Link>
          )}
        </li>
      ))}
    </ul>
  )
}

/** 画面 10 注文履歴 */
export function OrderHistoryPage() {
  const [params, setParams] = useSearchParams()
  const raw = params.get('status')
  const status: OrderStatus | undefined = isOrderStatus(raw) ? raw : undefined
  const queryClient = useQueryClient()
  const [canceling, setCanceling] = useState<OrderDetail | null>(null)

  const orders = useInfiniteQuery({
    queryKey: ['orders', 'list', status ?? 'ALL'],
    queryFn: ({ pageParam }) => fetchOrders({ status, page: pageParam, size: PAGE_SIZE }),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.last ? undefined : last.number + 1),
    placeholderData: keepPreviousData,
  })

  const cancel = useMutation({
    mutationFn: (order: OrderDetail) => cancelOrder(order.id),
    onSuccess: () => toast('注文をキャンセルしました'),
    onError: (e) => toast(errorMessage(e, 'キャンセルできませんでした'), { tone: 'error' }),
    onSettled: () => {
      setCanceling(null)
      // 상태가 바뀌었을 수 있으니 목록·기록·재고를 다시 불러온다
      void queryClient.invalidateQueries({ queryKey: ['orders'] })
      void queryClient.invalidateQueries({ queryKey: ['order'] })
      void queryClient.invalidateQueries({ queryKey: ['rescue'] })
      void queryClient.invalidateQueries({ queryKey: ['products'] })
      void queryClient.invalidateQueries({ queryKey: ['product'] })
    },
  })

  const selectTab = (value: OrderStatus | undefined) => {
    const next = new URLSearchParams(params)
    if (value) next.set('status', value)
    else next.delete('status')
    setParams(next, { replace: true })
  }

  const list = orders.data?.pages.flatMap((p) => p.content) ?? []
  const switching = orders.isPlaceholderData

  return (
    <div className="md:grid md:grid-cols-[184px_1fr] md:gap-6 lg:grid-cols-[220px_1fr] lg:gap-10">
      <MyPageSidebar />

      <div>
        <div className="mb-4 flex items-center gap-2">
          <Link to="/mypage" aria-label="マイページへ戻る" className="-ml-2 p-2 md:hidden">
            <ChevronLeft className="size-5" />
          </Link>
          <h1 className="text-lg font-extrabold md:text-2xl">注文履歴</h1>
        </div>

        <div
          role="tablist"
          aria-label="注文の状態"
          className="-mx-4 mb-4 flex [scrollbar-width:none] gap-2 overflow-x-auto px-4 md:mx-0 md:flex-wrap md:px-0"
        >
          {ORDER_TABS.map((tab) => {
            const selected = tab.value === status
            return (
              <button
                key={tab.label}
                type="button"
                role="tab"
                aria-selected={selected}
                onClick={() => selectTab(tab.value)}
                className={`h-9 shrink-0 rounded-full px-4 text-xs font-bold ${
                  selected ? 'bg-brown text-white' : 'border border-line bg-white hover:bg-beige'
                }`}
              >
                {tab.label}
              </button>
            )
          })}
        </div>

        {orders.isPending ? (
          <div className="space-y-3">
            {[0, 1, 2].map((i) => (
              <div key={i} className="h-32 animate-pulse rounded-3xl bg-beige" />
            ))}
          </div>
        ) : orders.isError ? (
          <div className="py-16 text-center text-sm">
            <p>注文履歴を読み込めませんでした。</p>
            <button type="button" onClick={() => orders.refetch()} className="mt-3 font-bold text-leaf-dark underline">
              再読み込み
            </button>
          </div>
        ) : list.length === 0 ? (
          <div className="flex flex-col items-center gap-3 py-16 text-center">
            <VegeIcon kind="potato" size={72} />
            <p className="font-bold">
              {status ? `「${ORDER_STATUS_LABEL[status]}」の注文はありません` : 'まだ注文がありません'}
            </p>
            <Link to="/products" className="text-sm font-bold text-leaf-dark underline">
              野菜を探す
            </Link>
          </div>
        ) : (
          <div className={`space-y-3 transition-opacity ${switching ? 'opacity-50' : ''}`}>
            {list.map((order) => (
              <OrderCard key={order.id} order={order}>
                {order.status === 'ORDERED' && (
                  <Button variant="outline" className="w-full" onClick={() => setCanceling(order)}>
                    注文をキャンセル
                  </Button>
                )}
                {order.status === 'DELIVERED' && <ReviewActions order={order} />}
              </OrderCard>
            ))}
            {orders.hasNextPage && (
              <Button
                variant="outline"
                className="w-full"
                onClick={() => orders.fetchNextPage()}
                disabled={orders.isFetchingNextPage}
              >
                {orders.isFetchingNextPage ? '読み込み中…' : 'もっと見る'}
              </Button>
            )}
          </div>
        )}
      </div>

      {canceling && (
        <ConfirmDialog
          title="注文をキャンセルしますか？"
          message={`${canceling.orderNumber}（${orderTitle(canceling)}）をキャンセルします。キャンセルした注文は元に戻せません。`}
          confirmLabel="キャンセルする"
          cancelLabel="やめる"
          busy={cancel.isPending}
          onConfirm={() => cancel.mutate(canceling)}
          onCancel={() => setCanceling(null)}
        />
      )}
    </div>
  )
}
