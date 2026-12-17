import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { z } from 'zod'
import { useCart } from '@/api/cart'
import { errorMessage } from '@/api/client'
import { searchAddress } from '@/api/members'
import { createOrder } from '@/api/orders'
import { fetchProduct } from '@/api/products'
import type { CheckoutState, CreateOrderRequest, Me } from '@/api/types'
import { Button, Field, Input } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { summarize, yen } from '@/lib/cart'
import { formatWeight, VEGE_BG, vegeKindOf } from '@/lib/labels'
import {
  addressDetailField,
  addressField,
  digits,
  formatZipcode,
  nameField,
  phoneField,
  zipcodeField,
} from '@/lib/validation'
import { useAuth } from '@/stores/auth'

const schema = z.object({
  receiverName: nameField,
  receiverPhone: phoneField,
  zipcode: zipcodeField,
  address: addressField,
  addressDetail: addressDetailField,
})
type FormValues = z.infer<typeof schema>

const fromProfile = (me: Me | null): FormValues => ({
  receiverName: me?.name ?? '',
  receiverPhone: me?.phone ?? '',
  zipcode: me?.zipcode ? formatZipcode(me.zipcode) : '',
  address: me?.address ?? '',
  addressDetail: me?.addressDetail ?? '',
})

/** 주문서에 보여줄 한 줄 (장바구니 항목 또는 바로 구매 상품) */
interface Line {
  key: string
  name: string
  categoryName: string
  weightGram: number
  price: number
  originalPrice: number | null
  quantity: number
  thumbnailUrl: string | null
}

/** 장바구니(cartItemIds) 또는 바로 구매(direct)에서 주문할 상품을 모은다 */
function useCheckoutLines(state: CheckoutState) {
  const cart = useCart()
  const direct = 'direct' in state ? state.direct : null
  const product = useQuery({
    queryKey: ['product', direct?.productId],
    queryFn: () => fetchProduct(direct!.productId),
    enabled: !!direct,
  })

  if (direct) {
    const p = product.data
    const lines: Line[] = p ? [{ ...p, key: `p${p.id}`, quantity: direct.quantity }] : []
    return { lines, isPending: product.isPending, isError: product.isError }
  }
  const ids = 'cartItemIds' in state ? state.cartItemIds : []
  const lines: Line[] = (cart.data ?? []).filter((i) => ids.includes(i.id)).map((i) => ({ ...i, key: `c${i.id}` }))
  return { lines, isPending: cart.isPending, isError: cart.isError }
}

/** 画面 07 ご注文手続き */
export function CheckoutPage() {
  const state = useLocation().state as CheckoutState | null
  // 주소창에 직접 들어오면 넘겨받은 상품이 없다 → 장바구니로
  if (!state || !('cartItemIds' in state || 'direct' in state)) return <Navigate to="/cart" replace />
  return <CheckoutForm state={state} />
}

function CheckoutForm({ state }: { state: CheckoutState }) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const me = useAuth((s) => s.user)
  const { lines, isPending, isError } = useCheckoutLines(state)

  const hasProfileAddress = !!me?.address
  const [sameAsProfile, setSameAsProfile] = useState(hasProfileAddress)
  const [searching, setSearching] = useState(false)
  const [submitError, setSubmitError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    reset,
    setValue,
    setError,
    setFocus,
    trigger,
    getValues,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: hasProfileAddress ? fromProfile(me) : { ...fromProfile(null), receiverName: me?.name ?? '' },
  })

  const toggleSame = (checked: boolean) => {
    setSameAsProfile(checked)
    if (checked) reset(fromProfile(me))
    else setFocus('receiverName')
  }

  const runAddressSearch = async () => {
    if (!(await trigger('zipcode'))) return
    setSearching(true)
    try {
      const { prefecture, city, town } = await searchAddress(digits(getValues('zipcode')))
      setValue('address', `${prefecture}${city}${town}`, { shouldValidate: true })
      setFocus('addressDetail')
    } catch (e) {
      setError('zipcode', { message: errorMessage(e, '住所を検索できませんでした') })
    } finally {
      setSearching(false)
    }
  }

  const order = useMutation({
    mutationFn: (v: FormValues) => {
      const request: CreateOrderRequest = {
        ...('direct' in state ? { directItem: state.direct } : { cartItemIds: state.cartItemIds }),
        tradeType: 'DELIVERY',
        receiverName: v.receiverName,
        receiverPhone: v.receiverPhone,
        zipcode: digits(v.zipcode),
        address: v.address,
        addressDetail: v.addressDetail,
      }
      return createOrder(request)
    },
    onSuccess: ({ orderId }) => {
      // 주문된 항목은 장바구니에서 빠지고 재고가 줄었다
      void queryClient.invalidateQueries({ queryKey: ['cart'] })
      void queryClient.invalidateQueries({ queryKey: ['products'] })
      void queryClient.invalidateQueries({ queryKey: ['product'] })
      void queryClient.invalidateQueries({ queryKey: ['rescue'] })
      void queryClient.invalidateQueries({ queryKey: ['orders'] })
      // 뒤로 가기로 주문서에 돌아와 다시 주문하지 않도록 replace
      navigate(`/orders/${orderId}/complete`, { replace: true })
    },
    onError: (e) => {
      setSubmitError(errorMessage(e, '注文できませんでした。もう一度お試しください。'))
      // 재고·가격이 바뀌었을 수 있으니 다시 불러온다
      void queryClient.invalidateQueries({ queryKey: ['cart'] })
      void queryClient.invalidateQueries({ queryKey: ['product'] })
    },
  })

  if (isPending) {
    return (
      <div className="animate-pulse space-y-4">
        <div className="h-7 w-40 rounded bg-beige" />
        <div className="h-64 rounded-3xl bg-beige" />
      </div>
    )
  }

  if (isError || lines.length === 0) {
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center">
        <VegeIcon kind="onion" size={72} />
        <p className="font-bold">注文する商品がありません</p>
        <p className="text-xs text-ink-soft">カートの内容が変わった可能性があります。</p>
        <Link to="/cart" className="mt-2 text-sm font-bold text-leaf-dark underline">
          カートへ戻る
        </Link>
      </div>
    )
  }

  const { subtotal, discount, shipping, total } = summarize(lines)
  const readOnly = sameAsProfile
  const inputClass = readOnly ? 'bg-beige/60 text-ink-soft' : ''

  return (
    <div className="pb-24 md:pb-0">
      <div className="mb-5 flex items-center gap-2 md:mb-6">
        <button type="button" onClick={() => navigate(-1)} aria-label="戻る" className="-ml-2 p-2 md:hidden">
          <ChevronLeft className="size-5" />
        </button>
        <h1 className="text-lg font-extrabold md:text-2xl">ご注文手続き</h1>
      </div>

      <div className="grid gap-6 md:grid-cols-[1fr_272px] md:items-start md:gap-6 lg:grid-cols-[1fr_320px] lg:gap-10">
        <div className="space-y-6">
          <form
            id="checkout-form"
            noValidate
            onSubmit={handleSubmit((v) => {
              setSubmitError(null)
              order.mutate(v)
            })}
            className="space-y-4 md:rounded-3xl md:border md:border-line md:bg-white md:p-7"
          >
            <div className="flex items-center justify-between">
              <h2 className="font-extrabold">お届け先</h2>
              {hasProfileAddress && (
                <label className="flex cursor-pointer items-center gap-1.5 text-xs">
                  <input
                    type="checkbox"
                    className="size-4 accent-brown"
                    checked={sameAsProfile}
                    onChange={(e) => toggleSame(e.target.checked)}
                  />
                  登録住所と同じ
                </label>
              )}
            </div>

            <div className="grid gap-4 lg:grid-cols-2">
              <Field label="お名前" error={errors.receiverName?.message}>
                <Input
                  autoComplete="name"
                  placeholder="山田 太郎"
                  readOnly={readOnly}
                  className={inputClass}
                  {...register('receiverName')}
                />
              </Field>
              <Field label="電話番号" error={errors.receiverPhone?.message}>
                <Input
                  type="tel"
                  autoComplete="tel"
                  placeholder="090-0000-0000"
                  readOnly={readOnly}
                  className={inputClass}
                  {...register('receiverPhone')}
                />
              </Field>
            </div>
            <Field label="郵便番号" error={errors.zipcode?.message}>
              <div className="flex gap-2">
                <Input
                  inputMode="numeric"
                  autoComplete="postal-code"
                  placeholder="000-0000"
                  readOnly={readOnly}
                  className={inputClass}
                  {...register('zipcode')}
                />
                {!readOnly && (
                  <button
                    type="button"
                    onClick={runAddressSearch}
                    disabled={searching}
                    className="h-11 shrink-0 rounded-2xl border border-brown px-4 text-xs font-bold text-leaf-dark hover:bg-leaf disabled:opacity-50"
                  >
                    {searching ? '検索中…' : '住所検索'}
                  </button>
                )}
              </div>
            </Field>
            <div className="grid gap-4 lg:grid-cols-2">
              <Field label="住所（都道府県・市区町村）" error={errors.address?.message}>
                <Input
                  autoComplete="address-level2"
                  placeholder="東京都〇〇区"
                  readOnly={readOnly}
                  className={inputClass}
                  {...register('address')}
                />
              </Field>
              <Field label="番地・建物名" error={errors.addressDetail?.message}>
                <Input
                  autoComplete="address-line2"
                  placeholder="1-2-3 〇〇マンション 101"
                  readOnly={readOnly}
                  className={inputClass}
                  {...register('addressDetail')}
                />
              </Field>
            </div>
          </form>

          <section className="md:rounded-3xl md:border md:border-line md:bg-white md:p-7">
            <h2 className="font-extrabold">注文商品（{lines.reduce((n, l) => n + l.quantity, 0)}点）</h2>
            <ul className="mt-3 space-y-3">
              {lines.map((l) => {
                const kind = vegeKindOf(l.categoryName)
                return (
                  <li key={l.key} className="flex items-center gap-3 text-sm">
                    <span
                      className={`grid size-12 shrink-0 place-items-center overflow-hidden rounded-xl ${VEGE_BG[kind]}`}
                    >
                      {l.thumbnailUrl ? (
                        <img src={l.thumbnailUrl} alt="" className="size-full object-cover" />
                      ) : (
                        <VegeIcon kind={kind} size={32} />
                      )}
                    </span>
                    <span className="flex-1">
                      {l.name} {formatWeight(l.weightGram)} × {l.quantity}
                    </span>
                    <span className="font-bold">{yen(l.price * l.quantity)}</span>
                  </li>
                )
              })}
            </ul>
          </section>
        </div>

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
              <dt>お支払い金額</dt>
              <dd className="text-lg">{yen(total)}</dd>
            </div>
            <p className="pt-1 text-[11px] text-ink-soft">実際の決済は行わず、注文完了として処理します。</p>
          </dl>

          {submitError && (
            <p role="alert" className="rounded-xl bg-sale-soft px-4 py-2.5 text-xs text-sale">
              {submitError}
            </p>
          )}

          {/* PC: 요약 아래 / 모바일: 화면 아래 고정 */}
          <div className="fixed inset-x-0 bottom-0 z-20 border-t border-line bg-cream px-4 pt-3 pb-[calc(0.75rem+env(safe-area-inset-bottom))] md:static md:border-0 md:bg-transparent md:p-0">
            <Button type="submit" form="checkout-form" className="w-full" disabled={order.isPending}>
              {order.isPending ? '注文を確定しています…' : `注文を確定する（${yen(total)}）`}
            </Button>
          </div>
        </aside>
      </div>
    </div>
  )
}
