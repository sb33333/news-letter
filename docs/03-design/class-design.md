# DevLetter 클래스 설계서
(Class Design)

- 문서 단계: 설계
- 문서 상태: 작성 중
- 기준일: 2026-12-28
- 최근 변경: 2026-12-28 PR #30 후속 코멘트 반영 — MVP RSS 수집 주기 초기값(애플리케이션 기동 1시간 후 첫 수집·이후 24시간 주기)과 `News.status` 기본값 `1`(공개) 확정을 2.2·4.4.2절에 기록(클래스 설계 내용 변경 없음)
- 관련 문서: `docs/03-design/architecture.md`, `docs/03-design/database-design.md`, `docs/03-design/api-specification.md`, `docs/02-analysis/use-case-specification.md`

> 이하 내용은 초안이다. 초안에서 확정되지 않았거나 다른 문서와 맞지 않는 항목은 `[확인 필요]`로 표시하고 7장에 정리한다.

## 목차

1. [설계 개요](#1-설계-개요)
2. [패키지 구조 설계](#2-패키지-구조-설계)
3. [모듈별 클래스 설계](#3-모듈별-클래스-설계)
4. [클래스 관계 및 협력 구조](#4-클래스-관계-및-협력-구조)
5. [모듈 간 의존성 설계](#5-모듈-간-의존성-설계)
6. [설계 결정 사항](#6-설계-결정-사항)
7. [결정·확인 필요 사항](#7-결정확인-필요-사항)

## 1. 설계 개요

### 1.1 설계 목적

- 모듈러 모놀리스 아키텍처에 맞게 데이터 및 API 규약을 Java/Spring Boot 구조로 표현한다.
- 구현 단계에서 모듈 간 내부 클래스 직접 참조, 순환 참조, 트랜잭션 경계 혼선을 방지한다.

### 1.2 설계 범위

| 구분 | 범위 |
|---|---|
| MVP (RSS 자동 수집·뉴스 목록 조회) | Rss(RSS 자동 수집), News(`News` 뉴스 목록 조회), Topic 모듈의 핵심 컴포넌트와 경계 인터페이스 및 협력 흐름 (관리자 인증·권한과 관리자 관리 기능은 1단계) |
| 1단계 — 회원 기능 | User 도메인 모듈(회원·인증·관리자 인증·권한 포함)과 관리자 관리 기능(RSS 출처 관리·수집 주기 설정/현황 조회·`News` 공개 상태 관리·회원 현황 조회) |
| 2단계 — 회원 스크랩 기능 | News 도메인의 `Scrap` 관련 컴포넌트 |
| 3단계 — 뉴스레터 발송 기능 | NewsLetter 도메인 모듈 |
| 4단계 — 커뮤니티(댓글) 기능 | Community 도메인 — 패키지 및 공개 계약 수준만 예약(2026-12-28 편성, 이전 MVP 제외) |
| 횡단 관심사 | 인증·인가 필터, 예외 매핑, 스케줄러·잡 등 특정 도메인에 한정되지 않은 기술 계층 |

> 2026-12-28 범위 재정의로 클래스 설계는 기존 5개 도메인(User, Rss, NewsLetter, Topic, News) 초안을 보존하되, 적용 단계를 MVP → 1단계(User·관리자 기능) → 2단계(`Scrap`) → 3단계(NewsLetter) → 4단계(Community) 순으로 표시한다. SC-01 (B)·SC-02 (A) 확정(2026-12-28)에 따라 관리자 인증·권한·관리자 관리 기능은 1단계, `Topic`은 MVP로 표기했다(`docs/01-planning/project-scope.md` 3.3~3.4절).

- **관련 문서**: `docs/03-design/architecture.md` 2장(모듈 정의), `docs/01-planning/project-scope.md`

### 1.3 설계 기본 원칙

- **소유권 및 직접 참조 금지**: 각 모듈은 자기 데이터의 쓰기 책임을 가지며, 타 모듈의 `@Service` 구현체·`Repository`·JPA 엔티티를 직접 참조하지 않는다.
- **공개 인터페이스와 불변 DTO**: 모듈 간 협력은 공개 API/Facade와 불변 경계 DTO(`record`)를 통해 수행한다.
- **식별자(Snapshot ID) 참조 우선**: 크로스 모듈 JPA 연관관계와 FK를 피하고 식별자 값 스냅샷을 우선하며, 이력(`*Log`)도 비FK 스냅샷으로 둔다.
- **위임 기반 삭제**: DB `ON DELETE CASCADE`를 쓰지 않고, 회원 탈퇴 등 연쇄 정리는 소유 모듈의 공개 인터페이스로 위임한다.
- **단방향 의존**: 모듈 간 순환 참조를 금지하고, 다중 모듈 조립이 필요한 흐름은 기술/인프라 계층의 Job 등에서 조합한다.
- **관련 문서**: `docs/03-design/architecture.md` 모듈 설계 특이사항 1~8항, `docs/03-design/database-design.md` 1.2절

## 2. 패키지 구조 설계

### 2.1 최상위 패키지 구조

```
├── common
│   ├── config
│   ├── web
│   └── security
├── job
└── module
    ├── user
    │   ├── api
    │   ├── presentation
    │   └── internal
    ├── rss
    ├── news
    ├── newsletter
    ├── topic
    └── community
```

- `user` 외 도메인 모듈도 같은 `api`·`presentation`·`internal` 하위 패키지 구조를 따른다(3장 클래스 목록 기준, Community는 패키지 및 공개 계약 수준만 예약).

| 패키지 | 역할 |
|---|---|
| `common` | `config`(설정), `web`(웹 공통), `security`(인증·인가 등 보안 공통) |
| `job` | 스케줄러·배치 등 특정 도메인에 한정되지 않는 Job |
| `module` | 도메인 모듈(`user`, `rss`, `news`, `newsletter`, `topic`, `community`)의 상위 패키지 |
| `module.*.api` | 모듈 간 협력을 위한 공개 인터페이스(`*Facade`)와 경계 DTO |
| `module.*.presentation` | API 엔드포인트를 제공하는 Controller(HTTP 요청·응답 매핑) |
| `module.*.internal` | Service·Repository·도메인 엔티티 등 모듈 내부 구현(타 모듈에서 직접 참조 금지) |

### 2.2 비즈니스 모듈 구성과 역할

**공통 원칙**

- 각 모듈은 자기 데이터를 관리하며 다른 모듈의 데이터를 수정하지 않는다.
- 각 모듈은 다른 모듈과 협업을 위한 인터페이스를 갖는다.
- 타 모듈의 기능이 필요한 경우 인터페이스 호출을 사용해 위임 처리한다.

| 모듈 | 주요 소유 데이터 | 역할 | 적용 단계 |
|---|---|---|---|
| User | `User`, `Role`, `UserRole`, `LoginStatus`, `LoginLog`, `AuthCode` | 회원 정보의 생성·수정·삭제 및 역할 규칙을 담당한다. 회원 탈퇴 시 News·NewsLetter 모듈의 인터페이스를 사용해 연관 데이터 정리를 위임한다. | 1단계 — 회원 기능 (관리자 인증·권한 포함) |
| Rss | `RssResource`, `RssCollectingLog` | RSS 출처의 생성·수정·삭제 및 RSS 자원 수집을 담당한다. RSS 출처에서 뉴스 정보를 수집한 후 News 모듈에 저장을 위임한다. | MVP — RSS 자동 수집 / 1단계 — RSS 출처 관리·수집 주기/현황 |
| News | `News`, `Scrap` | 뉴스 기사 관리(저장·공개 상태 수정·조회) 및 회원별 뉴스 스크랩 관리 | MVP(`News` 뉴스 목록 조회) / 1단계(`News` 공개 상태 관리) / 2단계(`Scrap`) |
| NewsLetter | `Subscription`, `NewsLetterArchive`, `NewsLetterArchiveNews`, `NewsLetterLog` | 뉴스레터 회차, 발송 정보 | 3단계 — 뉴스레터 발송 기능 |
| Topic | `Topic` | 뉴스 주제 정보 | MVP — 뉴스 목록 조회·분류 |
| Community | `Comment` | 4단계로 편성 — 패키지 및 공개 계약 수준만 예약한다(2026-12-28, 이전 MVP 제외). | 4단계 — 커뮤니티(댓글) 기능 |

- 소유 데이터 명칭은 초안 표기를 `docs/03-design/architecture.md` 2장(모듈 정의)·`docs/03-design/database-design.md` 2장의 엔티티명에 맞췄고, 초안에 역할 설명이 없던 News·Community 모듈의 역할 문구는 `docs/03-design/architecture.md` 2장과 초안 1.2절을 기준으로 보완했다.
- 2026-12-28 PR #30 후속 코멘트 확정: MVP RSS 수집 스케줄러의 수집 주기 초기값은 애플리케이션 기동으로부터 1시간 후 첫 수집·이후 24시간 주기이고, 새로 수집한 뉴스의 `News.status` 기본값은 `1`(공개)이다.

## 3. 모듈별 클래스 설계

### 3.1 클래스 목록

**User 모듈** — 1단계(회원 기능)

| 클래스 | 설명 |
|---|---|
| `user.api.UserFacade` | 모듈 간 협력을 위한 외부 인터페이스 |
| `user.api.dto.*` | 경계용 불변 클래스 |
| `user.presentation.UserController` | API 엔드포인트를 위한 Controller, HTTP 요청·응답 매핑 |
| `user.internal.UserService` | 회원 가입, 회원 정보 수정 기능 |
| `user.internal.AuthenticationService` | 인증·인가 기능 |
| `user.internal.UserRepository` | 엔티티 영속성 관리 |
| `user.internal.RoleRepository` | 엔티티 영속성 관리 |
| `user.internal.AuthCodeRepository` | 엔티티 영속성 관리 |
| `user.internal.domain.*` | 엔티티 클래스 |

**Rss 모듈** — MVP(RSS 자동 수집) / 1단계(RSS 출처 관리·수집 주기/현황)

| 클래스 | 설명 |
|---|---|
| `rss.api.RssFacade` | 모듈 간 협력을 위한 외부 인터페이스 |
| `rss.presentation.RssController` | API 엔드포인트를 위한 Controller, HTTP 요청·응답 매핑 |
| `rss.internal.RssResourceService` | RSS 출처 관리(등록·수정·활성화·삭제) |
| `rss.internal.RssCollectingService` | RSS 뉴스 수집 및 수집 결과 기록 |

**News 모듈** — MVP(뉴스 목록 조회) / 1단계(뉴스 공개 상태 관리) / 2단계(`Scrap` 회원 스크랩 기능)

| 클래스 | 설명 |
|---|---|
| `news.api.NewsFacade` | 모듈 간 협력을 위한 외부 인터페이스 |
| `news.api.dto.RegisterNewsCommand` | 뉴스 정보 등록 요청 |
| `news.api.dto.RegisterNewsResult` | 뉴스 정보 등록 결과 |
| `news.api.dto.NewsletterArticleResult` | 뉴스레터 발송용 뉴스 기사 결과 |
| `news.presentation.NewsController` | API 엔드포인트를 위한 Controller, HTTP 요청·응답 매핑 |
| `news.internal.NewsService` | 뉴스·스크랩 관리 |
| `news.internal.NewsRepository` | 엔티티 영속성 관리 |
| `news.internal.ScrapRepository` | 엔티티 영속성 관리 |
| `news.internal.domain.News` | 뉴스 엔티티 |
| `news.internal.domain.Scrap` | 스크랩 엔티티 |
| `news.internal.domain.NewsStatus` | 뉴스 공개 상태 |

**NewsLetter 모듈** — 3단계(뉴스레터 발송 기능)

| 클래스 | 설명 |
|---|---|
| `newsletter.api.NewsletterFacade` | 모듈 간 협력을 위한 외부 인터페이스 |
| `newsletter.presentation.NewsletterController` | API 엔드포인트를 위한 Controller, HTTP 요청·응답 매핑 |
| `newsletter.internal.NewsletterSubscriptionService` | 뉴스레터 수신 설정(`Subscription`) 관리 |
| `newsletter.internal.NewsletterIssueService` | 뉴스레터 회차·발송·발송 이력 관리 |
| `newsletter.internal.domain.*` | 엔티티 클래스(`Subscription`, `NewsLetterArchive`, `NewsLetterArchiveNews`, `NewsLetterLog`) |

**Topic 모듈** — MVP(뉴스 주제 목록 조회·분류)

| 클래스 | 설명 |
|---|---|
| `topic.api.TopicFacade` | 모듈 간 협력을 위한 외부 인터페이스 |
| `topic.api.dto.TopicResult` | 뉴스 주제 조회 결과 |
| `topic.presentation.TopicController` | API 엔드포인트를 위한 Controller, HTTP 요청·응답 매핑 |
| `topic.internal.TopicService` | 뉴스 주제 목록 조회·주제 식별자 검증 |
| `topic.internal.TopicRepository` | 엔티티 영속성 관리 |
| `topic.internal.domain.Topic` | 뉴스 주제 엔티티 |

- 초안에 설명이 없던 클래스는 클래스명과 `docs/03-design/architecture.md` 모듈 정의를 기준으로 짧은 설명을 보완했다.
- Community 모듈은 4단계 — 커뮤니티(댓글) 기능으로 편성되어(2026-12-28, 이전 MVP 제외) 패키지 및 공개 계약 수준만 예약하므로 클래스 목록에 두지 않는다.

### 3.2 클래스별 책임

| 클래스 | 책임 |
|---|---|
| `***Facade` | 외부 모듈이 해당 모듈의 기능이 필요할 때 사용하는 경계. 외부 모듈이 위임하는 모듈 내부의 상태 변화는 Facade를 통해 이루어져야 한다. |
| `***Service` | 트랜잭션 경계 관리 및 엔티티의 상태 전이. 타 도메인의 엔티티 상태 전이가 필요한 경우 다른 도메인의 모듈로 위임한다. |
| `***Repository` | 엔티티의 영속성을 관리한다. |
| `***Controller` | API 엔드포인트를 제공하고 HTTP 요청·응답을 매핑한다. |
| `*.api.dto.*` | 모듈 간 경계에서 사용하는 불변 DTO |
| `*.internal.domain.*` | 도메인 엔티티 |

> `***Controller`·`*.api.dto.*`·`*.internal.domain.*` 행은 초안 3.1 클래스 목록의 설명을 같은 형식으로 옮긴 것이다.

### 3.3 주요 속성 및 메서드

#### 3.3.1 News 모듈

**`NewsFacade`**

- 뉴스 정보 등록: Rss 수집에서 수집된 정보로 뉴스 등록을 위임한다. (`RegisterNewsCommand`)
- 스크랩 정보 삭제: User 모듈에서 회원 탈퇴 시 스크랩 정보 삭제를 위임한다. (`Long userId`)
- 뉴스레터용 뉴스 기사 조회: NewsLetter 모듈에서 뉴스레터 발송 시 필요하다. (`NewsletterArticleResult`)

**`NewsController`**

- 공개 뉴스 목록 조회 (검색용 파라미터)
- 뉴스 상세 보기 (`newsId`)
- (관리자) 뉴스 목록 조회 (검색용 파라미터)
- (관리자) 뉴스 공개 (`newsId`)
- (관리자) 뉴스 비공개 (`newsId`)
- 스크랩 목록 조회
- 스크랩 등록 (`newsId`)
- 스크랩 취소 (`newsId`)

**`NewsService`**

- 뉴스 정보 등록 (`newsTitle`, `newsThumbnail`, ...)
- 뉴스 공개 상태 수정 (`newsId`, `status`)
- 스크랩 등록 (`userId`, `newsId`)
- 스크랩 삭제 (`userId`, `newsId`)
- 회원의 모든 스크랩 삭제 (`userId`)
- 회원의 모든 스크랩 조회 (`userId`, `page`, `size`)
- 뉴스 목록 조회 (검색용 파라미터)
- 뉴스 정보 조회 (`newsId`)
- 뉴스레터용 뉴스 목록 조회

#### 3.3.2 NewsLetter 모듈

**`NewsletterFacade`**

- 뉴스레터 구독 해지

**`NewsletterController`**

- 뉴스레터 구독 신청
- 뉴스레터 구독 해지
- 뉴스레터 구독 해지(토큰)

**`NewsletterSubscriptionService`**

- 뉴스레터 구독 신청
- 뉴스레터 구독 해지

**`NewsletterIssueService`**

- 뉴스레터 회차 조회
- 뉴스레터 회차별 뉴스 조회
- 뉴스레터 발송
- 뉴스레터 발송 이력 조회

> User·Rss·Topic 모듈 클래스의 주요 속성·메서드는 초안에 없다. `[확인 필요]` (7장 3·5번)

## 4. 클래스 관계 및 협력 구조

### 4.1 주요 클래스 관계

- `***Facade` 클래스는 자신이 속한 모듈의 기능을 외부 모듈에 공개한다.
- `***Service` 클래스는 자신이 속한 모듈의 `***Facade`, `***Controller`에 기능을 제공한다.
- `***Service`는 타 모듈의 기능이 필요한 경우 해당 모듈의 `***Facade`에 의존한다.

### 4.2 클래스 간 의존 관계

작성 예정

### 4.3 주요 비즈니스 처리 흐름

#### 4.3.1 스크랩 등록 (`UC-SCRAP-001`) — 2단계

1. 선택된 뉴스 존재 확인
   - 뉴스가 없으면 오류 반환 및 종료한다.
2. 뉴스의 공개 상태 확인
   - 비공개 상태의 뉴스면 오류 반환 및 종료한다.
3. 이미 스크랩 등록되어 있는지 확인
   - 이미 스크랩이 존재하는 경우 기존 `Scrap` 정보 반환. 멱등 처리한다.
   - 스크랩이 없었으면 신규 `Scrap` 저장 후 정보를 반환한다.

#### 4.3.2 뉴스레터 구독 신청 (`UC-LETTER-002`·`API-024`) — 3단계

1. 뉴스레터 구독 상태 확인
   - 구독 정보가 없다면 `Subscription`을 생성 후 정보를 반환한다.
   - 이미 구독 상태인 경우 기존 `Subscription` 정보 반환. 멱등 처리한다.
   - 구독 중이 아니었다면 `Subscription` 상태를 변경 후 정보를 반환한다.

> 초안은 "뉴스레터 구독 신청" 흐름만 다룬다. 수신 해지·수신 거부 토큰 흐름은 없다. `[확인 필요]` (7장 8번)

### 4.4 트랜잭션 경계 및 시퀀스 흐름

#### 4.4.1 회원 탈퇴 (`UC-MEMBER-003`) — 1단계

1. User 모듈에서 회원 존재 유무 확인
2. User 모듈이 News 모듈을 호출하여 `Scrap` 정보 삭제 요청
3. User 모듈이 NewsLetter 모듈을 호출하여 `Subscription` 정보 삭제 요청
4. User 모듈에서 회원 정보 삭제
   - 회원 삭제 중 위임한 요청에서 오류가 발생하면 전체 롤백한다.

> `[확인 필요]` 확정된 `UC-MEMBER-003`·`docs/03-design/database-design.md` 5.2절·`RV-023`과 대조하면 초안 흐름에 ① 현재 비밀번호 검증, ② `UserRole`·`LoginStatus` 선행 삭제 후 `User` 삭제·커밋, ③ 커밋 후 해당 회원 계정의 모든 세션 무효화(실패 시 재시도) 단계가 빠져 있다. (7장 9번)

#### 4.4.2 RSS 수집 (`UC-RSS-005`) — MVP

작성 예정

> 2026-12-28 PR #30 후속 코멘트 확정: MVP 스케줄러는 애플리케이션 기동으로부터 1시간 후 첫 수집을 실행하고 이후 24시간 주기로 실행하며, 새로 수집한 뉴스는 공개 상태(`News.status = 1`)로 저장한다. 흐름 본문 작성 시 반영한다.

#### 4.4.3 뉴스레터 발송 (`UC-LETTER-001`) — 3단계

작성 예정

## 5. 모듈 간 의존성 설계

### 5.1 모듈 간 의존 관계

| 호출(의존) 모듈 | 피호출 모듈 | 주요 협력 내용 |
|---|---|---|
| User | News | 회원 탈퇴 시 `Scrap` 정보 삭제 위임 |
| User | NewsLetter | 회원 탈퇴 시 `Subscription` 정보 삭제 위임 |
| Rss | Topic | RSS 출처의 기본 주제(`topicCode`) 검증·`topicId` 변환 (`API-010`·`API-013`) |
| Rss | News | 수집한 뉴스 정보 등록 위임(`RegisterNewsCommand`) |
| NewsLetter | News | 뉴스레터 발송용 뉴스 기사 조회(`NewsletterArticleResult`) |
| News | Topic | 뉴스 주제(`topicCode`) 조회·매핑 (`API-017`) |

- `Topic` 모듈은 다른 모듈에 의존하지 않는다.
- 모듈 간 의존 외에 다중 모듈 조립이 필요한 뉴스레터 발송 등은 기술/인프라 계층의 `job`이 각 모듈의 공개 인터페이스를 호출해 조합한다(`docs/03-design/architecture.md` 모듈 설계 특이사항 8항).

### 5.2 모듈 간 통신 방식

- 모듈은 각 모듈이 공개한 인터페이스를 사용해 통신한다.
- 엔티티 또는 도메인 모델을 모듈 외부로 전달하지 않는다. 모듈 외부와는 식별자와 불변 DTO를 사용해 정보를 전달한다.
- 트랜잭션에 의한 정합성 보장이 필요한 경우에는 동기 호출을 사용한다. 외부 I/O나 장애 격리가 필요한 경우에는 비동기 호출을 고려한다.
- **관련 문서**: `docs/03-design/architecture.md` 모듈 설계 특이사항 4·6항

### 5.3 의존성 관리 원칙

- 서로 다른 모듈이 순환 참조하지 않도록 한다.
- `internal` 내의 패키지를 직접 참조하지 않는다.
- **관련 문서**: `docs/03-design/architecture.md` 모듈 설계 특이사항 3·4항

## 6. 설계 결정 사항

### 6.1 회원 탈퇴 시 연관 데이터의 위임 삭제

| 항목 | 내용 |
|---|---|
| 결정 | 회원 탈퇴 시 스크랩(`Scrap`) 정보와 구독(`Subscription`) 정보를 각 모듈에 삭제를 위임한다. |
| 기각한 대안과 이유 | **기각한 대안**: 스크랩과 구독 정보를 DB `CASCADE`로 삭제하는 방법.<br>**이유**: 모듈의 데이터 주체성을 보장하기 위해 DB `CASCADE`로 삭제하지 않는다. |
| 남는 리스크 및 완화책 | **리스크**: 스크랩 정보 삭제와 구독 정보 삭제 중 장애가 발생한 경우 회원 탈퇴 트랜잭션으로 전파될 수 있다.<br>**완화책**: 위임한 삭제 중 오류가 발생하면 회원 탈퇴 트랜잭션 전체를 롤백한다(4.4.1절). |
| 관련 결정·문서 | `RV-022`, `UC-MEMBER-003`, `docs/03-design/architecture.md` 모듈 설계 특이사항 7·8항, `docs/03-design/database-design.md` 5.1·5.2절 |

## 7. 결정·확인 필요 사항

초안을 다른 설계 문서·요구사항과 대조하면서 찾은 확인 필요 사항이다. 확정 전까지는 초안의 내용을 유지한다. 2026-12-28 SC-01 (B)·SC-02 (A) 확정으로 범위 경계(관리자 인증·권한·관리자 관리 기능은 1단계, `Topic`은 MVP)는 1.2절·2.2절에 반영했으며 아래 표에서 제외한다.

| 구분 | 확인 필요 사항 | 현재 상태·의견 |
|---|---|---|
| 클래스 목록 | `Rss` 모듈의 Repository·도메인 엔티티(`RssResource`, `RssCollectingLog`)와 `NewsLetter` 모듈의 Repository 클래스가 3.1 클래스 목록에 없다. | 다른 모듈과 같은 수준으로 클래스를 명시할지 확인 필요. `[확인 필요]` |
| 클래스 목록 | `User` 모듈의 `LoginStatus`·`LoginLog`·`UserRole` 관련 Repository·Service가 클래스 목록에 없다(`domain.*`에 엔티티만 포함). | 로그인 이력·잠금 상태를 어느 서비스가 다루는지 확인 필요. `[확인 필요]` |
| 주요 메서드 | User·Rss·Topic 모듈의 주요 속성·메서드가 3.3절에 없다. 특히 발송 Job이 회원 이메일을 조회하는 `User` 공개 인터페이스 메서드(`UC-LETTER-001` 1단계, `docs/03-design/architecture.md` NewsLetter 비고)와 `AuthenticationService`의 로그인·로그아웃·세션 무효화 메서드가 빠져 있다. | 초안 작성 필요. `[확인 필요]` |
| 주요 메서드 | `NewsletterFacade` 메서드는 "뉴스레터 구독 해지" 하나뿐이다. 회원 탈퇴 시 `Subscription`은 상태 변경(`subscribe = 0`)이 아니라 행 삭제이므로(`UC-MEMBER-003`, `docs/03-design/database-design.md` 5.2절), 삭제를 위임할 공개 메서드를 따로 둘지 확인이 필요하다. | `NewsFacade`의 "스크랩 정보 삭제"에 대응하는 메서드. `[확인 필요]` |
| 주요 메서드 | `Rss → Topic`, `News → Topic` 의존에 대응하는 `TopicFacade` 호출 메서드가 초안 메서드 목록에 없다. | `API-010`·`API-013`의 `topicCode` 검증·`topicId` 변환, `API-017`의 `topicCode` 필터·응답에서 호출이 필요해 보인다. `[확인 필요]` |
| API 대응 | `NewsController`는 "(관리자) 뉴스 공개"·"(관리자) 뉴스 비공개" 두 메서드인데, `API-020`은 `PATCH /admin/news/{newsId}` "뉴스 공개 상태 변경" 하나다. | `NewsService`의 "뉴스 공개 상태 수정(`newsId`, `status`)"와 같이 하나의 엔드포인트로 볼지 확인이 필요하다. `[확인 필요]` |
| API 대응 | `NewsletterController`는 "뉴스레터 구독 신청 / 뉴스레터 구독 해지 / 뉴스레터 구독 해지(토큰)" 3개인데, API 명세서는 `API-024`(구독 여부 변경, `PATCH /newsletter/subscription`), `API-025`(구독 취소 확인 화면 조회, `GET /newsletter/unsubscribe`), `API-026`(구독 취소, `PATCH /newsletter/unsubscribe`)다. | 초안에는 `API-025` 확인 화면 조회에 대응하는 메서드가 없고, "구독 신청"은 `API-024`의 "구독 여부 변경"보다 범위가 좁다. `[확인 필요]` |
| 처리 흐름 | 4.3.2절은 "뉴스레터 구독 신청"만 다룬다. `UC-LETTER-002`(뉴스레터 수신 설정 변경)의 수신 해지·수신 거부 토큰 흐름이 초안에 없다. | `[확인 필요]` |
| 처리 흐름 | 4.4.1절 회원 탈퇴 흐름에 확정된 `UC-MEMBER-003`·`docs/03-design/database-design.md` 5.2절·`RV-023`의 ① 현재 비밀번호 검증, ② `UserRole`·`LoginStatus` 선행 삭제 후 `User` 삭제·커밋, ③ 커밋 후 모든 세션 무효화(실패 시 재시도)가 빠져 있다. | 확정 정책을 반영할지 확인 필요. `[확인 필요]` |
| 미작성 | 4.2절 클래스 간 의존 관계, 4.4.2절 RSS 수집(`UC-RSS-005`), 4.4.3절 뉴스레터 발송(`UC-LETTER-001`) 및 `job` 패키지의 Job 클래스가 초안에 없다. | 작성 예정. `[확인 필요]` |
