# GitHub 저장소 설정 체크리스트

저장소를 만든 사람(관리자)이 GitHub 웹에서 한 번 해 두는 설정입니다. 규칙 자체는 [CONTRIBUTING.md](../CONTRIBUTING.md)에 있습니다.

## 0. 먼저 알아 둘 것: 공개 저장소

포트폴리오용 **공개(public) 저장소**로 운영합니다.

- 공개 저장소는 무료 플랜에서도 브랜치 보호(Rulesets) · Secret scanning이 동작합니다.
- 코드 · 커밋 기록 · 이슈 · PR이 **누구에게나 보입니다.** 한 번 push한 내용은 지워도 기록이나 남의 fork에 남을 수 있어요.
  - 비밀 값(비밀번호 · 키), 개인 연락처, 팀원 실명이 들어가지 않았는지 push 전에 확인
  - 커밋 이메일은 GitHub noreply 주소로 (Settings → Emails → **Keep my email addresses private** 체크,
    그리고 **Block command line pushes that expose my email** 체크)

## 1. 저장소 만들기 · 첫 push

- [ ] New repository → 이름 `Verucari` (조직 `yoichi-globalin`) → **Public** → README · .gitignore · license **체크 안 함**
- [ ] 로컬에서 원격 연결 후 main과 develop 둘 다 push

```bash
git remote add origin https://github.com/yoichi-globalin/Verucari.git
git push -u origin main
git push -u origin develop
```

## 2. 팀원 초대

- [ ] **Settings → Collaborators** (조직이면 Teams) → 팀원 초대, 권한 **Write**
  - 관리자(Admin)는 1~2명만. Admin은 보호 규칙을 우회할 수 있다.

## 3. 기본 브랜치 · 머지 방식

- [ ] **Settings → General → Default branch** → `develop`으로 변경 (PR이 자동으로 develop을 향함)
- [ ] **Settings → General → Pull Requests**
  - [x] Allow merge commits (develop → main용)
  - [x] Allow squash merging → 기본 메시지: **Pull request title**
  - [ ] Allow rebase merging → **끄기** (방식을 둘로 고정)
  - [x] Always suggest updating pull request branches
  - [x] **Automatically delete head branches** (머지 후 작업 브랜치 자동 삭제)

## 4. 브랜치 보호 (Rulesets)

**Settings → Rules → Rulesets → New branch ruleset** 을 두 개 만든다.

| 항목 | `main` | `develop` |
|---|---|---|
| Enforcement status | Active | Active |
| Target branches | `main` | `develop` |
| Restrict deletions | ✅ | ✅ |
| Block force pushes | ✅ | ✅ |
| Require a pull request before merging | ✅ | ✅ |
| └ Required approvals | 1 | 1 |
| └ Dismiss stale approvals when new commits are pushed | ✅ | ✅ |
| └ Require conversation resolution before merging | ✅ | ✅ |
| └ Allowed merge methods | Merge | Squash |
| Require status checks to pass | ✅ `frontend`, `backend` | ✅ `frontend`, `backend` |

- status check 이름(`frontend`, `backend`)은 CI가 **한 번 돈 뒤에** 검색 목록에 나타난다. 첫 PR을 올린 다음 추가해도 된다.
- 바뀌지 않은 쪽 작업은 "Skipped"로 끝나는데, GitHub은 이를 통과로 본다. 프론트만 고친 PR이 백엔드 검사 때문에 막히지 않는다.

## 5. 라벨

**Issues → Labels** 에서 만든다. (기본 라벨 중 안 쓰는 것은 지워도 됨)

| 라벨 | 색 | 설명 |
|---|---|---|
| `FE` | `#1D76DB` | 프론트엔드 |
| `BE` | `#0E8A16` | 백엔드 |
| `infra` | `#5319E7` | 배포 · CI · 설정 |
| `docs` | `#C5DEF5` | 문서 |
| `feature` | `#A2EEEF` | 새 기능 |
| `bug` | `#D73A4A` | 버그 |
| `refactor` | `#FBCA04` | 동작 그대로 구조 개선 |
| `chore` | `#EDEDED` | 설정 · 의존성 · 기타 |
| `API 계약` | `#B60205` | 프론트 · 백 둘 다 영향 (상대편 리뷰 필수) |
| `긴급` | `#E11D21` | 바로 처리 |
| `논의 필요` | `#F9D0C4` | 결정이 필요함 |

이슈 템플릿이 `feature` · `bug` · `chore` 라벨을 자동으로 붙이니 이 셋은 꼭 만든다.

## 6. 마일스톤 (주차별)

**Issues → Milestones → New milestone**

| 마일스톤 | 기간 | 마감일 |
|---|---|---|
| 1주차 | 12/08 ~ 12/14 | 2026-12-14 |
| 2주차 | 12/15 ~ 12/21 | 2026-12-21 |
| 3주차 | 12/22 ~ 12/28 | 2026-12-28 |
| 4주차 | 12/29 ~ 01/04 | 2027-01-04 |
| 5주차 | 01/05 ~ 01/11 | 2027-01-11 |
| 6주차 | 01/12 ~ 01/18 | 2027-01-18 |
| 7주차 | 01/19 ~ 01/26 | 2027-01-26 |

## 7. 선택

- [ ] **Projects** (보드): Todo / In Progress / In Review / Done 칸으로 이슈 진행 상황 보기
- [ ] **Settings → Code security → Secret scanning / Push protection** 켜기 (키가 들어간 push를 막아 줌. 공개 저장소는 무료)
- [ ] `.github/CODEOWNERS`: 폴더별 자동 리뷰어 지정. 팀원 GitHub 아이디가 정해지면 추가

```
# 예시 (아이디는 실제 값으로)
/frontend/  @프론트담당
/backend/   @백엔드담당1 @백엔드담당2
/docs/      @팀장
```
