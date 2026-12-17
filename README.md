# 베지카리 (ベジカリ / Vegecari)

> 見た目はちがっても、鮮度はそのまま。

규격외(規格外) 채소를 농가에서 직접 사고파는 마켓. 7주 팀 포트폴리오 프로젝트 (2026-12-08 ~ 2027-01-26).

## 저장소 구조

```
Verucari/
├── frontend/        React + TypeScript + Vite (화면 · MSW 목업)
├── backend/         Spring Boot (REST API · JWT · JPA)
├── docs/            분석서 · 화면 설계서
├── .github/         이슈 · PR 템플릿, CI
├── CONTRIBUTING.md  브랜치 · 커밋 · PR · 리뷰 규칙  ← 작업 전에 꼭 읽기
└── CLAUDE.md        Claude Code가 읽는 프로젝트 메모
```

## 기술 스택

| 영역 | 기술 |
|---|---|
| 프론트엔드 | React 19, TypeScript, Vite, React Router, TanStack Query, Zustand, Tailwind CSS, React Hook Form + Zod, axios, MSW |
| 백엔드 | Spring Boot, Spring Security + JWT, Spring Data JPA, DB · 파일 저장소는 팀 확정 후 적기 (분석서 초안: S3 사진) |
| 협업 | GitHub (Issues · Pull Requests · Actions) |

## 실행

**프론트엔드**

```bash
cd frontend
npm install
npm run dev          # http://localhost:5173 (Windows PowerShell에서 막히면 npm.cmd run dev)
```

- `frontend/.env.development`의 `VITE_USE_MOCK=true`: 백엔드 없이 목업 API로 실행
- `VITE_USE_MOCK=false`: `/api` 요청을 `http://localhost:8080` 백엔드로 보낸다

**백엔드**: [backend/README.md](backend/README.md)

## 문서

| 문서 | 내용 |
|---|---|
| [docs/](docs/) | 분석서(요구사항 · 권한표 · ERD), 화면 설계서(14개 화면) |
| [frontend/README.md](frontend/README.md) | 화면 ↔ 경로, **프론트 · 백엔드 API 계약** |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 협업 규칙 |
