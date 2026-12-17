import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import type { Role } from '@/api/types'
import { useAuth } from '@/stores/auth'

/**
 * 로그인·권한이 필요한 화면 가드 (분석서 「이용자별 권한」 표 기준).
 * 비로그인 → /login?redirect=현재경로, 권한 없음 → 메인.
 * 화면 가드는 UX용일 뿐이고, 실제 권한 검사는 백엔드 Spring Security가 한다.
 */
export function RequireAuth({ roles, children }: { roles?: Role[]; children: ReactNode }) {
  const { status, user, leaving } = useAuth()
  const location = useLocation()

  if (status === 'loading') return null

  if (!user) {
    // 직접 로그아웃·탈퇴 → 메인으로 가는 중이니 로그인 화면으로 보내지 않는다
    if (leaving) return null
    const redirect = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/login?redirect=${redirect}`} replace />
  }

  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />

  return children
}
