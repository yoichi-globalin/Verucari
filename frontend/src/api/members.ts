import { api } from './client'
import type { AddressResult, EmailCheckResponse, SignupRequest } from './types'

/** 이메일은 개인정보라 URL 쿼리가 아닌 본문으로 보낸다. */
export async function checkEmail(email: string) {
  const { data } = await api.post<EmailCheckResponse>('/members/email-check', { email })
  return data.available
}

export async function signup(request: SignupRequest) {
  await api.post('/members', request)
}

/** 우편번호(하이픈 없는 7자리) → 주소. 백엔드가 zipcloud 등 외부 API를 대신 호출한다. */
export async function searchAddress(zipcode: string) {
  const { data } = await api.get<AddressResult>('/addresses', { params: { zipcode } })
  return data
}

/** 회원 탈퇴. 성공하면 서버가 refresh 쿠키도 지운다. */
export async function withdraw() {
  await api.delete('/members/me')
}
