import { toast } from '@/stores/toast'

/** 구한 채소 기록 공유: Web Share API가 있으면 공유 시트, 없으면 클립보드에 복사 */
export async function shareRecord(text: string) {
  try {
    if (navigator.share) {
      await navigator.share({ title: 'ベジカリ', text, url: location.origin })
      return
    }
    await navigator.clipboard.writeText(`${text} ${location.origin}`)
    toast('記録をコピーしました')
  } catch (e) {
    // 사용자가 공유 시트를 닫은 경우는 조용히 넘어간다
    if (e instanceof DOMException && e.name === 'AbortError') return
    toast('共有できませんでした', { tone: 'error' })
  }
}
