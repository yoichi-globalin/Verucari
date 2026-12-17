import { VegeIcon } from '@/components/VegeIcon'

/** 아직 구현 전인 화면. 화면 설계서 번호와 이름을 보여준다. */
export function ScreenPlaceholder({ no, title, note }: { no: string; title: string; note?: string }) {
  return (
    <section className="mx-auto flex max-w-md flex-col items-center gap-4 rounded-3xl border border-line bg-white px-6 py-12 text-center">
      <VegeIcon kind="onion" size={64} />
      <span className="rounded-full bg-leaf px-3 py-1 text-xs font-bold text-leaf-dark">画面 {no}</span>
      <h1 className="text-xl font-extrabold">{title}</h1>
      <p className="text-sm text-ink-soft">{note ?? 'この画面は準備中です。'}</p>
    </section>
  )
}
