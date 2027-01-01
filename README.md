# DevLetter

- 문서 단계: 공통
- 문서 상태: 작성 완료
- 기준일: 2027-01-01
- 최근 변경: 2027-01-01 구현 단계 신규 문서(`docs/04-implementation/development-environment.md`, `project-setup-guide.md`)를 문서 목록에 반영

개발자 및 IT 종사자를 위한 IT 뉴스 큐레이션 서비스입니다. RSS로 수집한 IT 뉴스를 주제별로 제공하는 것을 MVP로 추진합니다.

## MVP 및 단계별 구현 범위

| 적용 단계 | 범위 |
|---|---|
| MVP | RSS 수집 기능(RSS 자동 수집), 뉴스 목록 조회 기능(공개 뉴스 목록·상세·필터, 뉴스 주제 목록·분류) |
| 1단계 | 회원 기능(관리자 인증·권한·관리자 관리 기능 포함) |
| 2단계 | 회원 스크랩 기능 |
| 3단계 | 뉴스레터 발송 기능 |
| 4단계 | 커뮤니티(댓글) 기능 |

- SC-01 (B) 확정: MVP에는 관리자 인증·권한 없이 내부/스케줄러 실행과 공개 조회만 두며, RSS 출처·뉴스 공개 상태는 DB 직접 입력으로 운영합니다. 관리자 인증·권한과 관리자 관리 기능(RSS 출처 관리, RSS 수집 주기 설정·수집 현황 조회, 뉴스 공개 상태 관리)은 1단계에서 구현합니다.
- SC-02 (A) 확정: 뉴스 주제 목록 조회·주제 분류·주제 필터를 MVP 뉴스 목록 조회에 포함합니다.
- MVP 운영 초기값(2026-12-28 PR #30 후속 코멘트 확정): RSS 수집 주기 초기값은 애플리케이션 기동 1시간 후 첫 수집·이후 24시간 주기이며, 수집한 뉴스의 공개 상태 기본값은 '공개'(`News.status = 1`)입니다.

단계별 상세 범위와 확정 사항은 [목표 및 범위](docs/01-planning/project-scope.md) 3장을 따른다.

## 문서

| 디렉터리 | 내용 |
|---|---|
| [`docs/01-planning/`](docs/01-planning/) | [프로젝트 개요](docs/01-planning/project-overview.md), [목표 및 범위](docs/01-planning/project-scope.md), [디렉터리 구조](docs/01-planning/directory-structure.md) |
| [`docs/02-analysis/`](docs/02-analysis/) | [요구사항 정의서](docs/02-analysis/requirements-specification.md), [액터 정의서](docs/02-analysis/actor-definition.md), [유스케이스 목록서](docs/02-analysis/use-case-list.md), [유스케이스 상세 명세서](docs/02-analysis/use-case-specification.md), [4단계(커뮤니티) 유스케이스](docs/02-analysis/deferred-features-use-case.md), [문서 불일치 검토 매트릭스](docs/02-analysis/requirements-comparison.md) |
| [`docs/03-design/`](docs/03-design/) | [아키텍처](docs/03-design/architecture.md) (작성 중), [데이터베이스 설계서](docs/03-design/database-design.md) (작성 중), [API 명세서](docs/03-design/api-specification.md) (작성 중), [클래스 설계서](docs/03-design/class-design.md) (작성 중) |
| [`docs/04-implementation/`](docs/04-implementation/) | [개발 환경 구성서](docs/04-implementation/development-environment.md) (작성 중), [프로젝트 설정 가이드](docs/04-implementation/project-setup-guide.md) (작성 예정) |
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
