import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { useAuth } from '@/stores/auth'
import type { ApiError, Me, TokenResponse } from './types'

/**
 * 모든 API는 /api/v1 로 시작한다.
 * withCredentials: refresh 토큰 HttpOnly 쿠키를 주고받기 위해 필요.
 */
export const api = axios.create({
  baseURL: '/api/v1',
  withCredentials: true,
  // 배열은 categoryId=1&categoryId=2 형태로 보낸다 (Spring @RequestParam List 바인딩)
  paramsSerializer: { indexes: null },
})

api.interceptors.request.use((config) => {
  const token = useAuth.getState().accessToken
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

/** 동시에 여러 요청이 401을 받아도 재발급은 한 번만 한다. */
let reissuing: Promise<string> | null = null

export function reissue(): Promise<string> {
  reissuing ??= axios
    .post<TokenResponse>('/api/v1/auth/reissue', null, { withCredentials: true })
    .then(({ data }) => {
      useAuth.getState().setToken(data.accessToken)
      return data.accessToken
    })
    .finally(() => {
      reissuing = null
    })
  return reissuing
}

type RetriableConfig = InternalAxiosRequestConfig & { _retried?: boolean }

const AUTH_PATHS = ['/auth/login', '/auth/reissue', '/auth/logout']

api.interceptors.response.use(undefined, async (error: AxiosError) => {
  const config = error.config as RetriableConfig | undefined
  const isAuthPath = AUTH_PATHS.some((p) => config?.url?.startsWith(p))

  if (error.response?.status === 401 && config && !config._retried && !isAuthPath) {
    config._retried = true
    try {
      const token = await reissue()
      config.headers.Authorization = `Bearer ${token}`
      return api(config)
    } catch {
      useAuth.getState().clear()
    }
  }
  return Promise.reject(error)
})

/** 화면에 보여줄 오류 문구. 백엔드 공통 오류 응답의 message를 우선 쓴다. */
export function errorMessage(error: unknown, fallback = 'エラーが発生しました。もう一度お試しください。') {
  if (axios.isAxiosError<ApiError>(error)) return error.response?.data?.message ?? fallback
  return fallback
}

/* ---------- 인증 ---------- */

export async function fetchMe() {
  const { data } = await api.get<Me>('/members/me')
  useAuth.getState().setUser(data)
  return data
}

export async function login(email: string, password: string) {
  const { data } = await api.post<TokenResponse>('/auth/login', { email, password })
  useAuth.getState().setToken(data.accessToken)
  return fetchMe()
}

export async function logout() {
  try {
    await api.post('/auth/logout')
  } finally {
    useAuth.getState().clear()
  }
}

/** 앱 시작 시 refresh 쿠키로 로그인 상태를 복구한다. 실패하면 비로그인으로 둔다. */
export async function restoreSession() {
  try {
    await reissue()
    await fetchMe()
  } catch {
    useAuth.getState().clear()
  } finally {
    useAuth.getState().markReady()
  }
}
