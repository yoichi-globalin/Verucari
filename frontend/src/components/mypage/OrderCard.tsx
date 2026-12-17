import { ChevronDown, ChevronRight } from 'lucide-react'
import { useId, useState, type ReactNode } from 'react'
import { Link } from 'react-router'
import type { OrderDetail, OrderStatus } from '@/api/types'
import { VegeIcon } from '@/components/VegeIcon'
import { yen } from '@/lib/cart'
import { toJstDate } from '@/lib/date'
import { formatWeight, VEGE_BG, vegeKindOf } from '@/lib/labels'
import { ORDER_STATUS_LABEL, orderTitle } from '@/lib/orders'
import { formatZipcode } from '@/lib/validation'

const STATUS_STYLE: Record<OrderStatus, string> = {
  ORDERED: 'border border-line bg-beige text-ink',
  SHIPPING: 'border border-line bg-beige text-ink',
  DELIVERED: 'bg-brown text-white',
  CANCELED: 'bg-line/60 text-ink-soft',
}

export function OrderStatusBadge({ status }: { status: OrderStatus }) {
  return (
    <span
      className={`shrink-0 rounded-full px-2.5 py-0.5 text-[11px] font-bold whitespace-nowrap ${STATUS_STYLE[status]}`}
    >
      {ORDER_STATUS_LABEL[status]}
    </span>
  )
}

/** 12/10 (일본 시간) */
const shortDate = (iso: string) => {
  const [, m, d] = toJstDate(iso).split('-')
  return `${Number(m)}/${Number(d)}`
}

/**
 * 주문 한 건 카드 (화면 09 최근 주문 · 화면 10 주문 내역).
 * 「>」를 누르면 주문 상품·금액·배송지가 펼쳐진다 (주문 상세 화면은 설계에 없음).
 */
export function OrderCard({ order, children }: { order: OrderDetail; children?: ReactNode }) {
  const [open, setOpen] = useState(false)
  const detailId = useId()
  const first = order.items[0]
  const kind = vegeKindOf(first.categoryName)

  return (
    <article className="rounded-3xl border border-line bg-white p-4 md:p-5">
      <div className="flex items-center justify-between text-xs text-ink-soft">
        <span>
          {shortDate(order.orderedAt)}・{order.orderNumber}
        </span>
        <OrderStatusBadge status={order.status} />
      </div>

      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-expanded={open}
        aria-controls={detailId}
        className="mt-3 flex w-full items-center gap-3 text-left"
      >
        <span className={`grid size-12 shrink-0 place-items-center overflow-hidden rounded-xl ${VEGE_BG[kind]}`}>
          {first.thumbnailUrl ? (
            <img src={first.thumbnailUrl} alt="" className="size-full object-cover" />
          ) : (
            <VegeIcon kind={kind} size={32} />
          )}
        </span>
        <span className="flex-1">
          <span className="block text-sm font-bold">{orderTitle(order)}</span>
          <span className="block text-sm font-bold">{yen(order.totalPrice)}</span>
        </span>
        {open ? <ChevronDown className="size-4 text-ink-soft" /> : <ChevronRight className="size-4 text-ink-soft" />}
        <span className="sr-only">{open ? '詳細を閉じる' : '詳細を見る'}</span>
      </button>

      {open && (
        <div id={detailId} className="mt-4 space-y-3 border-t border-line pt-4 text-xs">
          <ul className="space-y-1.5">
            {order.items.map((item) => (
              <li key={item.id} className="flex justify-between gap-3">
                <Link to={`/products/${item.productId}`} className="hover:underline">
                  {item.name} {formatWeight(item.weightGram)} × {item.quantity}
                  <span className="ml-1 text-ink-soft">（{item.sellerName}）</span>
                </Link>
                <span>{yen(item.price * item.quantity)}</span>
              </li>
            ))}
          </ul>
          <dl className="space-y-1 rounded-2xl bg-beige/60 p-3">
            <div className="flex justify-between">
              <dt>商品合計</dt>
              <dd>{yen(order.itemsPrice)}</dd>
            </div>
            <div className="flex justify-between text-sale">
              <dt>割引</dt>
              <dd>-{yen(order.discountPrice)}</dd>
            </div>
            <div className="flex justify-between">
              <dt>送料</dt>
              <dd>{yen(order.shippingFee)}</dd>
            </div>
            <div className="flex justify-between font-bold">
              <dt>お支払い金額</dt>
              <dd>{yen(order.totalPrice)}</dd>
            </div>
          </dl>
          <p className="text-ink-soft">
            お届け先：{order.receiverName}・〒{formatZipcode(order.zipcode)} {order.address} {order.addressDetail}
          </p>
        </div>
      )}

      {children && <div className="mt-3 space-y-2">{children}</div>}
    </article>
  )
}
