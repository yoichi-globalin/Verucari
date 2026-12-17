import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import axios from 'axios'
import { ChevronLeft, Star } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { Link, useNavigate, useParams } from 'react-router'
import { z } from 'zod'
import { errorMessage } from '@/api/client'
import { fetchOrder } from '@/api/orders'
import { createReview } from '@/api/reviews'
import { ImagePicker } from '@/components/ImagePicker'
import { Button } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { toJstDate } from '@/lib/date'
import { formatWeight, VEGE_BG, vegeKindOf } from '@/lib/labels'
import { toast } from '@/stores/toast'

const MAX_CONTENT = 500

const schema = z.object({
  rating: z.number({ error: '評価を選んでください' }).int().min(1, '評価を選んでください').max(5),
  content: z
    .string()
    .trim()
    .min(1, 'レビュー内容を入力してください')
    .max(MAX_CONTENT, `${MAX_CONTENT}文字以内で入力してください`),
})
type FormValues = z.infer<typeof schema>

const RATING_LABEL = ['', 'いまひとつ', 'もう少し', 'ふつう', 'よかった', 'とてもよかった']

/** 별점 고르기: 라디오 버튼 5개 (키보드 ←→로도 고를 수 있다) */
function StarInput({ value, onChange }: { value: number; onChange: (n: number) => void }) {
  const [hover, setHover] = useState(0)
  const shown = hover || value
  return (
    <div className="flex flex-col items-center gap-1.5">
      <div role="radiogroup" aria-label="評価" className="flex gap-1.5" onMouseLeave={() => setHover(0)}>
        {[1, 2, 3, 4, 5].map((n) => (
          <label
            key={n}
            className="cursor-pointer rounded-full p-0.5 focus-within:ring-2 focus-within:ring-brown"
            onMouseEnter={() => setHover(n)}
          >
            <input
              type="radio"
              name="rating"
              value={n}
              checked={value === n}
              onChange={() => onChange(n)}
              aria-label={`${n}つ星・${RATING_LABEL[n]}`}
              className="sr-only"
            />
            <Star
              className={`size-9 ${n <= shown ? 'fill-[#e8a317] text-[#e8a317]' : 'text-line'}`}
              strokeWidth={1.75}
            />
          </label>
        ))}
      </div>
      <p className="h-4 text-xs text-ink-soft" aria-live="polite">
        {shown ? RATING_LABEL[shown] : ''}
      </p>
    </div>
  )
}

function Notice({ children }: { children: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-3 py-16 text-center">
      <VegeIcon kind="tomato" size={72} />
      <p className="font-bold">{children}</p>
      <Link to="/mypage/orders" className="mt-2 text-sm font-bold text-leaf-dark underline">
        注文履歴へ戻る
      </Link>
    </div>
  )
}

/** 画面 11 レビューを書く */
export function ReviewWritePage() {
  const params = useParams()
  const orderId = Number(params.orderId)
  const orderItemId = Number(params.orderItemId)
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [images, setImages] = useState<File[]>([])
  const [submitError, setSubmitError] = useState<string | null>(null)

  const order = useQuery({
    queryKey: ['order', orderId],
    queryFn: () => fetchOrder(orderId),
    enabled: Number.isInteger(orderId),
    retry: (count, e) => !(axios.isAxiosError(e) && e.response?.status === 404) && count < 1,
  })

  const {
    control,
    register,
    handleSubmit,
    watch,
    formState: { errors },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: { rating: 0, content: '' } })
  const length = watch('content').trim().length

  const post = useMutation({
    mutationFn: (v: FormValues) => createReview({ orderItemId, rating: v.rating, content: v.content.trim() }, images),
    onSuccess: () => {
      // 주문 내역의 버튼, 상세의 리뷰 목록·평점을 다시 불러온다
      void queryClient.invalidateQueries({ queryKey: ['orders'] })
      void queryClient.invalidateQueries({ queryKey: ['order'] })
      void queryClient.invalidateQueries({ queryKey: ['sellerReviews'] })
      void queryClient.invalidateQueries({ queryKey: ['product'] })
      toast('レビューを投稿しました。ありがとうございます！')
      navigate('/mypage/orders?status=DELIVERED', { replace: true })
    },
    onError: (e) => setSubmitError(errorMessage(e, '投稿できませんでした。もう一度お試しください。')),
  })

  if (order.isPending && Number.isInteger(orderId)) {
    return <div className="mx-auto h-96 max-w-lg animate-pulse rounded-3xl bg-beige" />
  }

  const item = order.data?.items.find((i) => i.id === orderItemId)
  if (!order.data || !item) return <Notice>注文した商品が見つかりませんでした</Notice>
  if (order.data.status !== 'DELIVERED') return <Notice>取引完了後にレビューを書けます</Notice>
  if (item.reviewed) return <Notice>この商品のレビューは投稿済みです</Notice>

  const kind = vegeKindOf(item.categoryName)
  const [, m, d] = toJstDate(order.data.orderedAt).split('-')

  return (
    <div className="mx-auto max-w-lg pb-24 md:rounded-3xl md:border md:border-line md:bg-white md:p-8 md:pb-8">
      <div className="mb-5 flex items-center gap-2">
        <button type="button" onClick={() => navigate(-1)} aria-label="戻る" className="-ml-2 p-2 md:hidden">
          <ChevronLeft className="size-5" />
        </button>
        <h1 className="text-lg font-extrabold md:text-2xl">レビューを書く</h1>
      </div>

      <div className="flex items-center gap-3">
        <span className={`grid size-14 shrink-0 place-items-center overflow-hidden rounded-2xl ${VEGE_BG[kind]}`}>
          {item.thumbnailUrl ? (
            <img src={item.thumbnailUrl} alt="" className="size-full object-cover" />
          ) : (
            <VegeIcon kind={kind} size={36} />
          )}
        </span>
        <div>
          <p className="text-sm font-bold">
            {item.name} <span className="font-normal">{formatWeight(item.weightGram)}</span>
          </p>
          <p className="text-xs text-ink-soft">
            {item.sellerName}・{Number(m)}/{Number(d)}注文・取引完了
          </p>
        </div>
      </div>

      <form
        id="review-form"
        noValidate
        onSubmit={handleSubmit((v) => {
          setSubmitError(null)
          post.mutate(v)
        })}
        className="mt-6 space-y-6"
      >
        <fieldset className="text-center">
          <legend className="mb-2 w-full text-sm font-bold">野菜はいかがでしたか？</legend>
          <Controller
            control={control}
            name="rating"
            render={({ field }) => <StarInput value={field.value} onChange={field.onChange} />}
          />
          {errors.rating && <p className="text-xs text-sale">{errors.rating.message}</p>}
        </fieldset>

        <label className="block space-y-1.5">
          <span className="flex justify-between text-xs font-bold">
            レビュー内容
            <span className={`font-normal ${length > MAX_CONTENT ? 'text-sale' : 'text-ink-soft'}`}>
              {length} / {MAX_CONTENT}
            </span>
          </span>
          <textarea
            rows={6}
            placeholder="野菜の状態や味、規格外の理由と実物が合っていたかを教えてください"
            className="w-full resize-none rounded-2xl border border-line bg-white px-4 py-3 text-sm outline-none placeholder:text-ink-soft/60 focus:border-brown"
            aria-invalid={!!errors.content}
            {...register('content')}
          />
          {errors.content && <span className="block text-xs text-sale">{errors.content.message}</span>}
        </label>

        <div className="space-y-1.5">
          <p className="text-xs font-bold">写真（任意）</p>
          <ImagePicker files={images} onChange={setImages} label="レビュー写真" />
        </div>

        <p className="text-[11px] text-ink-soft">取引が完了した商品ごとに1回レビューを書けます。</p>

        {submitError && (
          <p role="alert" className="rounded-xl bg-sale-soft px-4 py-2.5 text-xs text-sale">
            {submitError}
          </p>
        )}
      </form>

      {/* PC: 폼 아래 / 모바일: 화면 아래 고정 */}
      <div className="fixed inset-x-0 bottom-0 z-20 border-t border-line bg-cream px-4 pt-3 pb-[calc(0.75rem+env(safe-area-inset-bottom))] md:static md:mt-6 md:border-0 md:bg-transparent md:p-0">
        <Button type="submit" form="review-form" className="w-full" disabled={post.isPending}>
          {post.isPending ? '投稿しています…' : '投稿する'}
        </Button>
      </div>
    </div>
  )
}
