import { create } from 'zustand'

/** 화면 아래에 잠깐 뜨는 알림 (예: カートに追加しました) */
interface Toast {
  id: number
  message: string
  tone: 'info' | 'error'
  link?: { to: string; label: string }
}

interface ToastState {
  toast: Toast | null
  show: (message: string, options?: { tone?: Toast['tone']; link?: Toast['link'] }) => void
  hide: () => void
}

let timer: ReturnType<typeof setTimeout> | undefined

export const useToast = create<ToastState>()((set) => ({
  toast: null,
  show: (message, { tone = 'info', link } = {}) => {
    clearTimeout(timer)
    set({ toast: { id: Date.now(), message, tone, link } })
    timer = setTimeout(() => set({ toast: null }), 3500)
  },
  hide: () => set({ toast: null }),
}))

export const toast = (message: string, options?: Parameters<ToastState['show']>[1]) =>
  useToast.getState().show(message, options)
