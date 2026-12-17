import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft, Clock } from 'lucide-react'
import { useState, type InputHTMLAttributes, type ReactNode } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { Link, useNavigate, useParams } from 'react-router'
import { z } from 'zod'
import { errorMessage } from '@/api/client'
import { fetchCategories } from '@/api/products'
import { createProduct, fetchSellerProducts, updateProduct } from '@/api/seller'
import type { HarvestFilter, ProductFormRequest, ReasonCode, SellerProduct } from '@/api/types'
import { ImagePicker } from '@/components/ImagePicker'
import { Button } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { MAX_IMAGES } from '@/lib/images'
import { HARVESTS, harvestLabel, REASONS } from '@/lib/labels'
import { toast } from '@/stores/toast'

const intField = (label: string, min: number, max: number) =>
  z
    .number({ error: `${label}を入力してください` })
    .int(`${label}は整数で入力してください`)
    .min(min, `${label}は${min}以上にしてください`)
    .max(max, `${label}は${max.toLocaleString()}以下にしてください`)

const schemaFor = (mode: 'create' | 'edit') =>
  z.object({
    categoryId: z.number({ error: '品目を選んでください' }),
    name: z.string().trim().min(1, '商品名を入力してください').max(40, '40文字以内で入力してください'),
    reasons: z
      .array(z.enum(['BENT', 'SPLIT', 'SMALL', 'LARGE', 'SCAR', 'COLOR', 'OTHER']))
      .min(1, '規格外の理由を1つ以上選んでください'),
    harvest:
      mode === 'create'
        ? z.enum(['TODAY', 'YESTERDAY', 'AFTER_ORDER'], { error: '収穫日を選んでください' })
        : z.enum(['TODAY', 'YESTERDAY', 'AFTER_ORDER']).optional(),
    weightGram: intField('重さ', 1, 100_000),
    basePrice: intField('価格', 1, 1_000_000),
    // 새로 올릴 때는 1점 이상, 수정에서는 0(매진)도 가능
    stock: intField('在庫', mode === 'create' ? 1 : 0, 9_999),
    autoDiscount: z.boolean(),
    description: z.string().trim().max(300, '300文字以内で入力してください'),
  })
type FormValues = z.infer<ReturnType<typeof schemaFor>>

const chipClass = (on: boolean) =>
  `h-9 rounded-full px-4 text-xs font-bold ${on ? 'bg-brown text-white' : 'border border-line bg-white hover:bg-beige'}`

const inputClass =
  'h-11 w-full rounded-2xl border border-line bg-white px-4 text-sm outline-none placeholder:text-ink-soft/60 focus:border-brown aria-invalid:border-sale'

function FieldBlock({ label, error, children }: { label: string; error?: string; children: ReactNode }) {
  return (
    <div className="space-y-1.5">
      <p className="text-xs font-bold">{label}</p>
      {children}
      {error && <p className="text-xs text-sale">{error}</p>}
    </div>
  )
}

/** 숫자 입력 + 단위 (g · ¥ · 点) */
function UnitInput({
  unit,
  invalid,
  ...props
}: InputHTMLAttributes<HTMLInputElement> & { unit: string; invalid?: boolean }) {
  return (
    <label
      className={`flex h-11 items-center rounded-2xl border bg-white px-3 focus-within:border-brown ${invalid ? 'border-sale' : 'border-line'}`}
    >
      <input
        type="number"
        inputMode="numeric"
        className="w-full min-w-0 bg-transparent text-sm outline-none"
        {...props}
      />
      <span className="shrink-0 pl-1 text-xs text-ink-soft">{unit}</span>
    </label>
  )
}

/** 画面 12 商品を出品 (출품) · 수정 (/seller/products/:productId/edit) */
export function ProductFormPage() {
  const productId = Number(useParams().productId)
  const editing = Number.isInteger(productId)
  const mine = useQuery({ queryKey: ['seller', 'products'], queryFn: fetchSellerProducts, enabled: editing })

  if (!editing) return <ProductForm />
  if (mine.isPending) return <div className="mx-auto h-96 max-w-4xl animate-pulse rounded-3xl bg-beige" />
  const product = mine.data?.find((p) => p.id === productId)
  if (!product) {
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center">
        <VegeIcon kind="onion" size={72} />
        <p className="font-bold">商品が見つかりませんでした</p>
        <Link to="/seller" className="text-sm font-bold text-leaf-dark underline">
          出品者メニューへ
        </Link>
      </div>
    )
  }
  return <ProductForm product={product} />
}

function ProductForm({ product }: { product?: SellerProduct }) {
  const mode = product ? 'edit' : 'create'
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const categories = useQuery({ queryKey: ['categories'], queryFn: fetchCategories, staleTime: Infinity })

  const [images, setImages] = useState<File[]>([])
  const [keepUrls, setKeepUrls] = useState<string[]>(product?.imageUrls ?? [])
  const [imageError, setImageError] = useState<string | null>(null)
  const [submitError, setSubmitError] = useState<string | null>(null)
  const imageCount = keepUrls.length + images.length

  const {
    control,
    getValues,
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schemaFor(mode)),
    defaultValues: product
      ? {
          categoryId: product.categoryId,
          name: product.name,
          reasons: product.reasons,
          weightGram: product.weightGram,
          basePrice: product.basePrice,
          stock: product.stock,
          autoDiscount: product.autoDiscount,
          description: product.description,
        }
      : { reasons: [], autoDiscount: true, description: '' },
  })

  const save = useMutation({
    mutationFn: (v: FormValues) => {
      const request: ProductFormRequest = {
        categoryId: v.categoryId,
        name: v.name.trim(),
        reasons: v.reasons,
        weightGram: v.weightGram,
        basePrice: v.basePrice,
        stock: v.stock,
        autoDiscount: v.autoDiscount,
        description: v.description.trim(),
        ...(product ? { keepImageUrls: keepUrls } : { harvest: v.harvest }),
      }
      return product ? updateProduct(product.id, request, images) : createProduct(request, images).then(() => undefined)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['seller'] })
      void queryClient.invalidateQueries({ queryKey: ['products'] })
      void queryClient.invalidateQueries({ queryKey: ['product'] })
      toast(product ? '変更を保存しました' : '出品しました！')
      navigate('/seller', { replace: true })
    },
    onError: (e) => setSubmitError(errorMessage(e, '保存できませんでした。もう一度お試しください。')),
  })

  const checkImages = () => {
    const problem = imageCount === 0 ? '写真を1枚以上選んでください' : null
    setImageError(problem)
    return !problem
  }

  const onSubmit = handleSubmit(
    (v) => {
      setSubmitError(null)
      if (checkImages()) save.mutate(v)
    },
    () => checkImages(),
  )

  return (
    <div className="mx-auto max-w-4xl">
      <div className="mb-5 flex items-center gap-2 md:mb-6">
        <button type="button" onClick={() => navigate(-1)} aria-label="戻る" className="-ml-2 p-2 md:hidden">
          <ChevronLeft className="size-5" />
        </button>
        <h1 className="text-lg font-extrabold md:text-2xl">{product ? '商品を編集' : '商品を出品'}</h1>
      </div>

      <form noValidate onSubmit={onSubmit} className="space-y-5">
        <div className="grid gap-5 md:grid-cols-2 md:items-start">
          {/* 왼쪽: 사진 · 품목 · 상품명 */}
          <section className="space-y-5 md:rounded-3xl md:border md:border-line md:bg-white md:p-6">
            <FieldBlock label={`商品写真（1〜${MAX_IMAGES}枚）`} error={imageError ?? undefined}>
              <ImagePicker
                files={images}
                onChange={(next) => {
                  setImages(next)
                  if (next.length + keepUrls.length > 0) setImageError(null)
                }}
                existing={keepUrls}
                onRemoveExisting={(url) => setKeepUrls((urls) => urls.filter((u) => u !== url))}
                label="商品写真"
                invalid={!!imageError}
              />
              <p className="text-[11px] text-ink-soft">1枚目が一覧の表紙になります。</p>
            </FieldBlock>

            <FieldBlock label="品目" error={errors.categoryId?.message}>
              <select
                className={inputClass}
                aria-label="品目"
                aria-invalid={!!errors.categoryId}
                defaultValue={product?.categoryId ?? ''}
                {...register('categoryId', { setValueAs: (v) => (v === '' ? undefined : Number(v)) })}
              >
                <option value="">選んでください</option>
                {categories.data?.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </FieldBlock>

            <FieldBlock label="商品名" error={errors.name?.message}>
              <input
                className={inputClass}
                placeholder="例：曲がりきゅうり"
                aria-label="商品名"
                aria-invalid={!!errors.name}
                {...register('name')}
              />
            </FieldBlock>

            <FieldBlock label="ひとこと（任意）" error={errors.description?.message}>
              <textarea
                rows={3}
                placeholder="例：朝どれです。サラダや浅漬けにおすすめ。"
                aria-label="ひとこと"
                className="w-full resize-none rounded-2xl border border-line bg-white px-4 py-3 text-sm outline-none placeholder:text-ink-soft/60 focus:border-brown"
                {...register('description')}
              />
            </FieldBlock>
          </section>

          {/* 오른쪽: 사유 · 수확일 · 중량 · 가격 · 재고 */}
          <section className="space-y-5 md:rounded-3xl md:border md:border-line md:bg-white md:p-6">
            <FieldBlock label="規格外の理由（複数選択可）" error={errors.reasons?.message}>
              <Controller
                control={control}
                name="reasons"
                render={({ field }) => (
                  <div className="flex flex-wrap gap-2" role="group" aria-label="規格外の理由">
                    {REASONS.map(({ value, label }) => {
                      const on = field.value.includes(value)
                      return (
                        <button
                          key={value}
                          type="button"
                          aria-pressed={on}
                          onClick={() => {
                            // 렌더 전에 연달아 눌러도 빠지지 않게 지금 값을 읽는다
                            const now = getValues('reasons')
                            field.onChange(
                              now.includes(value) ? now.filter((r: ReasonCode) => r !== value) : [...now, value],
                            )
                          }}
                          className={chipClass(on)}
                        >
                          {label}
                        </button>
                      )
                    })}
                  </div>
                )}
              />
            </FieldBlock>

            <FieldBlock label="収穫日" error={errors.harvest?.message}>
              {product ? (
                <p className="rounded-2xl bg-beige/60 px-4 py-2.5 text-sm">
                  {harvestLabel(product)}
                  <span className="ml-2 text-[11px] text-ink-soft">（出品後は変更できません）</span>
                </p>
              ) : (
                <Controller
                  control={control}
                  name="harvest"
                  render={({ field }) => (
                    <div role="radiogroup" aria-label="収穫日" className="grid grid-cols-3 gap-2">
                      {HARVESTS.map(({ value, label }) => {
                        const on = field.value === value
                        return (
                          <button
                            key={value}
                            type="button"
                            role="radio"
                            aria-checked={on}
                            onClick={() => field.onChange(value as HarvestFilter)}
                            className={`h-11 rounded-2xl text-xs font-bold ${
                              on
                                ? 'border-2 border-brown bg-leaf text-leaf-dark'
                                : 'border border-line bg-white hover:bg-beige'
                            }`}
                          >
                            {label}
                          </button>
                        )
                      })}
                    </div>
                  )}
                />
              )}
            </FieldBlock>

            <div className="grid grid-cols-3 gap-2">
              <FieldBlock label="重さ" error={errors.weightGram?.message}>
                <UnitInput
                  unit="g"
                  placeholder="1000"
                  aria-label="重さ（g）"
                  invalid={!!errors.weightGram}
                  {...register('weightGram', { valueAsNumber: true })}
                />
              </FieldBlock>
              <FieldBlock label="価格" error={errors.basePrice?.message}>
                <UnitInput
                  unit="¥"
                  placeholder="280"
                  aria-label="価格（円）"
                  invalid={!!errors.basePrice}
                  {...register('basePrice', { valueAsNumber: true })}
                />
              </FieldBlock>
              <FieldBlock label="在庫" error={errors.stock?.message}>
                <UnitInput
                  unit="点"
                  placeholder="10"
                  aria-label="在庫（点）"
                  invalid={!!errors.stock}
                  {...register('stock', { valueAsNumber: true })}
                />
              </FieldBlock>
            </div>
            {product && product.originalPrice !== null && (
              <p className="text-[11px] text-sale">
                いまは自動値下げで¥{product.price.toLocaleString()}
                で販売中です。価格は値下げ前の金額を入力してください。
              </p>
            )}
          </section>
        </div>

        <label className="flex cursor-pointer items-start gap-3 rounded-3xl bg-sale-soft p-5">
          <span className="flex-1">
            <span className="flex items-center gap-1.5 text-sm font-bold">
              <Clock className="size-4 text-sale" />
              自動値下げを使う
            </span>
            <span className="mt-1 block text-xs leading-relaxed">
              収穫からの日数に応じて、決めたルールで価格が下がります。
              <br />
              値下げルール：収穫2日後 -10%、3日後 -20%（仮）
            </span>
          </span>
          <input type="checkbox" className="mt-0.5 size-5 accent-sale" {...register('autoDiscount')} />
        </label>

        {submitError && (
          <p role="alert" className="rounded-xl bg-sale-soft px-4 py-2.5 text-xs text-sale">
            {submitError}
          </p>
        )}

        <div className="flex justify-end">
          <Button type="submit" className="w-full md:w-1/2" disabled={save.isPending}>
            {save.isPending ? '保存しています…' : product ? '変更を保存する' : '出品する'}
          </Button>
        </div>
      </form>
    </div>
  )
}
