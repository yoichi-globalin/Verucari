# 협업 규칙

작업을 시작하기 전에 한 번 읽어 주세요. 규칙을 바꾸고 싶으면 이 파일을 고치는 PR을 올려서 팀이 같이 정합니다.

## 한눈에 보기

```
이슈 만들기 → develop에서 브랜치 따기 → 작업 · 커밋 → develop으로 PR → 리뷰 1명 승인 + CI 통과 → Squash 머지
                                                                         ↓ (발표 · 배포 때)
                                                              develop → main PR → Merge commit + 태그
```

## 0. 처음 한 번 (clone 받은 뒤)

```bash
git clone https://github.com/yoichi-globalin/Verucari.git
cd Verucari
git config commit.template .gitmessage   # 커밋 템플릿 켜기 (각자 PC에서 한 번)
git switch develop

cd frontend
npm install                              # Prettier도 같이 설치됨
```

- **커밋 템플릿**: `git commit`(메시지 없이)을 하면 편집기에 형식 안내가 미리 채워집니다. `#` 줄은 메시지에 안 들어가요.
  VS Code 소스 제어 창에서 커밋할 때는 템플릿이 안 보이니 아래 2번 형식을 지켜 주세요.
- **VS Code**: 폴더를 열면 오른쪽 아래에 권장 확장(Prettier, Tailwind CSS) 설치 안내가 뜹니다. 설치하면 **저장할 때 자동 정리**돼요.
- 백엔드(Java)는 Prettier 대상이 아닙니다. IntelliJ 포맷 설정은 백엔드 팀이 정해서 여기에 추가해 주세요.

## 1. 브랜치

| 브랜치 | 용도 | 누가 · 어떻게 바꾸나 |
|---|---|---|
| `main` | 발표 · 배포용 안정 버전 | develop → main **PR로만**. 직접 push 금지 |
| `develop` | 다음 버전을 모으는 통합 브랜치 (**기본 브랜치**) | 작업 브랜치 → develop **PR로만**. 직접 push 금지 |
| `feature/…` 등 | 작업 하나 = 브랜치 하나 | 각자 자유롭게. 머지되면 삭제 |

**작업 브랜치 이름**: `종류/이슈번호-짧은-설명` (영어 소문자 · 하이픈)

| 종류 | 언제 | 예 |
|---|---|---|
| `feature/` | 새 기능 | `feature/12-cart-api` |
| `fix/` | 버그 수정 | `fix/31-order-total-shipping` |
| `refactor/` | 동작 그대로 구조만 개선 | `refactor/40-order-service` |
| `docs/` | 문서만 | `docs/8-api-contract` |
| `chore/` | 설정 · 빌드 · 의존성 | `chore/3-ci-setup` |
| `hotfix/` | main에서 급히 고칠 때 (main에서 따고 main · develop 둘 다 PR) | `hotfix/55-login-500` |

```bash
git switch develop
git pull
git switch -c feature/12-cart-api
```

- 브랜치는 **작게**. 하루~이틀 안에 PR을 올릴 수 있는 크기로 나눕니다.
- 오래 작업하면 develop을 자주 받아 옵니다: `git pull origin develop` (충돌은 작을 때 풀기).

## 2. 커밋 메시지

```
종류(범위): 무엇을 했는지 (한국어, 50자 안쪽, 마침표 없음)

필요하면 한 줄 띄우고 왜 · 어떻게를 적는다.
```

| 종류 | 뜻 |
|---|---|
| `feat` | 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 동작 변화 없는 코드 개선 |
| `style` | 포맷 · 세미콜론 등 (동작 · 화면 디자인 변화 없음) |
| `test` | 테스트 추가 · 수정 |
| `docs` | 문서 |
| `chore` | 설정 · 빌드 · 의존성 · 기타 |

**범위**: `fe`(프론트), `be`(백엔드), 둘 다면 생략

```
feat(be): 장바구니 수량 변경 API 추가
fix(fe): 주문서 송료가 두 번 더해지는 문제 수정
docs: 주문 API 응답에 rescuedGram 추가
```

- 한 커밋 = 한 가지 일. "이것저것 수정"은 나눕니다.
- 커밋 전에 빌드가 되는지 확인합니다. (프론트 `npm run build`, 백엔드 `./gradlew build`)
- 프론트는 **Prettier로 정리된 상태**로 커밋합니다. 저장할 때 자동 정리가 안 되면 `npm run format`.
  CI가 `npm run format:check`로 확인해서, 정리 안 된 파일이 있으면 PR이 실패합니다.
- 포맷만 바꾸는 커밋은 `style`로 따로 나눕니다. 기능 변경과 섞으면 리뷰할 때 진짜 변경이 안 보여요.

## 3. Pull Request

**PR 제목**은 커밋 메시지 형식과 같게 씁니다. Squash 머지하면 PR 제목이 develop의 커밋 메시지가 됩니다.

```
feat(be): 장바구니 API (조회 · 담기 · 수량 변경 · 삭제)
```

**올리기 전에**
- [ ] 대상(base)이 `develop`인지 확인 (main 아님)
- [ ] 본문에 `Closes #12` (머지되면 이슈가 자동으로 닫힘)
- [ ] 빌드 · 테스트 통과
- [ ] 프론트 화면 변경이면 스크린샷 (PC · 모바일)
- [ ] **API 요청 · 응답을 바꿨으면** `frontend/README.md` 계약도 같이 고치고 `API 계약` 라벨

**크기**: 변경 300줄 안쪽을 목표로. 크면 리뷰가 늦고 대충 보게 됩니다.

**머지 방식**

| 방향 | 방식 | 이유 |
|---|---|---|
| 작업 브랜치 → develop | **Squash and merge** | 작업 중 자잘한 커밋을 하나로. develop 기록이 기능 단위로 깔끔해진다 |
| develop → main | **Create a merge commit** | 어느 시점의 develop이 배포됐는지 남긴다. 머지 후 태그 `v0.1.0` 등 |

- 머지는 **PR을 올린 사람**이 승인 후에 직접 합니다.
- 머지한 작업 브랜치는 삭제합니다. (저장소 설정에서 자동 삭제)

## 4. 코드 리뷰

- 모든 PR은 **1명 이상 승인**이 필요합니다. 프론트 · 백엔드 계약이 걸린 PR은 상대편 1명이 꼭 봅니다.
- 리뷰 요청을 받으면 **하루(24시간) 안에** 봐 주세요. 늦어지면 메신저로 한마디.
- 코멘트 앞에 무게를 붙이면 오해가 줄어요.

| 표시 | 뜻 |
|---|---|
| `[필수]` | 고쳐야 머지 가능 (버그, 보안, 계약 위반) |
| `[제안]` | 이렇게 하면 더 좋을 것 같음. 작성자가 판단 |
| `[질문]` | 이해가 안 돼서 묻는 것 |
| `[칭찬]` | 좋은 코드는 좋다고 말하기 |

- 코드에 대해 말하고 사람에 대해 말하지 않습니다. "왜 이렇게 했어요?"보다 "여기서 null이 오면 어떻게 되나요?"

## 5. 이슈

- 작업은 **이슈부터**. 템플릿(기능 · 버그 · 작업)을 골라 만듭니다.
- 이슈 하나 = PR 하나가 기본. 크면 체크리스트로 쪼개거나 이슈를 나눕니다.
- 담당자(Assignees)와 라벨을 붙이고, 해당 주차 마일스톤에 넣습니다.

**라벨**

| 분류 | 라벨 |
|---|---|
| 영역 | `FE`, `BE`, `infra`, `docs` |
| 종류 | `feature`, `bug`, `refactor`, `chore` |
| 특별 | `API 계약` (프론트 · 백 둘 다 영향), `긴급`, `논의 필요` |

**마일스톤**: 주차별 (`1주차` ~ `7주차`, 마감 2027-01-26)

## 6. 비밀 값 · 올리면 안 되는 것

- 비밀번호, JWT 비밀 키, AWS 키, DB 접속 정보는 **절대 커밋하지 않습니다.**
  - 백엔드: `application-local.yml`, `application-secret.yml` (`.gitignore` 처리됨)
  - CI · 배포: GitHub **Settings → Secrets and variables → Actions**
- 실수로 올렸다면 **바로 팀에 알리고 키를 새로 발급**합니다. 커밋을 지워도 기록에 남아 있어서 키 교체가 먼저입니다.
- `node_modules/`, `dist/`, `build/`, IDE 설정(`.idea/`)은 올리지 않습니다.

## 7. 자주 쓰는 명령

```bash
# 작업 시작
git switch develop && git pull
git switch -c feature/12-cart-api

# 작업 중
git add -p                      # 바뀐 부분을 보면서 골라 담기
git commit -m "feat(be): 장바구니 조회 API 추가"
git pull origin develop         # develop 최신 내용 받아 오기

# PR 올리기
git push -u origin feature/12-cart-api   # 그다음 GitHub에서 Compare & pull request

# 머지 후 정리
git switch develop && git pull
git branch -d feature/12-cart-api
```
