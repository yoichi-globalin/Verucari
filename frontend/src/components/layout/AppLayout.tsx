import { Home, LayoutGrid, Leaf, Search, ShoppingCart, User } from 'lucide-react'
import { useEffect, type FormEvent } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate, useSearchParams } from 'react-router'
import { useCart } from '@/api/cart'
import { Toaster } from '@/components/Toaster'
import { VegeIcon } from '@/components/VegeIcon'
import { useAuth } from '@/stores/auth'

function Logo({ small }: { small?: boolean }) {
  return (
    <Link
      to="/"
      className="flex shrink-0 items-center gap-1.5 font-round font-extrabold tracking-wider whitespace-nowrap"
    >
      <VegeIcon kind="potato" size={small ? 22 : 26} />
      <span className={small ? 'text-sm' : 'text-lg'}>ベジカリ</span>
    </Link>
  )
}

/** 장바구니에 담긴 상품 종류 수 */
function CartBadge({ className = '' }: { className?: string }) {
  const { data } = useCart()
  const count = data?.length ?? 0
  if (count === 0) return null
  return (
    <span
      aria-label={`カートに${count}件`}
      className={`grid h-4 min-w-4 place-items-center rounded-full bg-sale px-1 text-[10px] leading-none font-bold text-white ${className}`}
    >
      {count > 99 ? '99+' : count}
    </span>
  )
}

function SearchBox() {
  const navigate = useNavigate()
  const [params] = useSearchParams()

  const onSubmit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const q = new FormData(e.currentTarget).get('q')?.toString().trim()
    navigate(q ? `/products?q=${encodeURIComponent(q)}` : '/products')
  }

  return (
    <form onSubmit={onSubmit} role="search" className="relative w-full max-w-sm min-w-0">
      <Search className="pointer-events-none absolute top-1/2 left-3.5 size-4 -translate-y-1/2 text-ink-soft" />
      <input
        key={params.get('q') ?? ''}
        name="q"
        defaultValue={params.get('q') ?? ''}
        placeholder="野菜の名前で検索"
        className="h-10 w-full rounded-full border border-line bg-white pr-4 pl-10 text-sm outline-none focus:border-brown"
      />
    </form>
  )
}

const navLinkClass = ({ isActive }: { isActive: boolean }) =>
  `relative flex items-center gap-1.5 rounded-xl px-2.5 py-2 text-sm font-medium whitespace-nowrap lg:px-3 ${isActive ? 'bg-leaf text-leaf-dark' : 'hover:bg-beige'}`

/** 패드(md)에서는 아이콘만, PC(lg)부터 글자도. 화면 읽기 프로그램에는 늘 읽힌다 */
function NavLabel({ children }: { children: string }) {
  return <span className="sr-only lg:not-sr-only">{children}</span>
}

function PcHeader() {
  const role = useAuth((s) => s.user?.role)
  return (
    <header className="sticky top-0 z-20 hidden border-b border-line bg-cream/95 backdrop-blur md:block">
      <div className="mx-auto flex h-16 max-w-6xl items-center gap-4 px-6 lg:gap-6 lg:px-8">
        <Logo />
        <SearchBox />
        <nav className="ml-auto flex shrink-0 items-center gap-0.5 lg:gap-1">
          {role === 'SELLER' && (
            <NavLink to="/seller" title="出品者メニュー" className={navLinkClass}>
              <Leaf className="size-4" />
              <NavLabel>出品者メニュー</NavLabel>
            </NavLink>
          )}
          <NavLink to="/products" title="商品一覧" className={navLinkClass}>
            <LayoutGrid className="size-4" />
            <NavLabel>商品一覧</NavLabel>
          </NavLink>
          <NavLink to="/cart" title="カート" className={navLinkClass}>
            <ShoppingCart className="size-4" />
            <NavLabel>カート</NavLabel>
            <CartBadge className="absolute -top-0.5 right-0 lg:static" />
          </NavLink>
          <NavLink to="/mypage" title="マイページ" className={navLinkClass}>
            <User className="size-4" />
            <NavLabel>マイページ</NavLabel>
          </NavLink>
        </nav>
      </div>
    </header>
  )
}

function MobileHeader() {
  return (
    <header className="sticky top-0 z-20 flex h-14 items-center justify-between border-b border-line bg-cream/95 px-4 backdrop-blur md:hidden">
      <Logo small />
      <Link to="/cart" aria-label="カート" className="relative grid size-9 place-items-center rounded-full bg-beige">
        <ShoppingCart className="size-4" />
        <CartBadge className="absolute -top-1 -right-1" />
      </Link>
    </header>
  )
}

const tabs = [
  { to: '/', label: 'ホーム', icon: Home, end: true },
  { to: '/products', label: '商品', icon: LayoutGrid, end: false },
  { to: '/cart', label: 'カート', icon: ShoppingCart, end: false },
  { to: '/mypage', label: 'マイページ', icon: User, end: false },
]

function MobileTabBar() {
  return (
    <nav className="fixed inset-x-0 bottom-0 z-20 grid grid-cols-4 border-t border-line bg-cream pb-[env(safe-area-inset-bottom)] md:hidden">
      {tabs.map(({ to, label, icon: Icon, end }) => (
        <NavLink key={to} to={to} end={end} className="flex flex-col items-center gap-1 py-2 text-[11px] font-medium">
          {({ isActive }) => (
            <>
              <span
                className={`relative grid h-7 w-11 place-items-center rounded-full ${isActive ? 'bg-leaf text-leaf-dark' : ''}`}
              >
                <Icon className="size-4.5" />
                {to === '/cart' && <CartBadge className="absolute -top-1 right-1" />}
              </span>
              <span className={isActive ? 'font-bold' : ''}>{label}</span>
            </>
          )}
        </NavLink>
      ))}
    </nav>
  )
}

function Footer() {
  return (
    <footer className="mt-16 hidden border-t border-line bg-beige md:block">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-6 text-xs lg:px-8">
        <Logo small />
        <span className="text-ink-soft">見た目はちがっても、鮮度はそのまま。</span>
      </div>
    </footer>
  )
}

/**
 * 모든 화면 공통 틀.
 * tabBar=false: 로그인·주문서·리뷰 작성처럼 모바일 하단 탭이 없는 화면.
 */
export function AppLayout({ tabBar = true }: { tabBar?: boolean }) {
  const { pathname } = useLocation()
  // 로그아웃·탈퇴 후 메인 화면이 그려지면 leaving을 끈다 (stores/auth.ts 참고)
  useEffect(() => {
    if (useAuth.getState().leaving) useAuth.getState().finishLeaving()
  }, [pathname])

  return (
    <div className="flex min-h-dvh flex-col">
      <PcHeader />
      <MobileHeader />
      <main
        className={`mx-auto w-full max-w-6xl flex-1 px-4 py-6 md:px-6 md:py-8 lg:px-8 lg:py-10 ${tabBar ? 'pb-24 md:pb-10' : ''}`}
      >
        <Outlet />
      </main>
      <Footer />
      {tabBar && <MobileTabBar />}
      <Toaster />
    </div>
  )
}
