import { createBrowserRouter } from 'react-router'
import { AppLayout } from '@/components/layout/AppLayout'
import { RequireAuth } from '@/components/layout/RequireAuth'
import { CartPage } from '@/pages/CartPage'
import { CheckoutPage } from '@/pages/CheckoutPage'
import { LoginPage } from '@/pages/LoginPage'
import { MyPage } from '@/pages/MyPage'
import { OrderHistoryPage } from '@/pages/OrderHistoryPage'
import { OrderCompletePage } from '@/pages/OrderCompletePage'
import { ProductDetailPage } from '@/pages/ProductDetailPage'
import { ProductFormPage } from '@/pages/ProductFormPage'
import { ProductListPage } from '@/pages/ProductListPage'
import { ReviewWritePage } from '@/pages/ReviewWritePage'
import { ScreenPlaceholder } from '@/pages/ScreenPlaceholder'
import { SellerPage } from '@/pages/SellerPage'
import { SignupPage } from '@/pages/SignupPage'
import { TopPage } from '@/pages/TopPage'

/**
 * 화면 설계서 14개 화면 ↔ 경로
 * 05-A(관리자 상세)는 별도 경로 없이 05에서 role === 'ADMIN'일 때 삭제 버튼만 보인다.
 * 장바구니·주문은 관리자 X (분석서 권한표).
 */
const BUYER: ('USER' | 'SELLER')[] = ['USER', 'SELLER']

export const router = createBrowserRouter([
  {
    element: <AppLayout />,
    children: [
      { path: '/', element: <TopPage /> },
      { path: '/products', element: <ProductListPage /> },
      {
        path: '/cart',
        element: (
          <RequireAuth roles={BUYER}>
            <CartPage />
          </RequireAuth>
        ),
      },
      {
        path: '/mypage',
        element: (
          <RequireAuth>
            <MyPage />
          </RequireAuth>
        ),
      },
      {
        path: '/mypage/orders',
        element: (
          <RequireAuth roles={BUYER}>
            <OrderHistoryPage />
          </RequireAuth>
        ),
      },
      // 마이페이지 메뉴에 있지만 화면 설계서에 화면이 없는 곳 (API: PATCH /members/me, PATCH /members/me/password)
      {
        path: '/mypage/reviews',
        element: (
          <RequireAuth roles={BUYER}>
            <ScreenPlaceholder no="09" title="投稿したレビュー" note="画面設計待ち" />
          </RequireAuth>
        ),
      },
      {
        path: '/mypage/profile',
        element: (
          <RequireAuth>
            <ScreenPlaceholder no="09" title="会員情報の変更" note="画面設計待ち" />
          </RequireAuth>
        ),
      },
      {
        path: '/mypage/password',
        element: (
          <RequireAuth>
            <ScreenPlaceholder no="09" title="パスワード変更" note="画面設計待ち" />
          </RequireAuth>
        ),
      },
      {
        path: '/seller',
        element: (
          <RequireAuth roles={['SELLER']}>
            <SellerPage />
          </RequireAuth>
        ),
      },
      {
        path: '*',
        element: <ScreenPlaceholder no="404" title="ページが見つかりません" note="URLをご確認ください。" />,
      },
    ],
  },
  {
    // 모바일 하단 탭이 없는 화면
    element: <AppLayout tabBar={false} />,
    children: [
      // 모바일은 하단 탭 대신 수량·カート·購入する 고정 바
      { path: '/products/:productId', element: <ProductDetailPage /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/signup', element: <SignupPage /> },
      {
        path: '/checkout',
        element: (
          <RequireAuth roles={BUYER}>
            <CheckoutPage />
          </RequireAuth>
        ),
      },
      {
        path: '/orders/:orderId/complete',
        element: (
          <RequireAuth roles={BUYER}>
            <OrderCompletePage />
          </RequireAuth>
        ),
      },
      {
        // orderId가 있어야 새로고침해도 GET /orders/{orderId}로 상품 정보를 다시 불러올 수 있다
        path: '/orders/:orderId/items/:orderItemId/review',
        element: (
          <RequireAuth roles={BUYER}>
            <ReviewWritePage />
          </RequireAuth>
        ),
      },
      {
        path: '/seller/products/new',
        element: (
          <RequireAuth roles={['SELLER']}>
            <ProductFormPage />
          </RequireAuth>
        ),
      },
      {
        // 화면 12와 같은 폼 (13의 「編集」)
        path: '/seller/products/:productId/edit',
        element: (
          <RequireAuth roles={['SELLER']}>
            <ProductFormPage />
          </RequireAuth>
        ),
      },
    ],
  },
])
