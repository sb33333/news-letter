# DevLetter 디렉터리 구조

- 문서 단계: 기획
- 문서 상태: 작성 완료
- 기준일: 2027-01-01
- 최근 변경: 2027-01-01 구현 단계 신규 문서(`docs/04-implementation/development-environment.md`, `project-setup-guide.md`) 반영 — 디렉터리 트리·설명 갱신 및 `docs/04-implementation/.gitkeep` 제거

DevLetter 저장소의 문서 및 소스 디렉터리 구조를 정의한다. 각 문서는 소프트웨어 개발 생명주기(SDLC) 단계별 디렉터리에 배치하며, 한 문서는 한 단계에만 속한다.

```
DevLetter/
├── README.md
├── AGENTS.md
├── .gitignore
├── .agents/
│   └── skills/
│       └── docs-edit-delegation/
│           └── SKILL.md
├── docs/
│   ├── AGENTS.md
│   ├── 01-planning/
│   │   ├── project-overview.md
│   │   ├── project-scope.md
│   │   └── directory-structure.md
│   │
│   ├── 02-analysis/
│   │   ├── requirements-specification.md
│   │   ├── actor-definition.md
│   │   ├── use-case-list.md
│   │   ├── use-case-specification.md
│   │   ├── deferred-features-use-case.md
│   │   └── requirements-comparison.md
│   │
│   ├── 03-design/
│   │   ├── architecture.md
│   │   ├── database-design.md
│   │   ├── api-specification.md
│   │   └── class-design.md
│   │
│   ├── 04-implementation/
│   │   ├── development-environment.md
│   │   └── project-setup-guide.md
│   ├── 05-testing/
│   │   └── .gitkeep
│   └── 06-deployment/
│       └── .gitkeep
└── src/
    └── .gitkeep
```

## 디렉터리 설명

| 경로 | 설명 |
|---|---|
| `README.md` | 저장소 소개, 문서 목록, 빌드·실행 방법을 안내하는 진입 문서 |
| `AGENTS.md` | 이 저장소에서 작업하는 AI 도구가 따를 역할·답변 원칙·학습 지원 지침 |
| `docs/AGENTS.md` | `docs/` 문서 수정 지침 — `docs` 브랜치 PR 규칙, 문서 간 상충 시 HTML 보고서(`docs/reports`) 작성, 메타데이터(`기준일`·`최근 변경`) 갱신 규칙 |
| `.gitignore` | `docs/reports`(문서 간 상충 보고서) 등 원격 저장소에 관리하지 않는 로컬 산출물을 무시한다 |
| `.agents/skills/docs-edit-delegation/` | 저장소 문서 수정을 하위 에이전트에 위임하고 `docs/AGENTS.md` 기준으로 검토·보고하는 작업 지침(`SKILL.md`) |
| `docs/01-planning/` | 프로젝트 개요, 목표 및 범위, 구조·규칙 등 기획 단계 산출물 |
| `docs/02-analysis/` | 요구사항 정의서, 액터 정의서, 유스케이스 목록, 상세 유스케이스 명세, 4단계(커뮤니티) 유스케이스, 문서 불일치 검토 매트릭스 등 분석 단계 산출물 |
| `docs/03-design/` | 아키텍처, 데이터베이스 설계, API 명세, 클래스 설계 등 설계 단계 산출물 |
| `docs/04-implementation/` | 개발 환경 구성서, 프로젝트 설정 가이드 등 구현 단계 산출물 |
| `docs/05-testing/` | 테스트 계획, 테스트 케이스, 테스트 결과 |
| `docs/06-deployment/` | 배포·운영 문서 (작성 예정) |
| `src/` | 애플리케이션 소스 코드 |

## 적용 규칙

1. 문서 파일은 `docs/{단계 번호-단계명}/` 아래에 둔다. 문서를 `docs/` 바로 아래에 두지 않는다.
2. 문서 파일명은 소문자 케베브 케이스(`kebab-case`)와 `.md` 확장자를 사용한다. 예: `project-overview.md`, `actor-definition.md`, `requirements-comparison.md`
3. 산출물이 아직 없는 디렉터리(`docs/05-testing/`, `docs/06-deployment/`, `src/`)는 Git이 빈 디렉터리를 추적하지 않으므로 `.gitkeep` 파일을 두어 구조를 유지한다. 해당 디렉터리에 실제 산출물을 추가할 때 `.gitkeep`은 제거해도 된다.
4. 문서 내에서 다른 문서를 참조할 때는 저장소 루트 기준 상대 경로를 사용한다. 예: `docs/02-analysis/requirements-specification.md`
5. 단계 번호(`01` ~ `06`)는 순서를 나타내며, 새 단계를 추가할 때는 마지막 번호 뒤에 이어 붙인다.
6. 문서 내용을 수정할 때는 `docs` 브랜치를 만들어 PR로 올린다(`docs/AGENTS.md`).
