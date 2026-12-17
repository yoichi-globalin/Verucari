import { keepPreviousData, useInfiniteQuery, useQuery } from '@tanstack/react-query'
import { ChevronDown, ChevronLeft, Search, X } from 'lucide-react'
import { useState, type FormEvent, type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import { fetchCategories, fetchProducts } from '@/api/products'
import type { HarvestFilter, ProductSearchParams, ProductSort, ReasonCode } from '@/api/types'
import { ProductCard, ProductCardSkeleton } from '@/components/ProductCard'
import { Button } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { HARVESTS, REASONS, SORTS } from '@/lib/labels'

const PAGE_SIZE = 12

/* ---------- URL 쿼리 ↔ 검색 조건 ---------- */
// 검색 조건은 URL에 둔다: 새로고침·뒤로 가기·공유해도 같은 결과가 나온다.

type MultiKey = 'categoryId' | 'reason' | 'harvest'

const isReason = (v: string): v is ReasonCode => REASONS.some((r) => r.value === v)
const isHarvest = (v: string): v is HarvestFilter => HARVESTS.some((h) => h.value === v)
const isSort = (v: string | null): v is ProductSort => SORTS.some((s) => s.value === v)

function parseFilters(params: URLSearchParams): Required<Omit<ProductSearchParams, 'page' | 'size' | 'keyword'>> & {
  keyword?: string
} {
  const sort = params.get('sort')
  return {
    keyword: params.get('q')?.trim() || undefined,
    categoryId: params.getAll('categoryId').map(Number).filter(Number.isInteger),
    reason: params.getAll('reason').filter(isReason),
    harvest: params.getAll('harvest').filter(isHarvest),
    discounted: params.get('discounted') === 'true',
    sort: isSort(sort) ? sort : 'LATEST',
  }
}

/* ---------- 필터 그룹 ---------- */

interface Group {
  key: MultiKey
  title: string
  /** 모바일 칩에 쓰는 짧은 이름 */
  short: string
  options: { value: string; label: string }[]
}

function CheckList({
  group,
  selected,
  onToggle,
  hideTitle,
}: {
  group: Group
  selected: string[]
  onToggle: (key: MultiKey, value: string) => void
  /** 시트처럼 제목이 이미 위에 있을 때 */
  hideTitle?: boolean
}) {
  return (
    <fieldset>
      <legend className={hideTitle ? 'sr-only' : 'mb-2 text-xs font-bold'}>{group.title}</legend>
      <div className="space-y-1">
        {group.options.map((o) => (
          <label key={o.value} className="flex cursor-pointer items-center gap-2 py-1 text-sm">
            <input
              type="checkbox"
              className="size-4 accent-brown"
              checked={selected.includes(o.value)}
              onChange={() => onToggle(group.key, o.value)}
            />
            {o.label}
          </label>
        ))}
      </div>
    </fieldset>
  )
}

function DiscountToggle({ checked, onChange }: { checked: boolean; onChange: () => void }) {
  return (
    <label className="flex cursor-pointer items-center gap-2 py-1 text-sm font-bold text-sale">
      <input type="checkbox" className="size-4 accent-sale" checked={checked} onChange={onChange} />
      値下げ中のみ
    </label>
  )
}

/** 모바일: 조건 칩을 누르면 아래에서 올라오는 시트 */
function FilterSheet({
  title,
  onClose,
  children,
  total,
}: {
  title: string
  onClose: () => void
  children: ReactNode
  total?: number
}) {
  return (
    <div className="fixed inset-0 z-30 md:hidden" role="dialog" aria-modal="true" aria-label={title}>
      <button type="button" aria-label="閉じる" className="absolute inset-0 bg-ink/30" onClick={onClose} />
      <div className="absolute inset-x-0 bottom-0 rounded-t-3xl bg-cream p-5 pb-[calc(1.25rem+env(safe-area-inset-bottom))]">
        <div className="mb-3 flex items-center justify-between">
          <p className="font-round font-extrabold">{title}</p>
          <button type="button" aria-label="閉じる" onClick={onClose} className="p-1">
            <X className="size-5" />
          </button>
        </div>
        <div className="max-h-[50dvh] overflow-y-auto">{children}</div>
        <Button className="mt-4 w-full" onClick={onClose}>
          {total === undefined ? '結果を見る' : `${total}件の結果を見る`}
        </Button>
      </div>
    </div>
  )
}

/* ---------- 画面 04 商品一覧・検索 ---------- */

export function ProductListPage() {
  const [params, setParams] = useSearchParams()
  const filters = parseFilters(params)
  const [sheet, setSheet] = useState<MultiKey | null>(null)

  const { data: categories = [] } = useQuery({
    queryKey: ['categories'],
    queryFn: fetchCategories,
    staleTime: Infinity,
  })

  const products = useInfiniteQuery({
    queryKey: ['products', filters],
    queryFn: ({ pageParam }) => fetchProducts({ ...filters, page: pageParam, size: PAGE_SIZE }),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.last ? undefined : last.number + 1),
    // 조건을 바꾸는 동안 이전 결과를 그대로 보여준다 (깜빡임 방지)
    placeholderData: keepPreviousData,
  })
  const items = products.data?.pages.flatMap((p) => p.content) ?? []
  const total = products.data?.pages[0]?.totalElements

  const groups: Group[] = [
    {
      key: 'categoryId',
      title: '品目',
      short: '品目',
      options: categories.map((c) => ({ value: String(c.id), label: c.name })),
    },
    { key: 'reason', title: '規格外の理由', short: '理由', options: REASONS },
    { key: 'harvest', title: '収穫日', short: '収穫日', options: HARVESTS },
  ]

  const update = (fn: (next: URLSearchParams) => void) => {
    const next = new URLSearchParams(params)
    fn(next)
    setParams(next, { replace: true })
  }
  const toggle = (key: MultiKey, value: string) =>
    update((next) => {
      const values = next.getAll(key)
      next.delete(key)
      const result = values.includes(value) ? values.filter((v) => v !== value) : [...values, value]
      result.forEach((v) => next.append(key, v))
    })
  const toggleDiscount = () =>
    update((next) => (filters.discounted ? next.delete('discounted') : next.set('discounted', 'true')))
  const setSort = (sort: ProductSort) =>
    update((next) => (sort === 'LATEST' ? next.delete('sort') : next.set('sort', sort)))
  const clearFilters = () =>
    update((next) => ['categoryId', 'reason', 'harvest', 'discounted'].forEach((k) => next.delete(k)))
  const onSearch = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const q = new FormData(e.currentTarget).get('q')?.toString().trim()
    update((next) => (q ? next.set('q', q) : next.delete('q')))
  }

  const selectedOf = (key: MultiKey) => params.getAll(key)
  const hasFilter = filters.categoryId.length + filters.reason.length + filters.harvest.length > 0 || filters.discounted

  const singleCategory =
    filters.categoryId.length === 1 ? categories.find((c) => c.id === filters.categoryId[0]) : undefined
  const heading = filters.keyword
    ? `「${filters.keyword}」の検索結果`
    : singleCategory
      ? singleCategory.name
      : '商品一覧'

  /** 모바일 칩 라벨: 선택이 하나면 「品目・きゅうり」처럼 보여준다 */
  const chipLabel = (g: Group) => {
    const selected = g.options.filter((o) => selectedOf(g.key).includes(o.value))
    if (selected.length === 0) return g.short
    if (selected.length === 1) return `${g.short}・${selected[0].label}`
    return `${g.short}・${selected.length}`
  }
  const sheetGroup = groups.find((g) => g.key === sheet)

  return (
    <div className="md:grid md:grid-cols-[176px_1fr] md:gap-6 lg:grid-cols-[200px_1fr] lg:gap-10">
      {/* PC 사이드바 필터 */}
      <aside className="hidden space-y-5 md:block" aria-label="絞り込み">
        {groups.map((g) => (
          <div key={g.key} className="border-b border-line pb-5">
            <CheckList group={g} selected={selectedOf(g.key)} onToggle={toggle} />
          </div>
        ))}
        <DiscountToggle checked={filters.discounted} onChange={toggleDiscount} />
        {hasFilter && (
          <button type="button" onClick={clearFilters} className="text-xs text-ink-soft underline">
            条件をクリア
          </button>
        )}
      </aside>

      <section>
        {/* 모바일 검색창 + 조건 칩 */}
        <div className="md:hidden">
          <div className="flex items-center gap-2">
            <Link to="/" aria-label="戻る" className="-ml-2 p-2">
              <ChevronLeft className="size-5" />
            </Link>
            <form onSubmit={onSearch} role="search" className="relative flex-1">
              <Search className="pointer-events-none absolute top-1/2 left-3.5 size-4 -translate-y-1/2 text-ink-soft" />
              <input
                key={filters.keyword ?? ''}
                name="q"
                defaultValue={filters.keyword}
                placeholder="野菜の名前で検索"
                className="h-10 w-full rounded-full border border-line bg-beige/60 pr-4 pl-10 text-sm outline-none focus:border-brown"
              />
            </form>
          </div>
          <div className="-mx-4 mt-3 flex gap-2 overflow-x-auto px-4 pb-1">
            {groups.map((g) => {
              const active = selectedOf(g.key).length > 0
              return (
                <button
                  key={g.key}
                  type="button"
                  onClick={() => setSheet(g.key)}
                  className={`flex h-9 shrink-0 items-center gap-1 rounded-full border px-3.5 text-xs font-bold ${
                    active ? 'border-brown bg-brown text-white' : 'border-line bg-white'
                  }`}
                >
                  {chipLabel(g)}
                  <ChevronDown className="size-3.5" />
                </button>
              )
            })}
            <button
              type="button"
              aria-pressed={filters.discounted}
              onClick={toggleDiscount}
              className={`h-9 shrink-0 rounded-full border px-3.5 text-xs font-bold ${
                filters.discounted ? 'border-sale bg-sale text-white' : 'border-line bg-white text-sale'
              }`}
            >
              値下げ中
            </button>
          </div>
        </div>

        <div className="mt-4 flex items-end justify-between gap-4 md:mt-0">
          <h1 className="hidden text-xl font-extrabold md:block">{heading}</h1>
          <span className="text-xs text-ink-soft md:ml-auto">{total !== undefined ? `${total}件` : ''}</span>
          <label className="relative flex items-center text-xs font-bold">
            <span className="sr-only">並び替え</span>
            <select
              value={filters.sort}
              onChange={(e) => setSort(e.target.value as ProductSort)}
              className="cursor-pointer appearance-none bg-transparent pr-5 outline-none"
            >
              {SORTS.map((s) => (
                <option key={s.value} value={s.value}>
                  {s.label}
                </option>
              ))}
            </select>
            <ChevronDown className="pointer-events-none absolute right-0 size-3.5" />
          </label>
        </div>

        <div className="mt-4">
          {products.isPending ? (
            <div className="grid grid-cols-2 gap-x-3 gap-y-6 md:gap-x-4 lg:grid-cols-3 lg:gap-x-5">
              {Array.from({ length: 6 }, (_, i) => (
                <ProductCardSkeleton key={i} />
              ))}
            </div>
          ) : products.isError ? (
            <div className="flex flex-col items-center gap-3 py-16 text-center text-sm text-ink-soft">
              <p>商品を読み込めませんでした。</p>
              <Button variant="outline" onClick={() => products.refetch()}>
                もう一度読み込む
              </Button>
            </div>
          ) : items.length === 0 ? (
            <div className="flex flex-col items-center gap-3 py-16 text-center">
              <VegeIcon kind="onion" size={72} />
              <p className="font-bold">条件に合う野菜が見つかりませんでした</p>
              <p className="text-xs text-ink-soft">キーワードや絞り込み条件を変えてみてください。</p>
              {hasFilter && (
                <Button variant="outline" onClick={clearFilters} className="mt-2">
                  条件をクリア
                </Button>
              )}
            </div>
          ) : (
            <>
              <ul
                className={`grid grid-cols-2 gap-x-3 gap-y-6 transition-opacity md:gap-x-4 lg:grid-cols-3 lg:gap-x-5 ${products.isPlaceholderData ? 'opacity-50' : ''}`}
              >
                {items.map((p) => (
                  <li key={p.id}>
                    <ProductCard product={p} />
                  </li>
                ))}
              </ul>
              {products.hasNextPage && (
                <div className="mt-10 flex justify-center">
                  <Button
                    variant="outline"
                    disabled={products.isFetchingNextPage}
                    onClick={() => products.fetchNextPage()}
                  >
                    {products.isFetchingNextPage ? '読み込み中…' : 'もっと見る'}
                  </Button>
                </div>
              )}
            </>
          )}
        </div>
      </section>

      {sheetGroup && (
        <FilterSheet title={sheetGroup.title} onClose={() => setSheet(null)} total={total}>
          <CheckList group={sheetGroup} selected={selectedOf(sheetGroup.key)} onToggle={toggle} hideTitle />
        </FilterSheet>
      )}
    </div>
  )
}
