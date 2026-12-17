import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import axios from 'axios'
import { Clock, Leaf, ShieldAlert, Trash2 } from 'lucide-react'
import { useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { addCartItem } from '@/api/cart'
import { errorMessage } from '@/api/client'
import { deleteReview, fetchProduct, fetchSellerReviews, hideProduct, hideReview } from '@/api/products'
import type { CheckoutState, ProductDetail, Review } from '@/api/types'
import { Button, ConfirmDialog, Price, QuantityStepper, Stars, Tag } from '@/components/ui'
import { VegeIcon, type VegeKind } from '@/components/VegeIcon'
import { formatWeight, harvestLabel, REASON_LABEL, VEGE_BG, vegeKindOf } from '@/lib/labels'
import { useAuth } from '@/stores/auth'
import { toast } from '@/stores/toast'

const reviewDate = new Intl.DateTimeFormat('ja-JP', { timeZone: 'Asia/Tokyo', month: 'numeric', day: 'numeric' })

/* ---------- 사진 ---------- */

/** 모바일은 옆으로 넘기고(scroll-snap), PC는 아래 썸네일을 누른다 */
function Gallery({ images, kind, alt }: { images: string[]; kind: VegeKind; alt: string }) {
  const [index, setIndex] = useState(0)
  const scroller = useRef<HTMLDivElement>(null)

  const go = (i: number) => {
    const el = scroller.current
    if (el) el.scrollTo({ left: i * el.clientWidth, behavior: 'smooth' })
    setIndex(i)
  }

  return (
    <div>
      <div className={`relative -mx-4 overflow-hidden md:mx-0 md:rounded-3xl ${VEGE_BG[kind]}`}>
        {images.length === 0 ? (
          <div className="grid aspect-square place-items-center">
            <VegeIcon kind={kind} size={64} className="h-auto w-2/5" />
          </div>
        ) : (
          <div
            ref={scroller}
            onScroll={(e) => setIndex(Math.round(e.currentTarget.scrollLeft / e.currentTarget.clientWidth))}
            className="flex aspect-square snap-x snap-mandatory [scrollbar-width:none] overflow-x-auto"
          >
            {images.map((src, i) => (
              <img
                key={src}
                src={src}
                alt={`${alt}（${i + 1}枚目）`}
                className="size-full shrink-0 snap-center object-cover"
              />
            ))}
          </div>
        )}
        {images.length > 1 && (
          <span className="absolute right-3 bottom-3 rounded-full bg-ink/55 px-2.5 py-0.5 text-[11px] text-white">
            {index + 1} / {images.length}
          </span>
        )}
      </div>
      {images.length > 1 && (
        <div className="mt-3 hidden gap-2 md:flex">
          {images.map((src, i) => (
            <button
              key={src}
              type="button"
              aria-label={`${i + 1}枚目を表示`}
              aria-current={i === index}
              onClick={() => go(i)}
              className={`size-16 overflow-hidden rounded-xl border-2 ${i === index ? 'border-brown' : 'border-transparent'}`}
            >
              <img src={src} alt="" className="size-full object-cover" />
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

/* ---------- 수량 · カート · 購入する ---------- */

function PurchaseControls({
  product,
  quantity,
  setQuantity,
  className,
}: {
  product: ProductDetail
  quantity: number
  setQuantity: (n: number) => void
  className?: string
}) {
  const user = useAuth((s) => s.user)
  const navigate = useNavigate()
  const location = useLocation()
  const queryClient = useQueryClient()

  const soldOut = product.stock <= 0
  const ownProduct = user?.id === product.sellerId

  /** 비로그인 → 로그인 후 이 화면으로 돌아온다. 관리자는 장바구니·주문 불가 (권한표) */
  const canBuy = () => {
    if (!user) {
      navigate(`/login?redirect=${encodeURIComponent(location.pathname)}`)
      return false
    }
    if (user.role === 'ADMIN') {
      toast('管理者アカウントでは購入できません', { tone: 'error' })
      return false
    }
    return true
  }

  const addToCart = useMutation({
    mutationFn: () => addCartItem(product.id, quantity),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['cart'] })
      toast('カートに追加しました', { link: { to: '/cart', label: 'カートを見る' } })
    },
    onError: (e) => toast(errorMessage(e), { tone: 'error' }),
  })

  const buyNow = () => {
    if (!canBuy()) return
    const state: CheckoutState = { direct: { productId: product.id, quantity } }
    navigate('/checkout', { state })
  }

  const disabled = soldOut || ownProduct
  return (
    <div className={className}>
      <QuantityStepper value={quantity} max={Math.max(1, product.stock)} onChange={setQuantity} disabled={disabled} />
      <Button
        variant="outline"
        className="flex-1"
        disabled={disabled || addToCart.isPending}
        onClick={() => canBuy() && addToCart.mutate()}
      >
        {addToCart.isPending ? '追加中…' : 'カート'}
      </Button>
      <Button className="flex-1" disabled={disabled} onClick={buyNow}>
        {soldOut ? '売り切れ' : ownProduct ? '自分の商品です' : '購入する'}
      </Button>
    </div>
  )
}

/* ---------- 리뷰 ---------- */

function ReviewItem({ review, canDelete, onDelete }: { review: Review; canDelete: boolean; onDelete: () => void }) {
  return (
    <li className="border-b border-line py-4">
      <div className="flex items-center gap-2 text-xs text-ink-soft">
        <Stars value={review.rating} className="text-sm" />
        <span>
          {review.memberName}・{reviewDate.format(new Date(review.createdAt))}
        </span>
        {canDelete && (
          <button
            type="button"
            onClick={onDelete}
            className="ml-auto inline-flex items-center gap-1 rounded-lg border border-sale/60 px-2 py-1 text-[11px] font-bold text-sale hover:bg-sale-soft"
          >
            <Trash2 className="size-3" />
            削除
          </button>
        )}
      </div>
      <p className="mt-2 text-sm leading-relaxed">{review.content}</p>
      {review.imageUrls.length > 0 && (
        <ul className="mt-2 flex gap-2">
          {review.imageUrls.map((url, i) => (
            <li key={url}>
              <a href={url} target="_blank" rel="noreferrer">
                <img src={url} alt={`レビュー写真 ${i + 1}枚目`} className="size-16 rounded-xl object-cover" />
              </a>
            </li>
          ))}
        </ul>
      )}
    </li>
  )
}

/* ---------- 画面 05 商品詳細 / 05-A 管理者表示 ---------- */

type DeleteTarget = { kind: 'product' } | { kind: 'review'; id: number }

export function ProductDetailPage() {
  const productId = Number(useParams().productId)
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const user = useAuth((s) => s.user)
  const isAdmin = user?.role === 'ADMIN'

  const [quantity, setQuantity] = useState(1)
  const [deleteTarget, setDeleteTarget] = useState<DeleteTarget | null>(null)

  const productQuery = useQuery({
    queryKey: ['product', productId],
    queryFn: () => fetchProduct(productId),
    enabled: Number.isInteger(productId),
    retry: (count, e) => !(axios.isAxiosError(e) && e.response?.status === 404) && count < 1,
  })
  const product = productQuery.data

  const reviewsQuery = useQuery({
    queryKey: ['sellerReviews', product?.sellerId],
    queryFn: () => fetchSellerReviews(product!.sellerId, 0, 5),
    enabled: !!product,
  })

  const remove = useMutation({
    mutationFn: async (target: DeleteTarget) => {
      if (target.kind === 'product') return hideProduct(productId)
      return isAdmin ? hideReview(target.id) : deleteReview(target.id)
    },
    onSuccess: (_, target) => {
      if (target.kind === 'product') {
        void queryClient.invalidateQueries({ queryKey: ['products'] })
        toast('商品を削除しました')
        navigate('/products', { replace: true })
      } else {
        void queryClient.invalidateQueries({ queryKey: ['sellerReviews', product?.sellerId] })
        void queryClient.invalidateQueries({ queryKey: ['product', productId] })
        toast('レビューを削除しました')
      }
    },
    onError: (e) => toast(errorMessage(e), { tone: 'error' }),
    onSettled: () => setDeleteTarget(null),
  })

  if (productQuery.isPending && Number.isInteger(productId)) {
    return (
      <div className="grid animate-pulse gap-8 md:grid-cols-2 md:gap-10">
        <div className="-mx-4 aspect-square bg-beige md:mx-0 md:rounded-3xl" />
        <div className="space-y-3">
          <div className="h-5 w-1/3 rounded bg-beige" />
          <div className="h-8 w-2/3 rounded bg-beige" />
          <div className="h-6 w-1/4 rounded bg-beige" />
          <div className="h-24 rounded-2xl bg-beige" />
        </div>
      </div>
    )
  }

  if (!product) {
    const notFound =
      !Number.isInteger(productId) ||
      (axios.isAxiosError(productQuery.error) && productQuery.error.response?.status === 404)
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center">
        <VegeIcon kind="onion" size={72} />
        <p className="font-bold">{notFound ? '商品が見つかりませんでした' : '商品を読み込めませんでした'}</p>
        <p className="text-xs text-ink-soft">
          {notFound ? '販売が終了したか、削除された可能性があります。' : '時間をおいてもう一度お試しください。'}
        </p>
        <Link to="/products" className="mt-2 text-sm font-bold text-leaf-dark underline">
          商品一覧へ
        </Link>
      </div>
    )
  }

  const kind = vegeKindOf(product.categoryName)
  const reviews = reviewsQuery.data?.content ?? []

  return (
    <div className="pb-24 md:pb-0">
      {isAdmin && (
        <p className="-mx-4 -mt-6 mb-6 flex items-center gap-2 bg-sale-soft px-4 py-2.5 text-xs font-bold text-sale md:mx-0 md:mt-0 md:rounded-2xl">
          <ShieldAlert className="size-4 shrink-0" />
          管理者として表示中・すべての商品とレビューに削除ボタンが表示されます
        </p>
      )}

      <div className="grid gap-6 md:grid-cols-2 md:gap-6 lg:gap-10">
        <Gallery images={product.imageUrls} kind={kind} alt={product.name} />

        <div className="space-y-4">
          <div className="flex flex-wrap gap-1">
            <Tag tone="harvest">{harvestLabel(product)}</Tag>
            {product.reasons.map((r) => (
              <Tag key={r}>{REASON_LABEL[r]}</Tag>
            ))}
          </div>
          <div>
            <h1 className="text-xl font-extrabold md:text-2xl">{product.name}</h1>
            <p className="mt-1 text-xs text-ink-soft">
              {formatWeight(product.weightGram)}・在庫 {product.stock}点・{product.sellerName}
            </p>
          </div>
          <Price price={product.price} original={product.originalPrice ?? undefined} size="lg" />

          {product.nextDiscountRate !== null && (
            <p className="flex gap-2 rounded-2xl bg-sale-soft px-4 py-3 text-xs leading-relaxed">
              <Clock className="mt-0.5 size-3.5 shrink-0 text-sale" />
              <span>
                収穫から日数がたつと自動で値下げされます。明日は
                <b className="text-sale">-{product.nextDiscountRate}%</b>
                になります。
              </span>
            </p>
          )}

          <section className="rounded-2xl bg-beige px-4 py-3">
            <h2 className="text-xs font-bold">規格外の理由</h2>
            <p className="mt-1 text-xs leading-relaxed">
              {product.reasons.map((r) => REASON_LABEL[r]).join('・')}：{product.reasonDescription}
            </p>
          </section>

          {isAdmin && (
            <Button variant="danger" className="h-9 px-4 text-xs" onClick={() => setDeleteTarget({ kind: 'product' })}>
              <Trash2 className="size-3.5" />
              商品を削除
            </Button>
          )}

          <div className="flex items-center gap-3 border-y border-line py-3">
            <span className="grid size-10 place-items-center rounded-full bg-leaf text-leaf-dark">
              <Leaf className="size-4" />
            </span>
            <div className="text-xs">
              <p className="text-sm font-bold">{product.sellerName}</p>
              <p className="text-ink-soft">
                {product.sellerArea}・★ {product.sellerRating ?? '—'}・レビュー {product.sellerReviewCount}件
              </p>
            </div>
          </div>

          <p className="text-sm leading-relaxed text-ink-soft">{product.description}</p>

          <PurchaseControls
            product={product}
            quantity={quantity}
            setQuantity={setQuantity}
            className="hidden items-center gap-2 md:flex"
          />
        </div>
      </div>

      <section className="mt-10 md:max-w-xl">
        <div className="flex items-center justify-between">
          <h2 className="font-extrabold">生産者へのレビュー</h2>
          <span className="text-xs text-ink-soft">
            ★ {product.sellerRating ?? '—'}・{product.sellerReviewCount}
          </span>
        </div>
        {reviewsQuery.isPending ? (
          <p className="py-6 text-xs text-ink-soft">読み込み中…</p>
        ) : reviews.length === 0 ? (
          <p className="py-6 text-xs text-ink-soft">まだレビューはありません。</p>
        ) : (
          <ul>
            {reviews.map((r) => (
              <ReviewItem
                key={r.id}
                review={r}
                canDelete={isAdmin || r.memberId === user?.id}
                onDelete={() => setDeleteTarget({ kind: 'review', id: r.id })}
              />
            ))}
          </ul>
        )}
        {!isAdmin && (
          <p className="mt-3 text-[11px] text-ink-soft">※ 削除ボタンは自分が書いたレビューにだけ表示されます。</p>
        )}
      </section>

      {/* 모바일 하단 고정 바 */}
      <PurchaseControls
        product={product}
        quantity={quantity}
        setQuantity={setQuantity}
        className="fixed inset-x-0 bottom-0 z-20 flex items-center gap-2 border-t border-line bg-cream px-4 pt-3 pb-[calc(0.75rem+env(safe-area-inset-bottom))] md:hidden"
      />

      {deleteTarget && (
        <ConfirmDialog
          title={deleteTarget.kind === 'product' ? '商品を削除しますか？' : 'レビューを削除しますか？'}
          message={
            deleteTarget.kind === 'product'
              ? 'この商品は一覧と検索に表示されなくなります。'
              : 'このレビューは表示されなくなります。'
          }
          confirmLabel="削除する"
          busy={remove.isPending}
          onConfirm={() => remove.mutate(deleteTarget)}
          onCancel={() => setDeleteTarget(null)}
        />
      )}
    </div>
  )
}
