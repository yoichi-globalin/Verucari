# backend

Spring Boot REST API. 이 폴더에 Spring Initializr로 만든 프로젝트를 그대로 넣는다.

## 시작하기 (처음 한 번)

1. https://start.spring.io 에서 프로젝트 생성
   - Project: Gradle - Groovy (또는 팀이 정한 것), Language: Java, Java: 팀 공통 버전
   - Group: `com.vegecari`, Artifact: `backend`
   - Dependencies: Spring Web, Spring Data JPA, Spring Security, Validation, Lombok, 팀이 정한 DB 드라이버(MySQL 등)
2. 압축을 풀어 **이 폴더(`backend/`) 바로 아래**에 `build.gradle`, `src/`가 오도록 넣는다. (이 README는 유지)
3. `feature/이슈번호-backend-init` 브랜치에서 커밋 → develop으로 PR

## 설정 파일 규칙

| 파일 | 커밋 | 내용 |
|---|---|---|
| `src/main/resources/application.yml` | O | 공통 설정, 비밀 값은 `${ENV_NAME}` 자리표시만 |
| `src/main/resources/application-local.yml` | **X** | 각자 PC의 DB 비밀번호 등 (`.gitignore` 처리됨) |
| `src/main/resources/application-secret.yml` | **X** | JWT 비밀 키, AWS 키 (`.gitignore` 처리됨) |

비밀 값은 절대 커밋하지 않는다. 팀원끼리는 메신저 · 노션 비공개 페이지로 공유하고, CI · 배포에는 GitHub Secrets를 쓴다.

## 프론트와 맞출 것

- API 주소는 `/api/v1/...`, 응답 JSON은 camelCase.
- 요청 · 응답 모양은 [frontend/README.md](../frontend/README.md)의 API 계약과 `frontend/src/api/types.ts`를 기준으로 한다.
  계약을 바꾸면 같은 PR에서 README도 고치고 PR에 `API 계약` 라벨을 붙인다.
- refresh 토큰은 HttpOnly 쿠키 (`/auth/login`, `/auth/reissue`에서 Set-Cookie).
- 오류 응답은 `{ "code": "...", "message": "..." }` (message는 화면에 그대로 보여 줄 일본어).
