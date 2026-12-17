import { useMutation, useQueryClient } from '@tanstack/react-query'
import { ChevronRight, User } from 'lucide-react'
import { useState } from 'react'
import { NavLink, useNavigate } from 'react-router'
import { errorMessage, logout } from '@/api/client'
import { withdraw } from '@/api/members'
import type { Me } from '@/api/types'
import { ConfirmDialog } from '@/components/ui'
import { ROLE_LABEL } from '@/lib/orders'
import { useAuth } from '@/stores/auth'
import { toast } from '@/stores/toast'

export function ProfileHeader({ me }: { me: Me }) {
  return (
    <div className="flex items-center gap-3">
      <span className="grid size-12 shrink-0 place-items-center rounded-full bg-leaf text-leaf-dark">
        <User className="size-5" />
      </span>
      <div className="min-w-0">
        {/* 좁은 사이드바(패드)에서는 이름 아래로 배지가 내려간다 */}
        <p className="flex flex-wrap items-center gap-x-2 gap-y-0.5 font-bold">
          <span className="whitespace-nowrap">{me.name} 様</span>
          <span className="rounded-full border border-line bg-beige px-2 py-0.5 text-[10px] font-bold whitespace-nowrap">
            {ROLE_LABEL[me.role]}
          </span>
        </p>
        <p className="truncate text-xs text-ink-soft">{me.email}</p>
      </div>
    </div>
  )
}

const rowClass =
  'flex w-full items-center justify-between border-b border-line py-3.5 text-sm md:rounded-xl md:border-0 md:px-3 md:py-2.5'

/**
 * 마이페이지 메뉴. 모바일은 화면 09 본문에, PC는 09·10 왼쪽 사이드바에 쓴다.
 * 관리자에게는 주문·리뷰 메뉴가 없다 (분석서 권한표).
 */
export function MyPageMenu() {
  const me = useAuth((s) => s.user)!
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [confirmWithdraw, setConfirmWithdraw] = useState(false)

  /** 로그인 정보를 지우고 메인으로. leaving 덕분에 RequireAuth가 로그인 화면으로 보내지 않는다. */
  const leave = (message: string) => {
    useAuth.getState().signOut()
    queryClient.clear()
    navigate('/', { replace: true })
    toast(message)
  }

  const logoutMutation = useMutation({
    // 서버 로그아웃(refresh 쿠키 삭제)이 실패해도 화면에서는 로그아웃한다
    mutationFn: () => logout().catch(() => undefined),
    onSettled: () => leave('ログアウトしました'),
  })

  const withdrawMutation = useMutation({
    mutationFn: withdraw,
    onSuccess: () => leave('退会しました。ご利用ありがとうございました。'),
    onError: (e) => {
      setConfirmWithdraw(false)
      toast(errorMessage(e, '退会できませんでした'), { tone: 'error' })
    },
  })

  const links = [
    ...(me.role !== 'ADMIN'
      ? [
          { to: '/mypage/orders', label: '注文履歴' },
          { to: '/mypage/reviews', label: '投稿したレビュー' },
        ]
      : []),
    { to: '/mypage/profile', label: '会員情報の変更' },
    { to: '/mypage/password', label: 'パスワード変更' },
    ...(me.role === 'SELLER' ? [{ to: '/seller', label: '出品者メニュー' }] : []),
  ]

  return (
    <nav aria-label="マイページメニュー">
      <ul className="md:space-y-1">
        {links.map(({ to, label }) => (
          <li key={to}>
            <NavLink
              to={to}
              className={({ isActive }) =>
                `${rowClass} ${isActive ? 'md:bg-leaf md:font-bold md:text-leaf-dark' : 'md:hover:bg-beige'}`
              }
            >
              {label}
              <ChevronRight className="size-4 text-ink-soft" />
            </NavLink>
          </li>
        ))}
        <li>
          <button
            type="button"
            onClick={() => logoutMutation.mutate()}
            disabled={logoutMutation.isPending}
            className={`${rowClass} md:hover:bg-beige`}
          >
            ログアウト
            <ChevronRight className="size-4 text-ink-soft" />
          </button>
        </li>
      </ul>
      {me.role !== 'ADMIN' && (
        <button
          type="button"
          onClick={() => setConfirmWithdraw(true)}
          className="mt-5 text-xs text-ink-soft underline md:px-3"
        >
          退会する
        </button>
      )}

      {confirmWithdraw && (
        <ConfirmDialog
          title="退会しますか？"
          message="退会すると、このアカウントではログインできなくなります。この操作は元に戻せません。"
          confirmLabel="退会する"
          cancelLabel="やめる"
          busy={withdrawMutation.isPending}
          onConfirm={() => withdrawMutation.mutate()}
          onCancel={() => setConfirmWithdraw(false)}
        />
      )}
    </nav>
  )
}

/** PC 왼쪽 사이드바 (화면 09·10) */
export function MyPageSidebar() {
  const me = useAuth((s) => s.user)!
  return (
    <aside className="hidden space-y-5 md:block">
      <ProfileHeader me={me} />
      <MyPageMenu />
    </aside>
  )
}
