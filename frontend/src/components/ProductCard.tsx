import { Link } from 'react-router'
import type { ProductSummary } from '@/api/types'
import { Price, Tag } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { formatWeight, harvestLabel, REASON_LABEL, VEGE_BG, vegeKindOf } from '@/lib/labels'

export function ProductCard({ product: p }: { product: ProductSummary }) {
  const kind = vegeKindOf(p.categoryName)
  const soldOut = p.stock <= 0

  return (
    <Link to={`/products/${p.id}`} className="group block">
      <div className={`relative grid aspect-square place-items-center overflow-hidden rounded-2xl ${VEGE_BG[kind]}`}>
        {p.thumbnailUrl ? (
          <img src={p.thumbnailUrl} alt={p.name} loading="lazy" className="size-full object-cover" />
        ) : (
          <VegeIcon kind={kind} size={64} className="h-auto w-[38%] transition-transform group-hover:scale-105" />
        )}
        {soldOut && (
          <span className="absolute inset-0 grid place-items-center bg-white/60 text-sm font-bold text-ink-soft">
            売り切れ
          </span>
        )}
      </div>
      <div className="mt-2 flex flex-wrap gap-1">
        <Tag tone="harvest">{harvestLabel(p)}</Tag>
        {p.reasons.map((r) => (
          <Tag key={r}>{REASON_LABEL[r]}</Tag>
        ))}
      </div>
      <p className="mt-1.5 text-sm leading-snug font-medium">
        {p.name} <span className="text-xs font-normal text-ink-soft">{formatWeight(p.weightGram)}</span>
      </p>
      <div className="mt-1">
        <Price price={p.price} original={p.originalPrice ?? undefined} />
      </div>
    </Link>
  )
}

export function ProductCardSkeleton() {
  return (
    <div className="animate-pulse">
      <div className="aspect-square rounded-2xl bg-beige" />
      <div className="mt-2 h-4 w-1/2 rounded bg-beige" />
      <div className="mt-2 h-4 w-3/4 rounded bg-beige" />
    </div>
  )
}
