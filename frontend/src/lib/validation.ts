import { z } from 'zod'

/** 숫자만 남긴다 (090-1234-5678 → 09012345678) */
export const digits = (s: string) => s.replace(/[^0-9]/g, '')

/** 회원가입·주문서 공통 입력 규칙 */
export const nameField = z.string().trim().min(1, 'お名前を入力してください').max(30, '30文字以内で入力してください')

export const phoneField = z
  .string()
  .trim()
  .refine((s) => /^0[0-9]{9,10}$/.test(digits(s)), '電話番号の形式で入力してください（例：090-0000-0000）')

export const zipcodeField = z
  .string()
  .trim()
  .refine((s) => /^[0-9]{3}-?[0-9]{4}$/.test(s), '郵便番号は7桁で入力してください（例：100-0001）')

export const addressField = z.string().trim().min(1, '住所を入力してください')
export const addressDetailField = z.string().trim().min(1, '番地・建物名を入力してください')

/** 1000001 → 100-0001 */
export const formatZipcode = (zip: string) => {
  const d = digits(zip)
  return d.length === 7 ? `${d.slice(0, 3)}-${d.slice(3)}` : zip
}
