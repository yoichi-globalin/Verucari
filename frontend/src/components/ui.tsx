import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode } from 'react'
import { forwardRef } from 'react'

const cx = (...names: Array<string | false | null | undefined>) => names.filter(Boolean).join(' ')

type ButtonVariant = 'primary' | 'outline' | 'ghost' | 'danger' | 'dangerSolid'

const buttonVariants: Record<ButtonVariant, string> = {
  primary: 'bg-brown text-white hover:bg-brown-dark disabled:bg-brown/50',
  outline: 'border border-line bg-white text-ink hover:bg-beige',
  ghost: 'text-ink hover:bg-beige',
  danger: 'border border-sale bg-white text-sale hover:bg-sale-soft',
  dangerSolid: 'bg-sale text-white hover:bg-sale/90 disabled:bg-sale/50',
}

export function Button({
  variant = 'primary',
  className,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: ButtonVariant }) {
  return (
    <button
      className={cx(
        'inline-flex h-12 items-center justify-center gap-1.5 rounded-full px-6 text-sm font-bold transition-colors disabled:cursor-not-allowed',
        buttonVariants[variant],
        className,
      )}
      {...props}
    />
  )
}

export const Input = forwardRef<HTMLInputElement, InputHTMLAttributes<HTMLInputElement>>(function Input(
  { className, ...props },
  ref,
) {
  return (
    <input
      ref={ref}
      className={cx(
        'h-11 w-full rounded-2xl border border-line bg-white px-4 text-sm outline-none placeholder:text-ink-soft/60 focus:border-brown',
        className,
      )}
      {...props}
    />
  )
})

export function Field({ label, error, children }: { label: string; error?: string; children: ReactNode }) {
  return (
    <label className="block space-y-1.5">
      <span className="text-xs font-bold">{label}</span>
      {children}
      {error && <span className="block text-xs text-sale">{error}</span>}
    </label>
  )
}

/** 수확 시점 태그(연두) · 규격 외 사유 태그(베이지) */
export function Tag({ tone = 'reason', children }: { tone?: 'harvest' | 'reason'; children: ReactNode }) {
  return (
    <span
      className={cx(
        'inline-flex items-center rounded-full px-2 py-0.5 text-[11px] font-medium',
        tone === 'harvest' ? 'bg-leaf text-leaf-dark' : 'bg-beige text-ink-soft',
      )}
    >
      {children}
    </span>
  )
}

/** 할인 배지 + 판매가 + 원가 취소선. 금액은 엔(円) 정수. */
export function Price({ price, original, size = 'md' }: { price: number; original?: number; size?: 'md' | 'lg' }) {
  const rate = original && original > price ? Math.round(((original - price) / original) * 100) : 0
  const lg = size === 'lg'
  return (
    <span className="inline-flex items-center gap-1.5">
      {rate > 0 && (
        <span
          className={cx(
            'rounded-md bg-sale font-bold text-white',
            lg ? 'px-2 py-0.5 text-xs' : 'px-1.5 py-0.5 text-[11px]',
          )}
        >
          -{rate}%
        </span>
      )}
      <span className={cx('font-bold', lg && 'text-2xl')}>¥{price.toLocaleString('ja-JP')}</span>
      {rate > 0 && (
        <span className={cx('text-ink-soft line-through', lg ? 'text-sm' : 'text-xs')}>
          ¥{original!.toLocaleString('ja-JP')}
        </span>
      )}
    </span>
  )
}

/** − 1 + 수량 선택 */
export function QuantityStepper({
  value,
  max,
  onChange,
  disabled,
}: {
  value: number
  max: number
  onChange: (next: number) => void
  disabled?: boolean
}) {
  const btn =
    'grid size-8 place-items-center rounded-full text-base hover:bg-beige disabled:opacity-30 disabled:hover:bg-transparent'
  return (
    <span className="inline-flex h-10 items-center rounded-full border border-line bg-white px-1">
      <button
        type="button"
        aria-label="数量を減らす"
        className={btn}
        disabled={disabled || value <= 1}
        onClick={() => onChange(value - 1)}
      >
        −
      </button>
      <span className="w-7 text-center text-sm font-bold tabular-nums" aria-live="polite">
        {value}
      </span>
      <button
        type="button"
        aria-label="数量を増やす"
        className={btn}
        disabled={disabled || value >= max}
        onClick={() => onChange(value + 1)}
      >
        +
      </button>
    </span>
  )
}

/** ★ 별점 (1~5) */
export function Stars({ value, className }: { value: number; className?: string }) {
  return (
    <span className={cx('inline-flex text-[#e0a526]', className)} role="img" aria-label={`5点中${value}点`}>
      {Array.from({ length: 5 }, (_, i) => (
        <span key={i} aria-hidden className={i < Math.round(value) ? '' : 'opacity-25'}>
          ★
        </span>
      ))}
    </span>
  )
}

/** 삭제처럼 되돌리기 어려운 동작 전에 묻는 창 */
export function ConfirmDialog({
  title,
  message,
  confirmLabel,
  cancelLabel = 'キャンセル',
  busy,
  onConfirm,
  onCancel,
}: {
  title: string
  message: string
  confirmLabel: string
  /** 확인 버튼이 「キャンセル」일 때 헷갈리지 않게 바꾼다 */
  cancelLabel?: string
  busy?: boolean
  onConfirm: () => void
  onCancel: () => void
}) {
  return (
    <div
      className="fixed inset-0 z-40 grid place-items-center p-6"
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="confirm-title"
    >
      <button type="button" aria-label="閉じる" className="absolute inset-0 bg-ink/30" onClick={onCancel} />
      <div className="relative w-full max-w-sm rounded-3xl bg-cream p-6 text-center shadow-xl">
        <p id="confirm-title" className="font-round text-lg font-extrabold">
          {title}
        </p>
        <p className="mt-2 text-sm text-ink-soft">{message}</p>
        <div className="mt-6 grid grid-cols-2 gap-2">
          <Button variant="outline" onClick={onCancel} disabled={busy}>
            {cancelLabel}
          </Button>
          <Button variant="dangerSolid" onClick={onConfirm} disabled={busy}>
            {busy ? '処理中…' : confirmLabel}
          </Button>
        </div>
      </div>
    </div>
  )
}
