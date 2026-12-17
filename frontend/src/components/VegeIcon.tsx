import type { ReactNode } from 'react'

/**
 * 화면 설계서의 얼굴 있는 채소 캐릭터.
 * 실제 상품 사진이 없을 때 자리표시로도 쓴다.
 */
export type VegeKind = 'cucumber' | 'carrot' | 'tomato' | 'potato' | 'onion' | 'daikon'

const STROKE = '#4a3420'
const INK = '#3b2a1c'

function Face({ cx, cy, scale = 1 }: { cx: number; cy: number; scale?: number }) {
  const e = 4.5 * scale
  return (
    <g>
      <ellipse
        cx={cx - e - 3 * scale}
        cy={cy + 3.5 * scale}
        rx={2.6 * scale}
        ry={1.6 * scale}
        fill="#f4a3a3"
        opacity={0.75}
      />
      <ellipse
        cx={cx + e + 3 * scale}
        cy={cy + 3.5 * scale}
        rx={2.6 * scale}
        ry={1.6 * scale}
        fill="#f4a3a3"
        opacity={0.75}
      />
      <circle cx={cx - e} cy={cy} r={1.7 * scale} fill={INK} />
      <circle cx={cx + e} cy={cy} r={1.7 * scale} fill={INK} />
      <path
        d={`M${cx - 2.2 * scale} ${cy + 3 * scale} q${2.2 * scale} ${2.4 * scale} ${4.4 * scale} 0`}
        fill="none"
        stroke={INK}
        strokeWidth={1.6 * scale}
        strokeLinecap="round"
      />
    </g>
  )
}

const shapes: Record<VegeKind, ReactNode> = {
  cucumber: (
    <>
      <path d="M30 5.5q2-1.5 4 0v2h-4z" fill="#6b8f3e" stroke={STROKE} strokeWidth="2" />
      <rect x="21" y="7" width="22" height="51" rx="11" fill="#8bc163" stroke={STROKE} strokeWidth="2.5" />
      <circle cx="26" cy="44" r="1" fill="#4f7a2c" />
      <circle cx="38" cy="16" r="1" fill="#4f7a2c" />
      <circle cx="37" cy="49" r="1" fill="#4f7a2c" />
      <Face cx={32} cy={27} />
    </>
  ),
  carrot: (
    <>
      <path
        d="M32 15q-6-8-10-6 2 5 8 7M32 15q0-9 4-10 1 6-2 10M32 15q7-6 10-3-4 4-9 4"
        fill="#7cb342"
        stroke={STROKE}
        strokeWidth="1.8"
        strokeLinejoin="round"
      />
      <path
        d="M19 19q13-6 26 0L34.5 57q-2.5 4-5 0z"
        fill="#f08a3c"
        stroke={STROKE}
        strokeWidth="2.5"
        strokeLinejoin="round"
      />
      <path d="M24 32h4M35 41h4" stroke="#c96a26" strokeWidth="1.6" strokeLinecap="round" />
      <Face cx={32} cy={25} scale={0.9} />
    </>
  ),
  tomato: (
    <>
      <circle cx="32" cy="36" r="21" fill="#ef5b4b" stroke={STROKE} strokeWidth="2.5" />
      <path
        d="M32 18l-3-4 3 1.5 3-1.5zM32 18l-8-1 5 3M32 18l8-1-5 3"
        fill="#6b9a3a"
        stroke={STROKE}
        strokeWidth="1.6"
        strokeLinejoin="round"
      />
      <ellipse cx="22" cy="28" rx="3" ry="1.8" fill="#fff" opacity="0.5" transform="rotate(-30 22 28)" />
      <Face cx={32} cy={37} />
    </>
  ),
  potato: (
    <>
      <path
        d="M10 34c0-13 10-23 23-23s21 9 21 21-9 22-22 22S10 46 10 34z"
        fill="#e2b066"
        stroke={STROKE}
        strokeWidth="2.5"
      />
      <circle cx="19" cy="25" r="1.2" fill="#b8843d" />
      <circle cx="45" cy="44" r="1.2" fill="#b8843d" />
      <circle cx="44" cy="22" r="1" fill="#b8843d" />
      <Face cx={32} cy={33} />
    </>
  ),
  onion: (
    <>
      <path d="M32 6q2 5 1 9" stroke={STROKE} strokeWidth="2" fill="none" strokeLinecap="round" />
      <path
        d="M32 14C22 22 12 30 12 41c0 10 9 16 20 16s20-6 20-16c0-11-10-19-20-27z"
        fill="#f3d9a8"
        stroke={STROKE}
        strokeWidth="2.5"
        strokeLinejoin="round"
      />
      <path d="M32 16c-6 8-9 18-6 40M32 16c6 8 9 18 6 40" stroke="#d6b27a" strokeWidth="1.4" fill="none" />
      <Face cx={32} cy={40} scale={0.9} />
    </>
  ),
  daikon: (
    <>
      <path
        d="M32 16q-7-9-12-7 2 6 9 8M32 16q0-10 4-11 2 7-2 11M32 16q8-7 12-4-4 5-10 5"
        fill="#86b84f"
        stroke={STROKE}
        strokeWidth="1.8"
        strokeLinejoin="round"
      />
      <path
        d="M19 18h26q2 18-7 34-6 8-12 0-9-16-7-34z"
        fill="#f6f1e4"
        stroke={STROKE}
        strokeWidth="2.5"
        strokeLinejoin="round"
      />
      <path d="M20 18h24q0 5-1 7H21q-1-3-1-7z" fill="#d7e8b4" />
      <Face cx={32} cy={33} scale={0.9} />
    </>
  ),
}

export const VEGE_LABEL: Record<VegeKind, string> = {
  potato: 'じゃがいも',
  carrot: 'にんじん',
  cucumber: 'きゅうり',
  tomato: 'トマト',
  onion: '玉ねぎ',
  daikon: '大根',
}

export function VegeIcon({ kind, size = 48, className }: { kind: VegeKind; size?: number; className?: string }) {
  return (
    <svg viewBox="0 0 64 64" width={size} height={size} className={className} role="img" aria-label={VEGE_LABEL[kind]}>
      {shapes[kind]}
    </svg>
  )
}
