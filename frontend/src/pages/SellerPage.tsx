import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft, Plus } from 'lucide-react'
import { Link } from 'react-router'
import { errorMessage } from '@/api/client'
import {
  fetchSellerOrders,
  fetchSellerProducts,
  fetchSellerSummary,
  setProductStatus,
  updateSellerOrderStatus,
} from '@/api/seller'
import type { ProductStatus, SellerOrder, SellerProduct } from '@/api/types'
import { OrderStatusBadge } from '@/components/mypage/OrderCard'
import { Price } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { yen } from '@/lib/cart'
import { toJstDate } from '@/lib/date'
import { formatWeight, VEGE_BG, vegeKindOf } from '@/lib/labels'
import { formatZipcode } from '@/lib/validation'
import { toast } from '@/stores/toast'

/** 새 주문은 판매자가 바로 알아야 해서 열 때 · 창으로 돌아올 때 · 1분마다 다시 부른다 */
const LIVE = { staleTime: 0, refetchOnWindowFocus: true, refetchInterval: 60_000 } as const

const shortDate = (iso: string) => {
  const [, m, d] = toJstDate(iso).split('-')
  return `${Number(m)}/${Number(d)}`
}

function Thumb({ url, categoryName, size = 'md' }: { url: string | null; categoryName: string; size?: 'sm' | 'md' }) {
  const kind = vegeKindOf(categoryName)
  const box = size === 'sm' ? 'size-9 rounded-lg' : 'size-12 rounded-xl'
  return (
    <span className={`grid shrink-0 place-items-center overflow-hidden ${box} ${VEGE_BG[kind]}`}>
      {url ? (
        <img src={url} alt="" className="size-full object-cover" />
      ) : (
        <VegeIcon kind={kind} size={size === 'sm' ? 22 : 30} />
      )}
    </span>
  )
}

/* ---------- 위쪽 숫자 ---------- */

function Summary() {
  const summary = useQuery({ queryKey: ['seller', 'summary'], queryFn: fetchSellerSummary, ...LIVE })
  const cells = [
    { label: '出品中', value: summary.data?.onSaleCount },
    { label: '新しい注文', value: summary.data?.newOrderCount },
    { label: '今月の売上', value: summary.data && yen(summary.data.monthSales) },
  ]
  return (
    <dl className="grid grid-cols-3 gap-2 md:gap-3">
      {cells.map(({ label, value }) => (
        <div key={label} className="rounded-2xl bg-beige p-3 md:p-4">
          <dt className="text-[11px] text-ink-soft md:text-xs">{label}</dt>
          <dd className="mt-1 font-round text-lg font-extrabold md:text-2xl">
            {summary.isPending ? (
              <span className="inline-block h-6 w-10 animate-pulse rounded bg-line" />
            ) : (
              (value ?? '-')
            )}
          </dd>
        </div>
      ))}
    </dl>
  )
}

/* ---------- 届いた注文 ---------- */

/** 분석서: ORDERED → SHIPPING → DELIVERED */
const NEXT_ACTION = {
  ORDERED: { status: 'SHIPPING', label: '発送済みにする', done: '発送済みにしました' },
  SHIPPING: { status: 'DELIVERED', label: '取引完了にする', done: '取引完了にしました' },
} as const

function OrderAction({ order, busy, onAdvance }: { order: SellerOrder; busy: boolean; onAdvance: () => void }) {
  const action = order.status === 'ORDERED' || order.status === 'SHIPPING' ? NEXT_ACTION[order.status] : null
  if (!action) return null
  return (
    <button
      type="button"
      onClick={onAdvance}
      disabled={busy}
      className="inline-flex h-9 w-full items-center justify-center rounded-full bg-brown px-4 text-xs font-bold whitespace-nowrap text-white hover:bg-brown-dark disabled:opacity-50 lg:w-auto"
    >
      {busy ? '更新中…' : action.label}
    </button>
  )
}

const itemLine = (i: SellerOrder['items'][number]) => `${i.name} ${formatWeight(i.weightGram)} × ${i.quantity}`
const receiverLine = (o: SellerOrder) =>
  `${o.receiverName}・〒${formatZipcode(o.zipcode)} ${o.address} ${o.addressDetail}・${o.receiverPhone}`

function ReceivedOrders() {
  const queryClient = useQueryClient()
  const orders = useQuery({
    queryKey: ['seller', 'orders', 'active'],
    queryFn: () => fetchSellerOrders(['ORDERED', 'SHIPPING']),
    ...LIVE,
  })

  const advance = useMutation({
    mutationFn: (order: SellerOrder) => {
      const action = NEXT_ACTION[order.status as keyof typeof NEXT_ACTION]
      return updateSellerOrderStatus(order.id, action.status).then(() => action.done)
    },
    onSuccess: (message) => toast(message),
    onError: (e) => toast(errorMessage(e, '状態を変更できませんでした'), { tone: 'error' }),
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: ['seller'] })
      void queryClient.invalidateQueries({ queryKey: ['orders'] })
      void queryClient.invalidateQueries({ queryKey: ['order'] })
    },
  })
  const busyId = advance.isPending ? advance.variables?.id : undefined

  return (
    <section>
      <h2 className="mb-3 font-extrabold">届いた注文</h2>
      {orders.isPending ? (
        <div className="h-32 animate-pulse rounded-3xl bg-beige" />
      ) : !orders.data?.length ? (
        <p className="rounded-3xl bg-beige p-6 text-center text-sm text-ink-soft">対応が必要な注文はありません。</p>
      ) : (
        <>
          {/* 모바일: 카드 */}
          <ul className="grid gap-3 md:grid-cols-2 lg:hidden">
            {orders.data.map((o) => (
              <li key={o.id} className="flex flex-col rounded-3xl border border-line bg-white p-4">
                <div className="flex items-center justify-between text-xs text-ink-soft">
                  <span>
                    {shortDate(o.orderedAt)}・{o.buyerName}
                  </span>
                  <OrderStatusBadge status={o.status} />
                </div>
                <ul className="mt-2 space-y-0.5 text-sm font-bold">
                  {o.items.map((i) => (
                    <li key={i.id}>{itemLine(i)}</li>
                  ))}
                </ul>
                <p className="mt-1 text-[11px] text-ink-soft">お届け先：{receiverLine(o)}</p>
                <div className="mt-auto pt-3">
                  <OrderAction order={o} busy={busyId === o.id} onAdvance={() => advance.mutate(o)} />
                </div>
              </li>
            ))}
          </ul>

          {/* PC: 표 */}
          <div className="hidden overflow-hidden rounded-2xl border border-line bg-white lg:block">
            <table className="w-full text-left text-sm">
              <thead className="bg-beige/70 text-xs text-ink-soft">
                <tr>
                  <th className="px-4 py-3 font-bold">注文日</th>
                  <th className="px-4 py-3 font-bold">商品</th>
                  <th className="px-4 py-3 font-bold">購入者</th>
                  <th className="px-4 py-3 font-bold">状態</th>
                  <th className="px-4 py-3 text-right font-bold">対応</th>
                </tr>
              </thead>
              <tbody>
                {orders.data.map((o) => (
                  <tr key={o.id} className="border-t border-line align-top">
                    <td className="px-4 py-3 text-xs">
                      {shortDate(o.orderedAt)}
                      <span className="block text-[10px] whitespace-nowrap text-ink-soft">{o.orderNumber}</span>
                    </td>
                    <td className="px-4 py-3">
                      <ul className="space-y-1.5">
                        {o.items.map((i) => (
                          <li key={i.id} className="flex items-center gap-2 text-xs">
                            <Thumb url={i.thumbnailUrl} categoryName={i.categoryName} size="sm" />
                            {itemLine(i)}
                          </li>
                        ))}
                      </ul>
                      <p className="mt-1.5 text-[11px] text-ink-soft">お届け先：{receiverLine(o)}</p>
                    </td>
                    <td className="px-4 py-3 text-xs whitespace-nowrap">{o.buyerName}</td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <OrderStatusBadge status={o.status} />
                    </td>
                    <td className="px-4 py-3 text-right">
                      <OrderAction order={o} busy={busyId === o.id} onAdvance={() => advance.mutate(o)} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  )
}

/* ---------- 出品した商品 ---------- */

const PRODUCT_STATUS: Record<ProductStatus, { label: string; className: string }> = {
  ON_SALE: { label: '出品中', className: 'border border-line bg-beige' },
  SOLD_OUT: { label: '売り切れ', className: 'border border-line bg-white text-ink-soft' },
  STOPPED: { label: '出品停止中', className: 'bg-line/70 text-ink-soft' },
}

function ProductStatusBadge({ status }: { status: ProductStatus }) {
  const { label, className } = PRODUCT_STATUS[status]
  return (
    <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold whitespace-nowrap ${className}`}>{label}</span>
  )
}

function ProductActions({ product, busy, onToggle }: { product: SellerProduct; busy: boolean; onToggle: () => void }) {
  const stopped = product.status === 'STOPPED'
  return (
    <div className="flex shrink-0 items-center gap-1.5">
      <Link
        to={`/seller/products/${product.id}/edit`}
        className="inline-flex h-8 items-center rounded-full px-3 text-xs font-bold whitespace-nowrap text-leaf-dark hover:bg-leaf lg:border lg:border-line lg:bg-white lg:text-ink"
      >
        編集
      </Link>
      <button
        type="button"
        onClick={onToggle}
        disabled={busy}
        className="inline-flex h-8 items-center rounded-full px-3 text-xs whitespace-nowrap text-ink-soft hover:bg-beige disabled:opacity-50 lg:border lg:border-line lg:bg-white lg:font-bold lg:text-ink"
      >
        {busy ? '…' : stopped ? '出品を再開' : '出品停止'}
      </button>
    </div>
  )
}

function MyProducts() {
  const queryClient = useQueryClient()
  const products = useQuery({ queryKey: ['seller', 'products'], queryFn: fetchSellerProducts })

  const toggle = useMutation({
    mutationFn: (p: SellerProduct) => setProductStatus(p.id, p.status === 'STOPPED' ? 'ON_SALE' : 'STOPPED'),
    onSuccess: (_, p) =>
      toast(p.status === 'STOPPED' ? `「${p.name}」の出品を再開しました` : `「${p.name}」の出品を停止しました`),
    onError: (e) => toast(errorMessage(e, '変更できませんでした'), { tone: 'error' }),
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: ['seller'] })
      void queryClient.invalidateQueries({ queryKey: ['products'] })
      void queryClient.invalidateQueries({ queryKey: ['product'] })
    },
  })
  const busyId = toggle.isPending ? toggle.variables?.id : undefined

  return (
    <section>
      <h2 className="mb-3 font-extrabold">出品した商品</h2>
      {products.isPending ? (
        <div className="h-40 animate-pulse rounded-3xl bg-beige" />
      ) : !products.data?.length ? (
        <div className="flex flex-col items-center gap-3 rounded-3xl bg-beige py-10 text-center">
          <VegeIcon kind="carrot" size={56} />
          <p className="text-sm font-bold">まだ出品した商品がありません</p>
          <Link to="/seller/products/new" className="text-sm font-bold text-leaf-dark underline">
            最初の野菜を出品する
          </Link>
        </div>
      ) : (
        <>
          {/* 모바일: 목록 */}
          <ul className="lg:hidden">
            {products.data.map((p) => (
              <li
                key={p.id}
                className={`flex items-center gap-3 border-b border-line py-3 ${p.status === 'STOPPED' ? 'opacity-60' : ''}`}
              >
                <Thumb url={p.thumbnailUrl} categoryName={p.categoryName} />
                <div className="min-w-0 flex-1">
                  <Link to={`/products/${p.id}`} className="block truncate text-sm font-bold hover:underline">
                    {p.name} <span className="font-normal">{formatWeight(p.weightGram)}</span>
                  </Link>
                  <div className="mt-1 flex flex-wrap items-center gap-1.5">
                    <ProductStatusBadge status={p.status} />
                    <span className="text-xs">{yen(p.price)}</span>
                    {p.originalPrice !== null && (
                      <span className="rounded-md bg-sale px-1.5 text-[10px] font-bold text-white">
                        -{Math.round((1 - p.price / p.originalPrice) * 100)}%
                      </span>
                    )}
                    <span className="text-[11px] text-ink-soft">在庫 {p.stock}</span>
                  </div>
                </div>
                <ProductActions product={p} busy={busyId === p.id} onToggle={() => toggle.mutate(p)} />
              </li>
            ))}
          </ul>

          {/* PC: 표 */}
          <div className="hidden overflow-hidden rounded-2xl border border-line bg-white lg:block">
            <table className="w-full text-left text-sm">
              <thead className="bg-beige/70 text-xs text-ink-soft">
                <tr>
                  <th className="px-4 py-3 font-bold">商品</th>
                  <th className="px-4 py-3 font-bold">価格</th>
                  <th className="px-4 py-3 font-bold">在庫</th>
                  <th className="px-4 py-3 font-bold">状態</th>
                  <th className="px-4 py-3 text-right font-bold">管理</th>
                </tr>
              </thead>
              <tbody>
                {products.data.map((p) => (
                  <tr key={p.id} className={`border-t border-line ${p.status === 'STOPPED' ? 'text-ink-soft' : ''}`}>
                    <td className="px-4 py-2.5">
                      <Link to={`/products/${p.id}`} className="flex items-center gap-3 text-xs hover:underline">
                        <Thumb url={p.thumbnailUrl} categoryName={p.categoryName} size="sm" />
                        {p.name} {formatWeight(p.weightGram)}
                      </Link>
                    </td>
                    <td className="px-4 py-2.5">
                      <Price price={p.price} original={p.originalPrice ?? undefined} />
                    </td>
                    <td className="px-4 py-2.5 text-xs">{p.stock}</td>
                    <td className="px-4 py-2.5">
                      <ProductStatusBadge status={p.status} />
                    </td>
                    <td className="px-4 py-2.5">
                      <div className="flex justify-end">
                        <ProductActions product={p} busy={busyId === p.id} onToggle={() => toggle.mutate(p)} />
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  )
}

/** 画面 13 出品者メニュー */
export function SellerPage() {
  return (
    <div className="space-y-7">
      <div className="flex items-center gap-2">
        <Link to="/mypage" aria-label="マイページへ戻る" className="-ml-2 p-2 md:hidden">
          <ChevronLeft className="size-5" />
        </Link>
        <h1 className="flex-1 text-lg font-extrabold md:text-2xl">出品者メニュー</h1>
        <Link
          to="/seller/products/new"
          className="inline-flex h-9 items-center gap-1 rounded-full bg-brown px-4 text-xs font-bold text-white hover:bg-brown-dark"
        >
          <Plus className="size-3.5" />
          出品する
        </Link>
      </div>
      <Summary />
      <ReceivedOrders />
      <MyProducts />
    </div>
  )
}
