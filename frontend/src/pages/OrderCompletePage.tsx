import { useQuery } from '@tanstack/react-query'
import axios from 'axios'
import { Check, Leaf, Share2 } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { fetchOrder, fetchRescueStats } from '@/api/orders'
import { VegeIcon } from '@/components/VegeIcon'
import { formatKg } from '@/lib/labels'
import { shareRecord } from '@/lib/share'

/** 画面 08 注文完了 */
export function OrderCompletePage() {
  const orderId = Number(useParams().orderId)

  const order = useQuery({
    queryKey: ['order', orderId],
    queryFn: () => fetchOrder(orderId),
    enabled: Number.isInteger(orderId),
    retry: (count, e) => !(axios.isAxiosError(e) && e.response?.status === 404) && count < 1,
  })
  const rescue = useQuery({ queryKey: ['rescue'], queryFn: fetchRescueStats })

  if (order.isPending && Number.isInteger(orderId)) {
    return <div className="mx-auto h-96 max-w-md animate-pulse rounded-3xl bg-beige" />
  }

  if (!order.data) {
    return (
      <div className="flex flex-col items-center gap-3 py-16 text-center">
        <VegeIcon kind="onion" size={72} />
        <p className="font-bold">注文が見つかりませんでした</p>
        <Link to="/mypage/orders" className="mt-2 text-sm font-bold text-leaf-dark underline">
          注文履歴へ
        </Link>
      </div>
    )
  }

  const { orderNumber, rescuedGram } = order.data
  const totalGram = rescue.data?.totalGram
  const shareText =
    totalGram === undefined
      ? `ベジカリで規格外野菜を${formatKg(rescuedGram)}救いました！`
      : `ベジカリで規格外野菜を${formatKg(rescuedGram)}救いました！これまでに合計${formatKg(totalGram)}。`

  return (
    <div className="mx-auto flex min-h-[70dvh] max-w-md flex-col md:min-h-0 md:rounded-3xl md:border md:border-line md:bg-white md:p-8">
      <div className="flex flex-1 flex-col items-center pt-8 text-center md:pt-0">
        <span className="grid size-16 place-items-center rounded-full bg-brown text-white">
          <Check className="size-8" strokeWidth={2.5} />
        </span>
        <h1 className="mt-5 text-xl font-extrabold">ご注文ありがとうございます</h1>
        <p className="mt-1 text-xs text-ink-soft">注文番号 {orderNumber}</p>

        <section className="mt-6 w-full rounded-3xl bg-leaf px-6 py-6">
          <Leaf className="mx-auto size-5 text-leaf-dark" />
          <p className="mt-2 text-xs font-bold text-leaf-dark">この注文で救った野菜</p>
          <p className="mt-1 font-round text-4xl font-extrabold">{formatKg(rescuedGram)}</p>
          <p className="mt-2 min-h-4 text-xs text-ink-soft">
            {totalGram !== undefined && `これまでに${formatKg(totalGram)}の野菜を救いました`}
          </p>
          <button
            type="button"
            onClick={() => shareRecord(shareText)}
            className="mt-4 inline-flex h-9 items-center gap-1.5 rounded-full border border-brown bg-white px-4 text-xs font-bold hover:bg-cream"
          >
            <Share2 className="size-3.5" />
            記録をシェア
          </button>
        </section>
      </div>

      <div className="mt-10 grid gap-2 md:mt-8 md:grid-cols-2">
        <Link
          to="/mypage/orders"
          className="inline-flex h-12 items-center justify-center rounded-full bg-brown text-sm font-bold text-white hover:bg-brown-dark"
        >
          注文履歴を見る
        </Link>
        <Link
          to="/"
          className="inline-flex h-12 items-center justify-center rounded-full border border-line bg-white text-sm font-bold hover:bg-beige"
        >
          買い物を続ける
        </Link>
      </div>
    </div>
  )
}
