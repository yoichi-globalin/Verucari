import { useQuery } from '@tanstack/react-query'
import { Leaf, Share2 } from 'lucide-react'
import { Link } from 'react-router'
import { fetchOrders, fetchRescueStats } from '@/api/orders'
import { MyPageMenu, MyPageSidebar, ProfileHeader } from '@/components/mypage/MyPageMenu'
import { OrderCard } from '@/components/mypage/OrderCard'
import { formatKg } from '@/lib/labels'
import { shareRecord } from '@/lib/share'
import { useAuth } from '@/stores/auth'

/** 「わたしが救った野菜」 카드 */
function RescueCard() {
  const rescue = useQuery({ queryKey: ['rescue'], queryFn: fetchRescueStats })

  if (rescue.isPending) return <div className="h-36 animate-pulse rounded-3xl bg-brown/20" />
  if (!rescue.data) {
    return <div className="rounded-3xl bg-beige p-6 text-sm text-ink-soft">記録を読み込めませんでした。</div>
  }

  const { totalGram, monthGram, monthOrderCount } = rescue.data
  return (
    <section className="rounded-3xl bg-brown p-6 text-white">
      <p className="flex items-center gap-1.5 text-xs">
        <Leaf className="size-3.5" />
        わたしが救った野菜
      </p>
      <p className="mt-2 font-round text-4xl font-extrabold">{formatKg(totalGram)}</p>
      <div className="mt-3 flex items-center justify-between text-xs">
        <span>
          今月 {formatKg(monthGram)}・注文 {monthOrderCount}件
        </span>
        <button
          type="button"
          onClick={() => shareRecord(`ベジカリで規格外野菜を${formatKg(totalGram)}救いました！`)}
          className="inline-flex h-8 items-center gap-1 rounded-full border border-white/70 px-3 font-bold hover:bg-white/10"
        >
          <Share2 className="size-3.5" />
          シェア
        </button>
      </div>
    </section>
  )
}

/** PC 전용: 최근 주문 2건 */
function RecentOrders() {
  const orders = useQuery({ queryKey: ['orders', 'recent'], queryFn: () => fetchOrders({ page: 0, size: 2 }) })
  return (
    <section>
      <div className="mb-3 flex items-center justify-between">
        <h2 className="font-extrabold">最近の注文</h2>
        <Link to="/mypage/orders" className="text-xs text-ink-soft hover:underline">
          すべて見る
        </Link>
      </div>
      {orders.isPending ? (
        <div className="h-28 animate-pulse rounded-3xl bg-beige" />
      ) : orders.data?.content.length ? (
        <div className="space-y-3">
          {orders.data.content.map((o) => (
            <OrderCard key={o.id} order={o} />
          ))}
        </div>
      ) : (
        <p className="rounded-3xl bg-beige p-6 text-center text-sm text-ink-soft">
          まだ注文がありません。
          <Link to="/products" className="ml-1 font-bold text-leaf-dark underline">
            野菜を探す
          </Link>
        </p>
      )}
    </section>
  )
}

/** 画面 09 マイページ */
export function MyPage() {
  const me = useAuth((s) => s.user)!
  const buyer = me.role !== 'ADMIN'

  return (
    <div className="md:grid md:grid-cols-[184px_1fr] md:gap-6 lg:grid-cols-[220px_1fr] lg:gap-10">
      <MyPageSidebar />

      <div className="space-y-6">
        <h1 className="text-lg font-extrabold md:text-2xl">マイページ</h1>

        {/* 모바일: 프로필 → 기록 → 메뉴 */}
        <div className="md:hidden">
          <ProfileHeader me={me} />
        </div>

        {buyer ? (
          <RescueCard />
        ) : (
          <p className="rounded-3xl bg-sale-soft p-5 text-sm text-sale">
            管理者アカウントです。商品とレビューの削除は各商品ページから行えます。
          </p>
        )}

        <div className="md:hidden">
          <MyPageMenu />
        </div>

        {buyer && (
          <div className="hidden md:block">
            <RecentOrders />
          </div>
        )}
      </div>
    </div>
  )
}
