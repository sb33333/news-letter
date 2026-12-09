# DevLetter 디렉터리 구조

DevLetter 저장소의 문서 및 소스 디렉터리 구조를 정의한다. 각 문서는 소프트웨어 개발 생명주기(SDLC) 단계별 디렉터리에 배치하며, 한 문서는 한 단계에만 속한다.

```
DevLetter/
├── README.md
├── docs/
│   ├── 01-planning/
│   │   ├── project-overview.md
│   │   ├── project-scope.md
│   │   └── directory-structure.md
│   │
│   ├── 02-requirements/
│   │   └── requirements-specification.md
│   │
│   ├── 03-analysis-design/
│   │   ├── actor-definition.md
│   │   ├── use-case-list.md
│   │   ├── use-case-specification.md
│   │   ├── deferred-features-use-case.md
│   │   └── requirements_compare.md
│   │
│   ├── 04-implementation/
│   ├── 05-testing/
│   └── 06-deployment/
└── src/
```

## 디렉터리 설명

| 경로 | 설명 |
|---|---|
| `README.md` | 저장소 소개, 문서 목록, 빌드·실행 방법을 안내하는 진입 문서 |
| `docs/01-planning/` | 프로젝트 개요, 목표 및 범위, 구조·규칙 등 기획 단계 산출물 |
| `docs/02-requirements/` | 기능·비기능 요구사항 정의서 |
| `docs/03-analysis-design/` | 액터 정의서, 유스케이스 목록, 상세 유스케이스 명세, MVP 제외 기능 유스케이스, 문서 불일치 검토 매트릭스, 도메인·데이터 모델 등 분석 및 설계 산출물 |
| `docs/04-implementation/` | 구현 단계 산출물(아키텍처, API 명세, 기술 결정 기록 등) |
| `docs/05-testing/` | 테스트 계획, 테스트 케이스, 테스트 결과 |
| `docs/06-deployment/` | 배포·운영 문서 |
| `src/` | 애플리케이션 소스 코드 |

## 적용 규칙

1. 문서 파일은 `docs/{단계 번호-단계명}/` 아래에 둔다. 문서를 `docs/` 바로 아래에 두지 않는다.
2. 문서 파일명은 소문자 케베브 케이스(`kebab-case`)와 `.md` 확장자를 사용한다. 예: `project-overview.md`, `actor-definition.md`
3. 다음 단계 디렉터리(`docs/04-implementation/`, `docs/05-testing/`, `docs/06-deployment/`)와 `src/`처럼 아직 산출물이 없는 디렉터리는 Git이 빈 디렉터리를 추적하지 않으므로 `.gitkeep` 파일을 두어 구조를 유지한다. 해당 디렉터리에 실제 산출물을 추가할 때 `.gitkeep`은 제거해도 된다.
4. 문서 내에서 다른 문서를 참조할 때는 저장소 루트 기준 상대 경로를 사용한다. 예: `docs/02-requirements/requirements-specification.md`
5. 단계 번호(`01` ~ `06`)는 순서를 나타내며, 새 단계를 추가할 때는 마지막 번호 뒤에 이어 붙인다.
