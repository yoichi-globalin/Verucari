import type { HarvestFilter, ProductSort, ProductSummary, ReasonCode } from '@/api/types'
import type { VegeKind } from '@/components/VegeIcon'
import { daysBetween, todayJst } from './date'

export const REASONS: { value: ReasonCode; label: string }[] = [
  { value: 'BENT', label: '曲がり' },
  { value: 'SPLIT', label: '割れ・二股' },
  { value: 'SMALL', label: '小さめ' },
  { value: 'LARGE', label: '大きめ' },
  { value: 'SCAR', label: 'キズ' },
  { value: 'COLOR', label: '色ムラ' },
  { value: 'OTHER', label: 'その他' },
]
export const REASON_LABEL = Object.fromEntries(REASONS.map((r) => [r.value, r.label])) as Record<ReasonCode, string>

export const HARVESTS: { value: HarvestFilter; label: string }[] = [
  { value: 'TODAY', label: '今日収穫' },
  { value: 'YESTERDAY', label: '昨日収穫' },
  { value: 'AFTER_ORDER', label: '注文後に収穫' },
]

export const SORTS: { value: ProductSort; label: string }[] = [
  { value: 'LATEST', label: '新着順' },
  { value: 'PRICE_ASC', label: '価格の安い順' },
  { value: 'DISCOUNT', label: '割引率の高い順' },
]

/** 카드에 보이는 수확 태그: 今日収穫 / 昨日収穫 / n日前収穫 / 注文後に収穫 */
export function harvestLabel({ harvestedAt }: Pick<ProductSummary, 'harvestedAt'>) {
  if (!harvestedAt) return '注文後に収穫'
  const days = daysBetween(harvestedAt, todayJst())
  if (days <= 0) return '今日収穫'
  if (days === 1) return '昨日収穫'
  return `${days}日前収穫`
}

/** 1000 → 1kg, 1500 → 1.5kg, 500 → 500g */
export function formatWeight(gram: number) {
  return gram >= 1000 ? `${Number((gram / 1000).toFixed(1))}kg` : `${gram}g`
}

/** 품목 이름 → 자리표시 캐릭터 */
const KIND_BY_NAME: Record<string, VegeKind> = {
  じゃがいも: 'potato',
  にんじん: 'carrot',
  きゅうり: 'cucumber',
  トマト: 'tomato',
  玉ねぎ: 'onion',
  大根: 'daikon',
}
export const vegeKindOf = (categoryName: string): VegeKind => KIND_BY_NAME[categoryName] ?? 'potato'

/** 캐릭터별 바탕색 (화면 설계서의 연한 바탕색) */
export const VEGE_BG_HEX: Record<VegeKind, string> = {
  cucumber: '#e5efdc',
  carrot: '#fbe6d8',
  tomato: '#f9e0db',
  potato: '#f1e6d5',
  onion: '#f5ecd6',
  daikon: '#e8eee3',
}

/** 같은 색의 Tailwind 클래스 (클래스 이름은 문자열 그대로 있어야 Tailwind가 만든다) */
export const VEGE_BG: Record<VegeKind, string> = {
  cucumber: 'bg-[#e5efdc]',
  carrot: 'bg-[#fbe6d8]',
  tomato: 'bg-[#f9e0db]',
  potato: 'bg-[#f1e6d5]',
  onion: 'bg-[#f5ecd6]',
  daikon: 'bg-[#e8eee3]',
}

/** 구한 채소 무게: 2500 → 2.5kg (항상 kg, 소수 1자리) */
export const formatKg = (gram: number) => `${(gram / 1000).toFixed(1)}kg`
