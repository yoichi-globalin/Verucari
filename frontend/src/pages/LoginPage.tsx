import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router'
import { z } from 'zod'
import { errorMessage, login } from '@/api/client'
import { Button, Field, Input } from '@/components/ui'
import { VegeIcon } from '@/components/VegeIcon'
import { SHOW_TEST_ACCOUNT, TEST_ACCOUNT } from '@/mocks/testAccount'

const schema = z.object({
  email: z.email('メールアドレスの形式で入力してください'),
  password: z.string().min(1, 'パスワードを入力してください'),
})
type FormValues = z.infer<typeof schema>

/** 画面 01 ログイン */
export function LoginPage() {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  /** 회원가입 직후 넘어오면 안내 문구를 띄우고 이메일을 채워 둔다 */
  const registeredEmail = (useLocation().state as { registeredEmail?: string } | null)?.registeredEmail
  const redirectParam = params.get('redirect')
  const [serverError, setServerError] = useState<string | null>(null)
  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { email: registeredEmail ?? '', password: '' },
  })

  const onSubmit = async ({ email, password }: FormValues) => {
    setServerError(null)
    try {
      await login(email, password)
      // 오픈 리다이렉트 방지: 앱 내부 경로만 허용
      const redirect = params.get('redirect')
      navigate(redirect?.startsWith('/') && !redirect.startsWith('//') ? redirect : '/', { replace: true })
    } catch (e) {
      setServerError(errorMessage(e, 'メールアドレスまたはパスワードが正しくありません。'))
    }
  }

  return (
    <div className="mx-auto grid max-w-4xl items-center gap-10 md:grid-cols-2 md:gap-6 lg:gap-10">
      <section className="hidden h-full flex-col justify-between rounded-3xl bg-leaf p-7 md:flex lg:p-10">
        <div>
          <p className="font-round text-2xl leading-snug font-extrabold lg:text-3xl">
            見た目はちがっても、
            <br />
            鮮度はそのまま。
          </p>
          <p className="mt-4 text-sm text-ink-soft">
            規格外で捨てられるはずだった野菜を、
            <br />
            農家から直接お得に。
          </p>
        </div>
        <div className="mt-10 flex items-end gap-3">
          <VegeIcon kind="cucumber" size={72} />
          <VegeIcon kind="potato" size={64} />
          <VegeIcon kind="tomato" size={60} />
          <VegeIcon kind="carrot" size={64} />
        </div>
      </section>

      <section className="mx-auto w-full max-w-sm">
        <div className="mb-8 flex flex-col items-center gap-3 md:hidden">
          <div className="flex items-end gap-2">
            <VegeIcon kind="carrot" size={44} />
            <VegeIcon kind="potato" size={64} />
            <VegeIcon kind="tomato" size={44} />
          </div>
          <p className="font-round text-3xl font-extrabold tracking-widest">ベジカリ</p>
          <p className="text-xs text-ink-soft">見た目はちがっても、鮮度はそのまま。</p>
        </div>

        <h1 className="mb-6 hidden text-xl font-extrabold md:block">ログイン</h1>

        {registeredEmail && (
          <p role="status" className="mb-4 rounded-xl bg-leaf px-4 py-2.5 text-xs font-medium text-leaf-dark">
            会員登録が完了しました。ログインしてください。
          </p>
        )}

        <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
          <Field label="メールアドレス" error={errors.email?.message}>
            <Input type="email" autoComplete="email" placeholder="email@example.com" {...register('email')} />
          </Field>
          <Field label="パスワード" error={errors.password?.message}>
            <Input
              type="password"
              autoComplete="current-password"
              placeholder="パスワードを入力"
              {...register('password')}
            />
          </Field>

          {serverError && <p className="rounded-xl bg-sale-soft px-4 py-2.5 text-xs text-sale">{serverError}</p>}

          <Button type="submit" disabled={isSubmitting} className="w-full">
            {isSubmitting ? 'ログイン中…' : 'ログイン'}
          </Button>
        </form>

        <div className="mt-6 flex items-center justify-center gap-4 text-xs">
          <Link
            to={redirectParam ? `/signup?redirect=${encodeURIComponent(redirectParam)}` : '/signup'}
            className="font-bold text-leaf-dark"
          >
            新規会員登録
          </Link>
          <span className="h-3 w-px bg-line" />
          <Link to="/" className="text-ink-soft">
            ログインせずに見る
          </Link>
        </div>

        {/* 임시: 개발 서버 + 목업에서만 보이는 테스트 계정 안내 (mocks/testAccount.ts) */}
        {SHOW_TEST_ACCOUNT && (
          <aside
            aria-label="テスト用アカウント"
            className="mt-8 rounded-2xl border border-dashed border-line bg-beige/60 p-4 text-xs"
          >
            <p className="flex items-center justify-between font-bold">
              テスト用アカウント
              <span className="rounded-full bg-white px-2 py-0.5 text-[10px] font-medium text-ink-soft">
                開発中のみ表示
              </span>
            </p>
            <dl className="mt-2 grid grid-cols-[auto_1fr] gap-x-3 gap-y-1">
              <dt className="text-ink-soft">メール</dt>
              <dd className="font-mono select-all">{TEST_ACCOUNT.email}</dd>
              <dt className="text-ink-soft">パスワード</dt>
              <dd className="font-mono select-all">{TEST_ACCOUNT.password}</dd>
              <dt className="text-ink-soft">種別</dt>
              <dd>
                {TEST_ACCOUNT.roleLabel}（{TEST_ACCOUNT.name}）
              </dd>
            </dl>
            <button
              type="button"
              onClick={() => {
                setValue('email', TEST_ACCOUNT.email, { shouldValidate: true })
                setValue('password', TEST_ACCOUNT.password, { shouldValidate: true })
                setServerError(null)
              }}
              className="mt-3 h-8 w-full rounded-full border border-line bg-white font-bold hover:bg-cream"
            >
              入力する
            </button>
          </aside>
        )}
      </section>
    </div>
  )
}
