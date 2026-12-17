import { useQuery } from '@tanstack/react-query'
import { Search } from 'lucide-react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { fetchCategories } from '@/api/products'
import { VegeIcon } from '@/components/VegeIcon'
import { vegeKindOf } from '@/lib/labels'

/** 画面 03 トップ — 상품 목록 섹션은 API 연동 단계에서 채운다. */
export function TopPage() {
  const navigate = useNavigate()
  const { data: categories = [] } = useQuery({
    queryKey: ['categories'],
    queryFn: fetchCategories,
    staleTime: Infinity,
  })

  const onSearch = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const q = new FormData(e.currentTarget).get('q')?.toString().trim()
    navigate(q ? `/products?q=${encodeURIComponent(q)}` : '/products')
  }

  return (
    <div className="space-y-8">
      <section className="relative overflow-hidden rounded-3xl bg-leaf px-6 pt-6 pb-4 md:px-10 md:pt-10">
        <span className="rounded-full bg-white px-3 py-1 text-[11px] font-bold">今日の野菜レスキュー作戦</span>
        <h1 className="mt-4 text-2xl leading-snug font-extrabold md:text-4xl">
          見た目はちがっても、
          <br />
          鮮度はそのまま。
        </h1>
        <p className="mt-2 hidden text-sm text-ink-soft md:block">規格外の理由と収穫日を見て、納得して選べます。</p>
        <div className="mt-4 flex items-end justify-end gap-2 md:gap-4">
          <VegeIcon kind="cucumber" size={60} />
          <VegeIcon kind="potato" size={56} />
          <VegeIcon kind="tomato" size={52} />
          <VegeIcon kind="carrot" size={56} />
          <VegeIcon kind="onion" size={56} className="hidden md:block" />
        </div>
      </section>

      <form onSubmit={onSearch} role="search" className="relative md:hidden">
        <Search className="pointer-events-none absolute top-1/2 left-4 size-4 -translate-y-1/2 text-ink-soft" />
        <input
          name="q"
          placeholder="どの野菜を救いますか？"
          className="h-11 w-full rounded-full border border-line bg-white pr-4 pl-11 text-sm outline-none focus:border-brown"
        />
      </form>

      <nav aria-label="品目" className="flex gap-3 overflow-x-auto pb-1 md:gap-5">
        {categories.map((c) => (
          <Link
            key={c.id}
            to={`/products?categoryId=${c.id}`}
            className="flex shrink-0 flex-col items-center gap-1.5 text-[11px] font-medium"
          >
            <span className="grid size-14 place-items-center rounded-full border border-line bg-white md:size-16">
              <VegeIcon kind={vegeKindOf(c.name)} size={36} />
            </span>
            {c.name}
          </Link>
        ))}
      </nav>
    </div>
  )
}
