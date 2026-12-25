# DevLetter

- 문서 단계: 공통
- 문서 상태: 작성 완료
- 기준일: 2026-12-26
- 최근 변경: 2026-12-26 API 명세 초안 문서(`docs/03-design/api-specification-draft.md`)를 문서 목록에 추가하고 API 명세서 상태 표기를 `작성 중`으로 갱신

개발자 및 IT 종사자를 위한 IT 뉴스 큐레이션 서비스입니다. RSS로 수집한 IT 뉴스를 주제별로 제공하고, 회원에게 뉴스레터와 스크랩 기능을 제공합니다. 댓글 등 커뮤니티 기능은 MVP 이후 확장 대상입니다.

## 문서

| 디렉터리 | 내용 |
|---|---|
| [`docs/01-planning/`](docs/01-planning/) | [프로젝트 개요](docs/01-planning/project-overview.md), [목표 및 범위](docs/01-planning/project-scope.md), [디렉터리 구조](docs/01-planning/directory-structure.md) |
| [`docs/02-analysis/`](docs/02-analysis/) | [요구사항 정의서](docs/02-analysis/requirements-specification.md), [액터 정의서](docs/02-analysis/actor-definition.md), [유스케이스 목록서](docs/02-analysis/use-case-list.md), [유스케이스 상세 명세서](docs/02-analysis/use-case-specification.md), [MVP 제외 기능 유스케이스](docs/02-analysis/deferred-features-use-case.md), [문서 불일치 검토 매트릭스](docs/02-analysis/requirements-comparison.md) |
| [`docs/03-design/`](docs/03-design/) | [아키텍처](docs/03-design/architecture.md) (작성 중), [데이터베이스 설계서](docs/03-design/database-design.md) (작성 중), [API 명세서](docs/03-design/api-specification.md) (작성 중), [API 명세서 초안](docs/03-design/api-specification-draft.md) (초안), [클래스 설계서](docs/03-design/class-design.md) (작성 예정) |
| [`docs/04-implementation/`](docs/04-implementation/) | 구현 단계 산출물 (예정) |
| [`docs/05-testing/`](docs/05-testing/) | 테스트 산출물 (예정) |
| [`docs/06-deployment/`](docs/06-deployment/) | 배포·운영 산출물 (작성 예정) |

문서 배치 규칙은 [디렉터리 구조](docs/01-planning/directory-structure.md)를 따릅니다. 문서 내용을 수정할 때는 `docs` 브랜치를 만들어 PR로 올립니다([`docs/AGENTS.md`](docs/AGENTS.md)).

## 저장소 작업 지침

[`AGENTS.md`](AGENTS.md) — 이 저장소에서 작업하는 AI 도구가 따를 역할·답변 원칙·학습 지원 지침입니다.

## 소스 코드

`src/` — 애플리케이션 소스 코드 (Java / Spring Boot, 예정)

## 개발 방법

- 개발 방법론: Agile 기반 반복적 개발
- 기술 스택: Java, Spring Boot, Spring Security, JPA, Docker, GitHub Actions (세부 버전은 설계 단계에서 확정)
