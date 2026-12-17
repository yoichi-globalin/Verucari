import { zodResolver } from '@hookform/resolvers/zod'
import axios from 'axios'
import { ChevronLeft } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { z } from 'zod'
import { errorMessage } from '@/api/client'
import { checkEmail, searchAddress, signup } from '@/api/members'
import type { MemberType } from '@/api/types'
import { Button, Field, Input } from '@/components/ui'
import { addressDetailField, addressField, digits, nameField, phoneField, zipcodeField } from '@/lib/validation'

const schema = z
  .object({
    role: z.enum(['USER', 'SELLER']),
    email: z.email('メールアドレスの形式で入力してください'),
    password: z
      .string()
      .min(8, '8文字以上で入力してください')
      .regex(/[A-Za-z]/, '英字を含めてください')
      .regex(/[0-9]/, '数字を含めてください'),
    passwordConfirm: z.string().min(1, 'もう一度入力してください'),
    name: nameField,
    phone: phoneField,
    zipcode: zipcodeField,
    address: addressField,
    addressDetail: addressDetailField,
    farmName: z.string().trim(),
    activityArea: z.string().trim(),
  })
  .refine((v) => v.password === v.passwordConfirm, { message: 'パスワードが一致しません', path: ['passwordConfirm'] })
  .refine((v) => v.role !== 'SELLER' || v.farmName.length > 0, {
    message: '農園・畑の名前を入力してください',
    path: ['farmName'],
  })
  .refine((v) => v.role !== 'SELLER' || v.activityArea.length > 0, {
    message: '活動エリアを入力してください',
    path: ['activityArea'],
  })

type FormValues = z.infer<typeof schema>

const MEMBER_TYPES: { value: MemberType; label: string }[] = [
  { value: 'USER', label: '購入者' },
  { value: 'SELLER', label: '出品者' },
]

/** 입력칸 옆 작은 버튼 (重複チェック · 住所検索) */
function SideButton({ children, ...props }: { children: ReactNode; onClick: () => void; disabled?: boolean }) {
  return (
    <button
      type="button"
      className="h-11 shrink-0 rounded-2xl border border-brown px-4 text-xs font-bold text-leaf-dark hover:bg-leaf disabled:opacity-50"
      {...props}
    >
      {children}
    </button>
  )
}

/** 画面 02 新規会員登録 */
export function SignupPage() {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const redirect = params.get('redirect')

  const [serverError, setServerError] = useState<string | null>(null)
  /** 마지막으로 중복 확인한 이메일과 결과. 이메일을 고치면 다시 확인해야 한다. */
  const [emailCheck, setEmailCheck] = useState<{ email: string; available: boolean } | null>(null)
  const [checkingEmail, setCheckingEmail] = useState(false)
  const [searchingAddress, setSearchingAddress] = useState(false)

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    setError,
    clearErrors,
    trigger,
    getValues,
    setFocus,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      role: 'USER',
      email: '',
      password: '',
      passwordConfirm: '',
      name: '',
      phone: '',
      zipcode: '',
      address: '',
      addressDetail: '',
      farmName: '',
      activityArea: '',
    },
  })

  const role = watch('role')
  const email = watch('email')
  const checked = emailCheck?.email === email ? emailCheck : null

  /** 중복 확인. 사용할 수 있으면 true */
  const runEmailCheck = async () => {
    if (!(await trigger('email'))) return false
    const current = getValues('email')
    setCheckingEmail(true)
    try {
      const available = await checkEmail(current)
      setEmailCheck({ email: current, available })
      if (available) clearErrors('email')
      else setError('email', { message: 'このメールアドレスはすでに登録されています' })
      return available
    } catch (e) {
      setError('email', { message: errorMessage(e) })
      return false
    } finally {
      setCheckingEmail(false)
    }
  }

  const runAddressSearch = async () => {
    if (!(await trigger('zipcode'))) return
    setSearchingAddress(true)
    try {
      const { prefecture, city, town } = await searchAddress(digits(getValues('zipcode')))
      setValue('address', `${prefecture}${city}${town}`, { shouldValidate: true })
      setFocus('addressDetail')
    } catch (e) {
      setError('zipcode', { message: errorMessage(e, '住所を検索できませんでした') })
    } finally {
      setSearchingAddress(false)
    }
  }

  const onSubmit = async (v: FormValues) => {
    setServerError(null)
    // 중복 확인을 안 눌렀거나 이메일을 고쳤으면 여기서 확인한다
    if (!checked?.available && !(await runEmailCheck())) return

    try {
      await signup({
        role: v.role,
        email: v.email,
        password: v.password,
        name: v.name,
        phone: v.phone,
        zipcode: digits(v.zipcode),
        address: v.address,
        addressDetail: v.addressDetail,
        ...(v.role === 'SELLER' && { farmName: v.farmName, activityArea: v.activityArea }),
      })
      const query = redirect ? `?redirect=${encodeURIComponent(redirect)}` : ''
      navigate(`/login${query}`, { replace: true, state: { registeredEmail: v.email } })
    } catch (e) {
      if (axios.isAxiosError(e) && e.response?.status === 409) {
        setError('email', { message: errorMessage(e) })
        setFocus('email')
      } else {
        setServerError(errorMessage(e, '登録できませんでした。もう一度お試しください。'))
      }
    }
  }

  return (
    <div className="mx-auto max-w-xl">
      <div className="mb-6 flex items-center gap-2">
        <Link
          to={redirect ? `/login?redirect=${encodeURIComponent(redirect)}` : '/login'}
          aria-label="戻る"
          className="-ml-2 p-2 md:hidden"
        >
          <ChevronLeft className="size-5" />
        </Link>
        <div>
          <h1 className="text-lg font-extrabold md:text-2xl">新規会員登録</h1>
          <p className="mt-1 hidden text-xs text-ink-soft md:block">必要な情報を入力してください。</p>
        </div>
      </div>

      <form
        onSubmit={handleSubmit(onSubmit)}
        noValidate
        className="space-y-5 md:rounded-3xl md:border md:border-line md:bg-white md:p-10"
      >
        <fieldset>
          <legend className="mb-1.5 text-xs font-bold">会員タイプ</legend>
          <div className="grid grid-cols-2 gap-2">
            {MEMBER_TYPES.map(({ value, label }) => (
              <button
                key={value}
                type="button"
                aria-pressed={role === value}
                onClick={() => setValue('role', value)}
                className={`h-11 rounded-2xl border text-sm font-bold transition-colors ${
                  role === value ? 'border-brown bg-leaf text-leaf-dark' : 'border-line bg-white text-ink-soft'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </fieldset>

        <Field label="メールアドレス" error={errors.email?.message}>
          <div className="flex gap-2">
            <Input type="email" autoComplete="email" placeholder="email@example.com" {...register('email')} />
            <SideButton onClick={runEmailCheck} disabled={checkingEmail}>
              {checkingEmail ? '確認中…' : '重複チェック'}
            </SideButton>
          </div>
          {checked?.available && !errors.email && (
            <span className="block text-xs text-leaf-dark">このメールアドレスは使用できます</span>
          )}
        </Field>

        <div className="grid gap-5 md:grid-cols-2">
          <Field label="パスワード" error={errors.password?.message}>
            <Input
              type="password"
              autoComplete="new-password"
              placeholder="8文字以上・英字と数字を含む"
              {...register('password')}
            />
          </Field>
          <Field label="パスワード（確認）" error={errors.passwordConfirm?.message}>
            <Input
              type="password"
              autoComplete="new-password"
              placeholder="もう一度入力"
              {...register('passwordConfirm')}
            />
          </Field>
          <Field label="お名前" error={errors.name?.message}>
            <Input autoComplete="name" placeholder="山田 太郎" {...register('name')} />
          </Field>
          <Field label="電話番号" error={errors.phone?.message}>
            <Input type="tel" autoComplete="tel" placeholder="090-0000-0000" {...register('phone')} />
          </Field>
        </div>

        <Field label="郵便番号" error={errors.zipcode?.message}>
          <div className="flex gap-2">
            <Input inputMode="numeric" autoComplete="postal-code" placeholder="000-0000" {...register('zipcode')} />
            <SideButton onClick={runAddressSearch} disabled={searchingAddress}>
              {searchingAddress ? '検索中…' : '住所検索'}
            </SideButton>
          </div>
        </Field>

        <div className="grid gap-5 md:grid-cols-2">
          <Field label="住所（都道府県・市区町村）" error={errors.address?.message}>
            <Input autoComplete="address-level2" placeholder="東京都〇〇区" {...register('address')} />
          </Field>
          <Field label="番地・建物名" error={errors.addressDetail?.message}>
            <Input autoComplete="address-line2" placeholder="1-2-3 〇〇マンション 101" {...register('addressDetail')} />
          </Field>
        </div>

        {role === 'SELLER' && (
          <section className="space-y-4 rounded-2xl bg-beige p-5">
            <p className="text-xs font-bold">
              出品者情報 <span className="font-normal text-ink-soft">（出品者を選んだ場合）</span>
            </p>
            <Field label="農園・畑の名前" error={errors.farmName?.message}>
              <Input placeholder="例：〇〇農園" {...register('farmName')} />
            </Field>
            <Field label="活動エリア" error={errors.activityArea?.message}>
              <Input placeholder="例：千葉県〇〇市" {...register('activityArea')} />
            </Field>
          </section>
        )}

        {serverError && <p className="rounded-xl bg-sale-soft px-4 py-2.5 text-xs text-sale">{serverError}</p>}

        <Button type="submit" disabled={isSubmitting} className="w-full">
          {isSubmitting ? '登録中…' : '登録する'}
        </Button>
      </form>
    </div>
  )
}
