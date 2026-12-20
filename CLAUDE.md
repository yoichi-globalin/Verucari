# 베지카리 (ベジカリ / Vegecari)

규격외(規格外) 채소를 파는 마켓. 7주 팀 포트폴리오 프로젝트 (2026-12-08 ~ 2027-01-26).

## 역할과 언어

- 사용자: **Spring Boot 백엔드** 담당. Claude: **프론트엔드 전부** 담당.
- 대화는 **한국어**로. 화면에 보이는 글자(UI)는 **일본어**.
- 사용자는 백엔드 개발자라 React 설명은 쉬운 말 + Spring 비유로, 짧게.

## 문서

- `docs/ヨイチ＿vegecari_분석서_수정본.docx` — 요구사항 · 권한표 · ERD · API 초안
  - Read로 안 열리면 PowerShell .NET zip으로 `word/document.xml`을 꺼내 읽는다.
- `docs/ヨイチ＿vegecari＿화면설계.pdf` — 14개 화면, 모바일 390px + PC 1280px
  - Read에 `pages` 없이 넘기면 읽힌다.
- `frontend/README.md` — 화면 ↔ 경로표, **백엔드와 맞출 API 계약 전부**, 미정 항목

## 프론트 구조 (`frontend/`)

React 19 + TypeScript + Vite, React Router, TanStack Query, Zustand, Tailwind v4(`src/index.css`의 `@theme` 색), React Hook Form + Zod, axios, MSW(목업), lucide-react.

| 폴더 | 내용 |
|---|---|
| `src/api/types.ts` | 백엔드 DTO와 맞출 타입 (계약의 기준) |
| `src/api/*.ts` | 서버 요청 함수. 모든 주소는 `/api/v1` |
| `src/mocks/` | MSW 가짜 서버 (`data.ts` 데이터, `handlers.ts` API) |
| `src/lib/` | 여러 화면이 같이 쓰는 계산 · 변환 · 검사 규칙 |
| `src/components/` | 화면 조각 (`ui.tsx`의 Button · Field 등, 레이아웃, 마이페이지) |
| `src/pages/` | 화면 하나씩 |
| `src/router.tsx` | 주소 ↔ 화면, `RequireAuth`로 로그인 · 권한 |

- 인증: access 토큰은 메모리, refresh 토큰은 HttpOnly 쿠키. 401이면 `/auth/reissue` 한 번 후 재시도.
- 반응형: 모바일(~767) / 패드 md(768~1023, 헤더 메뉴 아이콘만, 표 대신 카드) / PC lg(1024~).
- 날짜는 JST 기준 (`lib/date.ts`). 수확일은 `YYYY-MM-DD`, 주문일 등은 ISO 8601.

## 실행

```
cd frontend
npm install
npm run dev        # PowerShell에서 막히면 npm.cmd run dev
```

- `frontend/.env.development`의 `VITE_USE_MOCK=true`면 목업, `false`면 vite 프록시로 `localhost:8080` 백엔드.
- 목업 계정 (목업 전용 테스트 값, 비밀번호는 `src/mocks/data.ts`): `buyer@` · `seller@` · `admin@` · `test@example.com`.
  로그인 화면 하단 「テスト用アカウント」(개발 서버 + 목업일 때만)에서 바로 입력할 수 있다.
- 목업 주문 · 장바구니 · 세션은 localStorage(`vegecari-mock-*`)에 남고, 상품 · 리뷰 · 회원은 새로고침하면 처음으로 돌아간다.
- 확인: `npx tsc -b` → `npm run build` → 브라우저(PC · 768 · 모바일).
  oxlint는 원래 PC에서 Windows 응용 프로그램 제어에 막혀 있었다 (우회하지 않는다).

## 진행 상황

- 완료: 화면 01~13 전부 (로그인 · 가입, 메인 · 목록, 상세, 장바구니, 주문서 · 완료, 마이페이지 · 주문 내역, 리뷰 작성, 출품 · 수정, 출품자 메뉴), 패드 크기 반응형.
- 화면 설계 대기 (「画面設計待ち」 자리만): `/mypage/reviews`, `/mypage/profile`, `/mypage/password`.
- 다음: 백엔드 엔티티 · DTO가 확정되면 `README.md` 계약과 비교 → `types.ts` · `api/` · `mocks/` · 화면을 맞추고, 목업을 끄고 실제 서버와 연동.

## Git 규칙 (자세히는 CONTRIBUTING.md)

- 팀 3~5명, 한 저장소(frontend/ · backend/ · docs/). 기본 브랜치 `develop`, 배포용 `main`.
- 작업은 `develop`에서 `feature/이슈번호-설명` 등으로 브랜치를 따서 하고, develop으로 PR (Squash 머지). main · develop에 직접 커밋하지 않는다.
- 커밋 · PR 제목: `종류(범위): 한국어 설명` — 종류 feat/fix/refactor/style/test/docs/chore, 범위 fe/be.
- API 요청 · 응답을 바꾸면 `frontend/README.md` 계약도 같은 PR에서 고친다.
- 프론트 코드는 Prettier(`frontend/.prettierrc.json`: 세미콜론 없음, 작은따옴표, 120자, Tailwind 클래스 정렬)로 정리한다.
  수정 후 `npm run format` → `npx tsc -b` → `npm run build`. CI도 `format:check`를 돌린다.
- 커밋 템플릿: `.gitmessage` (`git config commit.template .gitmessage`).

## 백엔드와 정해야 할 것 (README에 자세히)

- ERD · DTO 정리본: `docs/vegecari-erd-dto.drawio` (+ `vegecari-erd.png`, `vegecari-erd-dto.pdf`). **DTO 이름은 백엔드 설계가 기준**이고, 프론트(`types.ts` 등)는 나중에 화면마다 맞춘다.
- 결정 (2026-12-18): 여러 농가 상품을 한 번에 주문하면 **농가별로 주문을 나눠 저장** (`orders.seller_id`). 배송 상태 · 취소 · 송료는 주문(농가) 단위, 리뷰는 상품(`order_item`) 단위. 부분 취소는 나중에.
- 분석서의 기준 시세 · `GET /products/price-guide`는 화면 설계에 없어서 안 넣음. 가격은 `basePrice` + 자동 할인(임시 규칙: 수확 2일 후 -10%, 3일 후 -20%).
- 분석서에 없어서 새로 필요한 API: `GET /seller/products`, `GET /seller/summary`, `PATCH /products/{id}/status`.
- 상품 설명 「ひとこと」(`description`)는 화면 설계에 없지만 추가함.
