/**
 * 임시 테스트 계정 (목업 전용 테스트 값).
 * 로그인 화면 하단에 개발 모드 + 목업일 때만 보인다. 실제 백엔드에 붙이면 이 파일과 안내를 지운다.
 */
export const TEST_ACCOUNT = {
  email: 'test@example.com',
  password: 'vegecari1',
  name: 'テスト 一郎',
  roleLabel: '購入者',
} as const

/** 로그인 하단 안내를 보여 줄지: 개발 서버 + MSW 목업일 때만 (운영 빌드에서는 코드째 빠진다) */
export const SHOW_TEST_ACCOUNT = import.meta.env.DEV && import.meta.env.VITE_USE_MOCK === 'true'
