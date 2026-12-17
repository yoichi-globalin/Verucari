import { create } from 'zustand'
import type { Me } from '@/api/types'

/**
 * 로그인 상태.
 * access 토큰은 XSS 대비로 메모리(이 store)에만 두고 localStorage에 저장하지 않는다.
 * 새로고침하면 사라지므로 앱 시작 시 /auth/reissue(HttpOnly refresh 쿠키)로 복구한다.
 */
interface AuthState {
  /** 'loading': 앱 시작 직후 세션 복구 중 */
  status: 'loading' | 'ready'
  accessToken: string | null
  user: Me | null
  /**
   * 사용자가 직접 로그아웃·탈퇴해서 메인으로 이동하는 중.
   * zustand 변경은 바로 그려지지만 화면 이동은 transition이라 늦게 반영된다.
   * 그 사이 RequireAuth가 /login?redirect=… 으로 보내지 않도록 이동이 끝날 때까지 켜 둔다.
   */
  leaving: boolean
  setToken: (token: string) => void
  setUser: (user: Me) => void
  clear: () => void
  /** 직접 로그아웃·탈퇴: 로그인 정보를 지우고 leaving을 켠다 */
  signOut: () => void
  /** 화면 이동이 끝나면 AppLayout이 끈다 */
  finishLeaving: () => void
  markReady: () => void
}

export const useAuth = create<AuthState>()((set) => ({
  status: 'loading',
  accessToken: null,
  user: null,
  leaving: false,
  setToken: (accessToken) => set({ accessToken }),
  setUser: (user) => set({ user }),
  clear: () => set({ accessToken: null, user: null }),
  signOut: () => set({ accessToken: null, user: null, leaving: true }),
  finishLeaving: () => set({ leaving: false }),
  markReady: () => set({ status: 'ready' }),
}))
