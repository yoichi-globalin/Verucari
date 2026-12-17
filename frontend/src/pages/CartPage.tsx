import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { cartKey, removeCartItem, updateCartItem, useCart } from '@/api/cart'
import { errorMessage } from '@/api/client'
import type { CartItem, CheckoutState } from '@/api/types'
import { Button, Price, QuantityStepper, Tag } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { summarize, yen } from '@/lib/cart'
import { formatWeight, harvestLabel, REASON_LABEL, VEGE_BG, vegeKindOf } from '@/lib/labels'
import { useAuth } from '@/stores/auth'
import { toast } from '@/stores/toast'

/** 수량 변경·삭제를 먼저 화면에 반영하고, 실패하면 되돌린다 */
function useCartMutations() {
  const queryClient = useQueryClient()
  const key = cartKey(useAuth((s) => s.user?.id))

  const optimistic = <T,>(apply: (items: CartItem[], vars: T) => CartItem[]) => ({
    mutationKey: ['cart-edit'],
    onMutate: async (vars: T) => {
      await queryClient.cancelQueries({ queryKey: key })
      const previous = queryClient.getQueryData<CartItem[]>(key)
      if (previous) queryClient.setQueryData(key, apply(previous, vars))
      return { previous }
    },
    onError: (e: unknown, _vars: T, context?: { previous?: CartItem[] }) => {
      if (context?.previous) queryClient.setQueryData(key, context.previous)
      toast(errorMessage(e), { tone: 'error' })
    },
    onSettled: () => {
      // 연달아 누른 경우 마지막 요청이 끝났을 때만 다시 불러온다
      if (queryClient.isMutating({ mutationKey: ['cart-edit'] }) === 1) {
        void queryClient.invalidateQueries({ queryKey: key })
      }
    },
  })

  const changeQuantity = useMutation({
    mutationFn: ({ id, quantity }: { id: number; quantity: number }) => updateCartItem(id, quantity),
    ...optimistic<{ id: number; quantity: number }>((items, { id, quantity }) =>
      items.map((i) => (i.id === id ? { ...i, quantity } : i)),
    ),
  })

  const remove = useMutation({
    mutationFn: (id: number) => removeCartItem(id),
    ...optimistic<number>((items, id) => items.filter((i) => i.id !== id)),
  })

  return { changeQuantity, remove }
}

function CartRow({
  item,
  checked,
  onCheck,
  onQuantity,
  onRemove,
}: {
  item: CartItem
  checked: boolean
  onCheck: () => void
  onQuantity: (n: number) => void
  onRemove: () => void
}) {
  const kind = vegeKindOf(item.categoryName)
  const soldOut = item.stock <= 0
  const overStock = !soldOut && item.quantity > item.stock

  return (
    <li className="flex gap-3 border-b border-line py-4">
      <input
        type="checkbox"
        aria-label={`${item.name}を選択`}
        className="mt-1 size-5 shrink-0 accent-brown"
        checked={checked}
        disabled={soldOut}
        onChange={onCheck}
      />
      <Link
        to={`/products/${item.productId}`}
        className={`grid size-16 shrink-0 place-items-center overflow-hidden rounded-xl md:size-20 ${VEGE_BG[kind]}`}
      >
        {item.thumbnailUrl ? (
          <img src={item.thumbnailUrl} alt="" className="size-full object-cover" />
        ) : (
          <VegeIcon kind={kind} size={40} />
        )}
      </Link>
      <div className="min-w-0 flex-1">
        <div className="flex items-start gap-2">
          <Link to={`/products/${item.productId}`} className="flex-1 text-sm font-bold">
            {item.name} <span className="text-xs font-normal text-ink-soft">{formatWeight(item.weightGram)}</span>
          </Link>
          <button
            type="button"
            aria-label={`${item.name}を削除`}
            onClick={onRemove}
            className="-m-1 p-1 text-ink-soft hover:text-sale"
          >
            <Trash2 className="size-4" />
          </button>
        </div>
        <div className="mt-1.5 flex flex-wrap gap-1">
          <Tag tone="harvest">{harvestLabel(item)}</Tag>
          {item.reasons.map((r) => (
            <Tag key={r}>{REASON_LABEL[r]}</Tag>
          ))}
        </div>
        <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
          <QuantityStepper
            value={item.quantity}
            max={Math.max(1, item.stock)}
            onChange={onQuantity}
            disabled={soldOut}
          />
          <Price
            price={item.price * item.quantity}
            original={item.originalPrice ? item.originalPrice * item.quantity : undefined}
          />
        </div>
        {soldOut && <p className="mt-2 text-xs font-bold text-sale">売り切れのため注文できません</p>}
        {overStock && (
          <p className="mt-2 text-xs font-bold text-sale">在庫が残り{item.stock}点です。数量を減らしてください</p>
        )}
      </div>
    </li>
  )
}

/** 画面 06 カート */
export function CartPage() {
  const navigate = useNavigate()
  const cart = useCart()
  const { changeQuantity, remove } = useCartMutations()
  const items = cart.data ?? []

  /** 해제한 항목만 기억한다 → 새로 담은 상품은 기본으로 선택된다 */
  const [unchecked, setUnchecked] = useState<Set<number>>(new Set())
  const selectable = items.filter((i) => i.stock > 0)
  const selected = selectable.filter((i) => !unchecked.has(i.id))
  const allChecked = selectable.length > 0 && selected.length === selectable.length

  const toggle = (id: number) =>
    setUnchecked((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  const toggleAll = () => setUnchecked(allChecked ? new Set(selectable.map((i) => i.id)) : new Set())

  const { subtotal, discount, shipping, total } = summarize(selected)
  const blocked = selected.some((i) => i.quantity > i.stock)

  const goCheckout = () => {
    const state: CheckoutState = { cartItemIds: selected.map((i) => i.id) }
    navigate('/checkout', { state })
  }

  if (cart.isPending) {
    return (
      <div className="animate-pulse space-y-4">
        <div className="h-7 w-24 rounded bg-beige" />
        {Array.from({ length: 3 }, (_, i) => (
          <div key={i} className="h-24 rounded-2xl bg-beige" />
        ))}
      </div>
    )
  }

  if (cart.isError) {
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center text-sm text-ink-soft">
        <p>カートを読み込めませんでした。</p>
        <Button variant="outline" onClick={() => cart.refetch()}>
          もう一度読み込む
        </Button>
      </div>
    )
  }

  if (items.length === 0) {
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center">
        <VegeIcon kind="potato" size={80} />
        <h1 className="text-lg font-extrabold">カートは空です</h1>
        <p className="text-xs text-ink-soft">規格外の野菜を救いに行きましょう。</p>
        <Link
          to="/products"
          className="mt-2 inline-flex h-12 items-center rounded-full bg-brown px-8 text-sm font-bold text-white"
        >
          商品を探す
        </Link>
      </div>
    )
  }

  return (
    <div>
      <h1 className="text-lg font-extrabold md:text-2xl">カート</h1>

      <div className="mt-4 grid gap-6 md:mt-6 md:grid-cols-[1fr_272px] md:items-start md:gap-6 lg:grid-cols-[1fr_320px] lg:gap-10">
        <section>
          <label className="flex items-center gap-3 border-b border-line pb-3 text-sm">
            <input
              type="checkbox"
              className="size-5 accent-brown"
              checked={allChecked}
              onChange={toggleAll}
              disabled={selectable.length === 0}
            />
            すべて選択（{selected.length}/{items.length}）
          </label>
          <ul>
            {items.map((item) => (
              <CartRow
                key={item.id}
                item={item}
                checked={item.stock > 0 && !unchecked.has(item.id)}
                onCheck={() => toggle(item.id)}
                onQuantity={(quantity) => changeQuantity.mutate({ id: item.id, quantity })}
                onRemove={() => remove.mutate(item.id)}
              />
            ))}
          </ul>
        </section>

        <aside className="space-y-3 md:sticky md:top-24">
          <dl className="space-y-2 rounded-3xl bg-beige p-5 text-sm">
            <div className="flex justify-between">
              <dt>商品合計</dt>
              <dd>{yen(subtotal)}</dd>
            </div>
            <div className="flex justify-between text-sale">
              <dt>割引</dt>
              <dd>-{yen(discount)}</dd>
            </div>
            <div className="flex justify-between">
              <dt>送料</dt>
              <dd>{yen(shipping)}</dd>
            </div>
            <div className="flex justify-between border-t border-line pt-3 font-bold">
              <dt>お支払い予定金額</dt>
              <dd className="text-lg">{yen(total)}</dd>
            </div>
          </dl>
          <div className="sticky bottom-[calc(4.75rem+env(safe-area-inset-bottom))] md:static">
            <Button
              className="w-full shadow-lg md:shadow-none"
              disabled={selected.length === 0 || blocked}
              onClick={goCheckout}
            >
              {selected.length === 0 ? '商品を選択してください' : `注文手続きへ（${yen(total)}）`}
            </Button>
          </div>
          <p className="text-center text-[11px] text-ink-soft">送料・最終金額はご注文手続きで確定します。</p>
        </aside>
      </div>
    </div>
  )
}
