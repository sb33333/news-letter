# DevLetter 데이터베이스 설계서
(Database Design)

- 문서 단계: 설계
- 문서 상태: 작성 중
- 기준일: 2026-12-28
- 최근 변경: 2026-12-28 PR #30 후속 코멘트 반영 — `News.status` 기본값 `1`(공개) 확정에 따라 3.4절 `status` 컬럼에 `DEFAULT 1` 명시, MVP RSS 수집 주기 초기값(애플리케이션 기동 1시간 후 첫 수집·이후 24시간 주기) 확정을 1.1·6.3·7장에 반영
- 관련 문서: `docs/02-analysis/requirements-specification.md`, `docs/03-design/architecture.md`

## 1. 설계 개요 및 아키텍처 원칙

### 1.1 프로젝트 및 아키텍처 기준
- **대상 시스템**: DevLetter (개발자·IT 종사자 대상 RSS 기반 IT 뉴스 큐레이션 및 정기 이메일 뉴스레터 서비스)
- **아키텍처**: 단일 배포 단위 기반 모듈러 모놀리스(Modular Monolith)
- **목표 DBMS 기준**: Oracle RDB / JPA 기반 영속화 모델

**도메인과 적용 단계(2026-12-28)**: SC-01 (B)·SC-02 (A) 확정에 따라 MVP는 RSS 수집 기능(Rss 도메인 — 스케줄러의 RSS 자동 수집)과 뉴스 목록 조회 기능(News 도메인의 `News` 뉴스 목록 조회, Topic 도메인)이다. User 도메인은 1단계 회원 기능(관리자 인증·`AuthCode`·관리자 `Role` 포함), `Scrap`은 2단계 회원 스크랩 기능, NewsLetter 도메인은 3단계 뉴스레터 발송 기능, Community 도메인(`Comment`)은 4단계 커뮤니티(댓글) 기능에서 구현한다. MVP에는 관리자 인증·권한을 두지 않고 RSS 출처(`RssResource`)·뉴스 공개 상태(`News.status`)는 DB에 직접 입력해 운영하며, 관리자 관리 기능(RSS 출처 관리, RSS 수집 주기 설정·수집 현황 조회, 뉴스 공개 상태 관리)은 1단계에서 구현한다. 2026-12-28 PR #30 후속 코멘트 확정으로 `News.status` 기본값은 `1`(공개)로 하며(3.4절 `DEFAULT 1`), MVP RSS 수집 주기 초기값은 애플리케이션 기동으로부터 1시간 후 첫 수집·이후 24시간 주기로 운영한다(수집 주기·시작 시각은 DB에 저장하지 않음).

### 1.2 핵심 데이터 설계 원칙
1. **모듈별 데이터 소유권 및 경계 유지**
   - 각 모듈(`User`, `Topic`, `Rss`, `News`, `NewsLetter`, 향후 `Community`)은 자신의 테이블과 엔티티에 대한 독점적 쓰기 권한을 가진다.
   - 모듈 간 내부 `@Service` 구현체, `Repository`, JPA 엔티티 직접 참조를 금지하며 공개 인터페이스(API/Facade) 및 경계 DTO(`record`)로 통신한다.
2. **모듈 간 식별자(Snapshot ID) 참조 원칙**
   - 다른 모듈의 엔티티를 참조할 때는 JPA 객체 연관관계(`@ManyToOne` 등)와 크로스 모듈 DB 외래키(`FK`)를 사용하지 않고, **대상 엔티티의 식별자(`Long` / `NUMBER(19)`) 값만 스냅샷으로 보관**한다.
3. **삭제 및 참조 무결성 원칙 (`ON DELETE CASCADE` 금지)**
   - 데이터베이스 레벨의 `ON DELETE CASCADE`는 사용하지 않는다.
   - **모듈 내부 삭제**: FK가 걸린 하위/매핑 엔티티가 존재하는 경우, **모듈 내부 서비스/저장소에서 하위 엔티티를 먼저 삭제한 뒤 원본 엔티티를 삭제**한다.
   - **모듈 간 연쇄 삭제**: 다른 모듈의 데이터를 함께 정리해야 할 때는 **해당 데이터를 소유한 모듈의 공개 인터페이스를 먼저 호출해 연관 데이터를 삭제한 뒤 원본 데이터를 삭제**한다.
4. **개인정보 최소화**
   - 회원 이메일 등 개인정보는 `User` 테이블에만 저장하며, 다른 모듈 데이터·운영 로그·감사 이력에는 회원 고유 식별 키(`user_id`)만 기록한다.
5. **이력·로그 테이블의 참조 원칙**
   - `*Log` 등 이력·기록 성격의 테이블(`LoginLog`, `AuthCode`, `RssCollectingLog`, `NewsLetterLog`)은 같은 모듈 내부 객체를 참조하더라도 JPA 연관관계·외래키를 두지 않고 **식별자 스냅샷(비FK)으로만 보관**한다. 원본 데이터가 삭제되어도 이력은 남고, 이력 때문에 원본 삭제가 막히지 않게 하기 위함이다.
   - 그 외 모듈 내부의 매핑·종속 관계(`UserRole`→`User`·`Role`, `LoginStatus`→`User`, `Scrap`→`News`, `NewsLetterArchiveNews`→`NewsLetterArchive`, `Comment`→`Comment` 자기 참조)는 **모듈 내부 외래키(FK)** 를 사용한다. `ON DELETE CASCADE`는 두지 않고 3항·5.1절의 선행 삭제 원칙을 따른다.
6. **마스터 데이터의 업무 식별자·대리 식별자 분리**
   - 코드로 의미를 갖는 마스터 테이블은 업무 식별자와 대리 식별자 PK를 함께 둔다. `Topic`의 업무 식별자는 `topic_code`, `Role`의 업무 식별자는 `role_code`이며 각각 고유하고 필수이다.
   - 다른 테이블·모듈은 대리 식별자 값을 스냅샷으로 참조하고(2항), 권한 판정·코드 상수·초기 데이터처럼 의미가 필요한 곳은 주제는 `topic_code`, 역할은 `role_code` 값을 쓴다. 두 값을 섞어 참조하지 않는다.

---

## 2. 도메인별 엔티티 관계 요약

### 2.1 User 도메인 (1단계 — 회원 기능, 관리자 인증·권한 포함)
- `User` (1) ── (N) `UserRole` (N) ── (1) `Role`: 회원과 역할의 다대다 해소 매핑. 역할 마스터는 `role_code`로 역할 코드(`USER`, `CONTENT_ADMIN`, `INFRA_ADMIN`)를 지정하고 `role_id`는 대리 식별자로 쓴다.
- `User` (1) ── (1) `LoginStatus`: 회원별 실시간 로그인 실패 횟수 및 마지막 실패 일시 상태 관리
- `User` (1) ── (N) `LoginLog`: 로그인 시도마다 1행씩 적재되는 순수 감사/보안 이력 (비FK 스냅샷 참조)
- `User` (1) ── (N) `AuthCode`: 관리자 2차 로그인 인증 코드 발급·만료·사용 이력 (비FK 스냅샷 참조)

### 2.2 Topic 도메인 (MVP — 뉴스 목록 조회·분류)
- `Topic`: 사전 정의 뉴스 주제 마스터. `topic_code`로 주제 코드를 지정하고 `topic_id`는 대리 식별자로 쓴다(`RssResource`, `News`에서 `topic_id` 스냅샷 참조).

### 2.3 Rss 도메인 (MVP — RSS 자동 수집 / 1단계 — RSS 출처 관리·수집 주기/현황)
- `RssResource` (1) ── (N) `RssCollectingLog`: RSS 출처별 피드 수집 실행 및 실패 이력 (비FK 스냅샷 참조)
- `RssResource` ──> `Topic`: 기본 뉴스 주제 식별자(`topic_id`) 스냅샷 참조

### 2.4 News 도메인 (MVP — 뉴스 목록 조회 / 1단계 — 뉴스 공개 상태 관리 / 2단계 — 회원 스크랩 기능)
- `News` (1) ── (N) `Scrap`: 회원별 뉴스 스크랩 매핑 (`Scrap.news_id`는 모듈 내부 FK)
- `News` ──> `RssResource`, `Topic`: 출처 식별자(`rss_resource_id`) 및 주제 식별자(`topic_id`) 스냅샷 참조(비FK)
- `Scrap` ──> `User`: 회원 식별자(`user_id`) 스냅샷 참조(비FK)
- `Scrap` ── `News`: 뉴스 식별자(`news_id`) 모듈 내부 FK 참조

### 2.5 NewsLetter 도메인 (3단계 — 뉴스레터 발송 기능)
- `Subscription` ──> `User`: 회원별 뉴스레터 구독/수신 동의 상태 (`user_id` 스냅샷 참조)
- `NewsLetterArchive` (1) ── (N) `NewsLetterArchiveNews`: 발송 회차 메타데이터와 회차별 발송 뉴스(최신 공개 10건 및 노출 순서) 분리 관리
- `NewsLetterArchiveNews` ──> `News`: 발송 시점 기준 선택된 뉴스 식별자(`news_id`) 스냅샷 보관
- `NewsLetterLog` ──> `NewsLetterArchive`, `User`: 회차별·회원별 메일 발송 결과(성공/실패, 실패 사유) 이력

### 2.6 Community 도메인 (4단계 — 커뮤니티(댓글) 기능 · 이전 MVP 제외)
- `Comment`: 뉴스 댓글 및 대댓글(`parent_comment_id`는 `Comment` 자기 참조 모듈 내부 FK), 작성자(`user_id`) 및 뉴스(`news_id`) 스냅샷 참조(비FK)

---

## 3. 엔티티 상세 명세 (컬럼 · 타입 · 제약조건)

> **타입 표기 기준**: 논리 타입(`long`, `문자열(N)`, `number`, `number(1)`, `timestamp`)은 Oracle RDB 기준 `NUMBER(19)`, `VARCHAR2(N)`(본문 확장 시 `CLOB`), `NUMBER`, `NUMBER(1)`(0: false / 1: true), `TIMESTAMP`에 대응한다.

### 3.1 User 도메인 (1단계 — 회원 기능)

#### `User` (회원 계정)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `user_id` | 사용자 식별자 | `long` | `PK` |
| `email` | 사용자 이메일 | `문자열(100)` | `NOT NULL`, `UNIQUE` |
| `pwd` | 사용자 비밀번호 | `문자열(255)` | `NOT NULL` (단방향 해시 값 저장) |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

#### `Role` (역할 마스터)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `role_id` | 역할 식별자 | `long` | `PK` (대리 식별자) |
| `role_code` | 역할 코드 | `문자열(30)` | `NOT NULL`, `UNIQUE` (`USER`, `CONTENT_ADMIN`, `INFRA_ADMIN`) |
| `role_desc` | 역할 명칭 | `문자열(100)` | `NOT NULL` (`일반 회원`, `콘텐츠 관리자`, `인프라 관리자`) |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **식별자 구조 (2026-12-17 확정)**: `role_id`는 행을 식별하는 대리 식별자(PK)이며 `UserRole.role_id`가 이 값을 참조한다. 역할의 업무 식별자는 `role_code`이며, 권한 판정·코드 상수를 다룰 때는 `role_code` 값을 기준으로 한다. `role_code`는 애플리케이션 코드 상수와 초기 데이터가 같은 값을 쓰는 키이므로 바꾸지 않는다. `role_desc`는 화면 표시용 명칭이므로 `UNIQUE` 제약을 두지 않고(명칭 변경 여부를 자유롭게 둔다), 값의 중복 방지는 `role_code`가 담당한다. 명칭 값은 액터 정의서의 액터 명과 같게 `일반 회원`·`콘텐츠 관리자`·`인프라 관리자`로 쓴다. 초기 데이터는 6장에 있다.

#### `UserRole` (사용자-역할 매핑)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `user_role_id` | 사용자 역할 식별자 | `long` | `PK` |
| `user_id` | 사용자 식별자 | `long` | `NOT NULL`, `FK(User.user_id)`, `UNIQUE(user_id, role_id)` |
| `role_id` | 역할 식별자 | `long` | `NOT NULL`, `FK(Role.role_id)`, `UNIQUE(user_id, role_id)` |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

#### `LoginLog` (로그인 시도 순수 이력)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `login_log_id` | 로그인 시도 식별자 | `long` | `PK` |
| `user_id` | 사용자 식별자 | `long` | `NOT NULL`, 스냅샷(`User.user_id`), 비FK |
| `success` | 로그인 성공 여부 | `number(1)` | `NOT NULL` (`1`: 성공, `0`: 실패) |
| `attempt_at` | 로그인 시도 일시 | `timestamp` | `NOT NULL` |

#### `LoginStatus` (로그인 실패·잠금 상태)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `login_status_id` | 로그인 상태 식별자 | `long` | `PK` |
| `user_id` | 사용자 식별자 | `long` | `NOT NULL`, `FK(User.user_id)`, `UNIQUE` |
| `fail_count` | 누적 실패 횟수 | `number` | `NOT NULL` (초기값 `0`) |
| `last_failed_at` | 마지막 실패 일시 | `timestamp` | `NULL` 허용 (실패 이력 없을 시 `NULL`) |

> **잠금 판정 기준 (2026-12-17 확정)**: `locked_until` 같은 별도 컬럼을 두지 않고 `fail_count`와 `last_failed_at`으로 판정한다. 로그인 시도 시 ① `fail_count >= 5`이고 `last_failed_at + 5분 > 현재 시각`이면 인증을 중단하고 실패로 응답한다. ② `fail_count >= 5`이고 `last_failed_at + 5분 <= 현재 시각`이면 비밀번호 확인으로 진행한다. ③ `fail_count < 5`이면 비밀번호 확인으로 진행한다. 차단 중 재시도에서는 `last_failed_at`을 갱신하지 않으므로 잠금 만료 시각이 연장되지 않는다.

#### `AuthCode` (관리자 2차 로그인 인증 코드)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `auth_code_id` | 인증 코드 식별자 | `long` | `PK` |
| `user_id` | 사용자 식별자 | `long` | `NOT NULL`, 스냅샷(`User.user_id`), 비FK |
| `auth_code` | 인증 코드 | `문자열(255)` | `NOT NULL` (해시 값 저장) |
| `valid` | 유효/미사용 여부 | `number(1)` | `NOT NULL` (`1`: 유효, `0`: 사용 완료 또는 무효화) |
| `expired_at` | 만료일시 | `timestamp` | `NOT NULL` |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **발급 횟수·재발송 제한 산정 (2026-12-17 확정)**: 별도 카운터 컬럼을 두지 않고 `AuthCode` 이력으로 계산한다. 인증 코드 발급 횟수는 `user_id` 기준 (현재 시각 - 10분) 이내에 발급된 `AuthCode` 행 수(슬라이딩 윈도우)로 판정하고, 30초 재발송 제한은 같은 `user_id`의 가장 최근 `created_at`으로 판정한다. 재발급으로 무효화한 코드도 이력으로 남겨 횟수 산정에 포함한다.

---

### 3.2 Topic 도메인 (MVP — 뉴스 목록 조회·분류)

#### `Topic` (뉴스 주제 마스터)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `topic_id` | 뉴스 주제 식별자 | `long` | `PK` (대리 식별자) |
| `topic_code` | 뉴스 주제 코드 | `문자열(30)` | `NOT NULL`, `UNIQUE` (`AI`, `SECURITY`, `SOFTWARE_DEV`, `CLOUD_INFRA`, `DATA_ENGINEERING`, `TECH_TRENDS`) |
| `topic_desc` | 뉴스 주제 명칭 | `문자열(100)` | `NOT NULL` (`인공지능 (AI)` 등 6장 초기 데이터) |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **식별자 구조 (2026-12-17 확정)**: `topic_id`는 행을 식별하는 대리 식별자(PK)이며, `RssResource.topic_id`·`News.topic_id`가 이 값의 스냅샷을 보관한다. 주제의 업무 식별자는 `topic_code`이며 초기 데이터와 애플리케이션 코드 상수가 같은 값을 쓴다. `topic_desc`는 화면 표시용 명칭이므로 `UNIQUE` 제약을 두지 않는다. 초기 데이터는 6장에 있다.

---

### 3.3 Rss 도메인 (MVP — RSS 자동 수집 / 1단계 — RSS 출처 관리·수집 주기/현황)

#### `RssResource` (RSS 출처)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `rss_resource_id` | RSS 출처 식별자 | `long` | `PK` |
| `url` | RSS 출처 주소 | `문자열(200)` | `NOT NULL` (논리 삭제 후 재등록 허용을 위해 단순 `UNIQUE` 미적용) |
| `topic_id` | 기본 뉴스 주제 식별자 | `long` | `NOT NULL`, 스냅샷(`Topic.topic_id`), 비FK |
| `active` | 수집 활성화 여부 | `number(1)` | `NOT NULL` (`1`: 활성, `0`: 비활성) |
| `deleted` | 논리 삭제 여부 | `number(1)` | `NOT NULL` (`0`: 정상, `1`: 논리 삭제) |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

#### `RssCollectingLog` (RSS 수집 실행 이력)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `rss_collecting_id` | RSS 수집 식별자 | `long` | `PK` |
| `rss_resource_id` | RSS 출처 식별자 | `long` | `NOT NULL`, 스냅샷(`RssResource.rss_resource_id`), 비FK |
| `success` | 수집 성공 여부 | `number(1)` | `NOT NULL` (`1`: 성공, `0`: 실패) |
| `collected_count` | 수집 건수 | `number` | `NOT NULL` (수집에 성공해 저장한 뉴스 건수, 실패 시 `0`) |
| `cause_of_failure` | 실패 원인 | `문자열(500)` | `NULL` 허용 |
| `elapsed_time` | 수집 소요 시간 | `number` | `NULL` 허용 (소요 시간 단위는 구현 단계에서 확정, 7장) |
| `created_at` | 수집 실행 일시 | `timestamp` | `NOT NULL` |

---

### 3.4 News 도메인 (MVP — 뉴스 목록 조회 / 1단계 — 뉴스 공개 상태 관리 / `Scrap`은 2단계 — 회원 스크랩 기능)

#### `News` (뉴스 기사)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `news_id` | 뉴스 식별자 | `long` | `PK` |
| `rss_resource_id` | RSS 출처 식별자 | `long` | `NOT NULL`, 스냅샷(`RssResource.rss_resource_id`), 비FK |
| `topic_id` | 뉴스 주제 식별자 | `long` | `NOT NULL`, 스냅샷(`Topic.topic_id`), 비FK |
| `news_title` | 뉴스 제목 | `문자열(200)` | `NOT NULL` |
| `news_summary` | 뉴스 요약 | `문자열(500)` | `NOT NULL` |
| `news_detail` | 뉴스 상세문 | `문자열(500)` | `NULL` 허용 (향후 본문 길이에 따라 확장 검토) |
| `news_thumbnail` | 뉴스 썸네일 URL | `문자열(200)` | `NULL` 허용 |
| `news_issue_date` | 뉴스 발행일시 | `timestamp` | `NULL` 허용 (원문 시간 정보 부재 시 일자 기준 저장). `NULL` 값의 정렬·필터 기준은 향후 과제(7장) |
| `url` | 원문 URL | `문자열(200)` | `NOT NULL`, `UNIQUE` (수집된 원문 URL을 가공 없이 그대로 저장하고 그 문자열로 중복을 판별한다. URL 정규화는 MVP 범위에서 제외한 향후 과제이며, 도입 시 '정규화 URL' 컬럼을 추가해 그 값으로 비교한다 — 7장, `FR-RSS-002`, `RV-037`) |
| `status` | 공개 여부 | `number(1)` | `NOT NULL DEFAULT 1` (`1`: 공개/PUBLISHED, `0`: 비공개). 새로 수집한 뉴스의 `status` 기본값은 `1`(공개)로 한다(2026-12-28 PR #30 후속 코멘트 확정). 뉴스 삭제는 MVP 제외이며, 삭제 상태를 도입할 때 `status` 값 확장 또는 `deleted` 컬럼 추가 방식을 검토한다(7장). SC-01 (B) 확정으로 MVP에서는 뉴스 공개 상태 변경을 DB 직접 입력으로 운영한다 |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **뉴스 삭제 (MVP 제외)**: `News`의 삭제 기능은 MVP 범위에서 제외하고 공개/비공개 상태로 운영한다(`FR-NEWS-002`, `docs/01-planning/project-scope.md` 3.2). 삭제 상태를 도입할 때는 상태 표기 방식(`status` 값 확장 또는 `status` + `deleted` 컬럼)과 `Scrap` 등 연관 데이터 정리 정책을 함께 정한다(7장).

#### `Scrap` (회원별 뉴스 스크랩)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `scrap_id` | 스크랩 식별자 | `long` | `PK` |
| `user_id` | 사용자 식별자 | `long` | `NOT NULL`, 스냅샷(`User.user_id`), 비FK, `UNIQUE(user_id, news_id)` |
| `news_id` | 뉴스 식별자 | `long` | `NOT NULL`, `FK(News.news_id)`, `UNIQUE(user_id, news_id)` |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **참조 방식 (2026-12-17 확정)**: `user_id`는 회원 식별 키 스냅샷(비FK)이고, `news_id`는 같은 News 모듈 내부 외래키다(1.2절 5항). `News` 물리 삭제는 MVP 범위에 없으며, 삭제 기능을 도입할 때 `Scrap` 선행 정리 정책을 함께 정한다.

---

### 3.5 NewsLetter 도메인 (3단계 — 뉴스레터 발송 기능)

#### `Subscription` (뉴스레터 구독 상태)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `subscription_id` | 구독 식별자 | `long` | `PK` |
| `user_id` | 사용자 식별자 | `long` | `NOT NULL`, 스냅샷(`User.user_id`), 비FK, `UNIQUE` |
| `subscribe` | 구독 여부 | `number(1)` | `NOT NULL` (`1`: 구독/수신 동의, `0`: 수신 거부/미구독) |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

#### `NewsLetterArchive` (뉴스레터 발송 회차)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `archive_id` | 회차 식별자 | `long` | `PK` |
| `issue_no` | 회차 번호 | `number` | `NOT NULL`, `UNIQUE` |
| `created_at` | 레코드 생성일시 | `timestamp` | `NOT NULL` (뉴스레터 발송 일시는 `NewsLetterLog.created_at`으로 확인한다) |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **회차 속성 (2026-12-17 확정)**: `created_at`은 회차 레코드 생성일시이며, 실제 발송 일시는 회원별 발송 이력(`NewsLetterLog.created_at`)으로 확인한다. 회차 제목·상태 등 추가 속성의 필요 여부와 회차 삭제 정책(회차 삭제 유스케이스 없음)은 정해지지 않아 7장 미결 과제로 둔다.

#### `NewsLetterArchiveNews` (회차별 발송 뉴스 항목)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `archive_news_id` | 회차별 뉴스 매핑 식별자 | `long` | `PK` |
| `archive_id` | 회차 식별자 | `long` | `NOT NULL`, `FK(NewsLetterArchive.archive_id)`, `UNIQUE(archive_id, news_id)`, `UNIQUE(archive_id, display_order)` |
| `news_id` | 뉴스 식별자 | `long` | `NOT NULL`, 스냅샷(`News.news_id`), 비FK |
| `display_order` | 뉴스 출력 순서 | `number` | `NOT NULL` (회차 내 노출 순서. `UNIQUE(archive_id, display_order)`로 회차 내 유일을 보장한다) |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |

> **회차별 뉴스 선정 (2026-12-17 확정)**: 회차에는 발송 시점에 공개 상태인 최신 뉴스를 담는다. 공개 뉴스가 0건이면 뉴스레터를 발송하지 않고, 1~10건이면 조회된 뉴스를 모두 포함하며, 10건 이상이면 최신 10건을 포함한다(`FR-LETTER-001`, `UC-LETTER-001`).

#### `NewsLetterLog` (회원·회차별 발송 이력)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `newsletter_log_id` | 뉴스레터 발송 식별자 | `long` | `PK` |
| `archive_id` | 회차 식별자 | `long` | `NOT NULL`, 스냅샷(`NewsLetterArchive.archive_id`), 비FK |
| `user_id` | 회원 식별자 | `long` | `NOT NULL`, 스냅샷(`User.user_id`), 비FK |
| `success` | 메일 발송 성공 여부 | `number(1)` | `NOT NULL` (`1`: 성공, `0`: 실패) |
| `cause_of_failure` | 실패 원인 | `문자열(500)` | `NULL` 허용 |
| `created_at` | 발송 시도 일시 | `timestamp` | `NOT NULL` |

> **기록 테이블 원칙 (2026-12-17 확정)**: `NewsLetterLog`는 기록 테이블이므로 `(archive_id, user_id)` 등 업무 키 조합의 유일성 제약을 두지 않는다. 회차·회원 단위 중복 발송 방지는 애플리케이션에서 처리한다. `archive_id`는 이력 테이블 원칙에 따라 비FK 스냅샷이며, 4.2절의 `(archive_id)` 인덱스로 회차별 조회를 지원한다.

---

### 3.6 Community 도메인 (4단계 — 커뮤니티(댓글) 기능 · 이전 MVP 제외)

#### `Comment` (뉴스 댓글)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `comment_id` | 댓글 식별자 | `long` | `PK` |
| `news_id` | 뉴스 식별자 | `long` | `NOT NULL`, 스냅샷(`News.news_id`), 비FK |
| `user_id` | 작성자 식별자 | `long` | `NOT NULL`, 스냅샷(`User.user_id`), 비FK |
| `parent_comment_id` | 부모 댓글 식별자 | `long` | `NULL` 허용, `FK(Comment.comment_id)` 자기 참조 (댓글 삭제는 논리 삭제이므로 물리 삭제 연쇄 없음) |
| `content` | 댓글 본문 | `문자열(1000)` | `NOT NULL` (Oracle `VARCHAR2(1000 BYTE)` 기준. 한글 3바이트 기준 300자(900바이트)까지 수용하며, 300자 제한은 애플리케이션에서 검증한다) |
| `is_public` | 공개 여부 | `number(1)` | `NOT NULL` (`1`: 공개, `0`: 비공개) |
| `deleted` | 삭제 여부 | `number(1)` | `NOT NULL` (`0`: 정상, `1`: 논리 삭제) |
| `created_at` | 작성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **댓글 비공개 처리 정보 (미결)**: `FR-COMMENT-005`·`UC-COMMENT-006`은 비공개 댓글 목록에 비공개 처리일·비공개 처리 사유를 출력하므로 두 값을 저장해야 하지만, `Comment` 컬럼으로 둘지 별도 비공개 처리 이력 엔티티로 관리할지는 정해지지 않았다. 댓글 기능은 MVP 제외이며, 도입 시 7장 미결 과제를 확정한다.

---

## 4. 유니크 제약조건 및 인덱스 설계

### 4.1 유니크 제약조건 (`UNIQUE`) 요약
| 테이블 | 대상 컬럼 | 설계 목적 |
| :--- | :--- | :--- |
| `User` | `(email)` | 활성 계정 간 동일 이메일 중복 가입 방지 (탈퇴 시 물리 삭제로 재가입 허용) |
| `Role` | `(role_code)` | 역할 코드 중복 방지 — 권한 판정 기준 값의 유일성 보장 |
| `Topic` | `(topic_code)` | 뉴스 주제 코드 중복 방지 — 주제 식별 기준 값의 유일성 보장 |
| `UserRole` | `(user_id, role_id)` | 동일 회원에게 동일 역할 중복 부여 방지 |
| `LoginStatus` | `(user_id)` | 회원당 단일 로그인 상태 레코드 보장 |
| `News` | `(url)` | 동일 원문 URL 뉴스 중복 수집 방지(원문 URL 문자열 기준). 정규화 URL 도입 시 정규화 URL 값을 기준으로 전환 |
| `Scrap` | `(user_id, news_id)` | 동일 회원의 동일 뉴스 중복 스크랩 방지 |
| `Subscription` | `(user_id)` | 회원당 단일 구독 설정 레코드 보장 |
| `NewsLetterArchive` | `(issue_no)` | 뉴스레터 회차 번호 중복 생성 방지 |
| `NewsLetterArchiveNews` | `(archive_id, news_id)` | 동일 회차 내 동일 뉴스 중복 포함 방지 |
| `NewsLetterArchiveNews` | `(archive_id, display_order)` | 동일 회차 내 출력 순서 충돌 방지 |

> **참고 (`RssResource.url`)**: 논리 삭제(`deleted = 1`) 이후 동일 URL로 신규 레코드를 재등록할 수 있어야 하므로 테이블 전역 `UNIQUE` 제약을 걸지 않고, **미삭제(`deleted = 0`) 상태 기준 동일 URL 중복 등록 방지 규칙을 애플리케이션 비즈니스 로직에서 검증**한다. DB 함수 기반 부분 유니크 인덱스(`CASE WHEN deleted = 0 THEN url END`)는 두지 않는 것으로 확정한다(2026-12-17).

> **참고 (이력·기록 테이블)**: `LoginLog`, `RssCollectingLog`, `NewsLetterLog`는 기록 테이블이므로 업무 키 조합의 유일성 제약을 두지 않는다. `NewsLetterLog`의 회차·회원 단위 중복 발송 방지는 애플리케이션에서 처리한다(2026-12-17 확정).

### 4.2 보조 인덱스 후보 (PK · UNIQUE 자동 생성 인덱스 제외)
| 테이블 | 인덱스 구성 컬럼 | 주요 활용 쿼리 패턴 |
| :--- | :--- | :--- |
| `LoginLog` | `(attempt_at)` | 기간별 전체 로그인 시도 감사 로그 조회 |
| `LoginLog` | `(user_id, attempt_at)` | 특정 회원의 시간순 로그인 시도 이력 조회 |
| `AuthCode` | `(user_id)` | 관리자 계정의 유효 인증 코드 조회 및 재발급 시 기존 코드 무효화 |
| `RssCollectingLog` | `(rss_resource_id, created_at)` | 특정 RSS 출처별 수집 이력 조회 및 최신순 정렬 |
| `News` | `(created_at DESC)` | 뉴스 관리 목록의 수집일 내림차순 정렬 조회(`FR-NEWS-004`, `UC-NEWS-004`) |
| `News` | `(news_issue_date DESC)` | 전체 뉴스 발행일 최신순 정렬 조회 |
| `News` | `(status, news_issue_date DESC)` | 공개(`status = 1`) 뉴스 최신 10건 추출(뉴스레터 발송) 및 공개 목록 조회 |
| `Scrap` | `(user_id, news_id)` | 회원별 스크랩 목록 조회(선두 컬럼 `user_id`) 및 특정 뉴스 스크랩 여부 단건 확인 (`UNIQUE` 인덱스로 겸용) |
| `NewsLetterArchiveNews` | `(archive_id, display_order ASC)` | 특정 발송 회차의 뉴스 목록을 노출 순서대로 조회 (`UNIQUE` 인덱스로 겸용) |
| `NewsLetterLog` | `(user_id)` | 회원별 뉴스레터 발송 이력 조회 |
| `NewsLetterLog` | `(archive_id)` | 회차별 발송 이력 조회 및 회차 단위 발송 결과 집계 |
| `NewsLetterLog` | `(created_at DESC)` | 발송 일시 최신순 전체 발송 이력 조회 |

### 4.3 인덱스 설계 트레이드오프
- **조회 성능 향상**: 조건절(`WHERE`)과 정렬(`ORDER BY`)에 맞춘 복합 인덱스를 통해 Full Table Scan 및 추가 정렬(Sort) 비용을 줄인다.
- **쓰기 및 저장 공간 비용**: 인덱스는 별도 저장 공간을 차지하며 `INSERT`, `UPDATE`, `DELETE` 수행 시 인덱스 구조도 함께 갱신되므로, 적재 빈도가 높은 로그성 테이블(`LoginLog`, `RssCollectingLog`, `NewsLetterLog`)에는 필수 조회 패턴에 한정해 최소한의 인덱스만 유지한다.
- **중복 인덱스 정리**: `UserRole (user_id)` 단독 인덱스는 `UNIQUE(user_id, role_id)` 인덱스의 선두 컬럼으로 대체되므로 두지 않는다(2026-12-17 확정).

---

## 5. 삭제 및 데이터 보존 정책

### 5.1 연쇄 삭제 처리 대원칙 (No `ON DELETE CASCADE`)
- 모든 외래키(`FK`)에 `ON DELETE CASCADE`를 설정하지 않는다.
- **하위/연관 데이터가 존재하는 원본 엔티티를 삭제할 때는 반드시 연관 데이터를 먼저 삭제한 후 원본을 삭제**한다.
  - **동일 모듈 내 FK 연관**: 소유 모듈의 서비스 계층에서 하위 엔티티를 먼저 삭제한 뒤 부모 엔티티를 삭제한다. (예: 회원 탈퇴 시 `UserRole`, `LoginStatus` 선행 삭제 후 `User` 삭제)
  - **타 모듈 연관**: 원본 삭제 전에 **대상 데이터를 소유한 모듈의 공개 인터페이스를 호출해 연관 데이터를 먼저 삭제**한다.

### 5.2 회원 탈퇴 시 데이터 처리 기준
| 구분 | 대상 엔티티 | 처리 방식 | 세부 정책 및 사유 |
| :--- | :--- | :--- | :--- |
| **즉시 물리 삭제 (원본)** | `User` | 물리 삭제 (`Hard Delete`) | 개인정보 파기 및 탈퇴 후 동일 이메일 재가입 허용 |
| **선행 물리 삭제 (User 모듈 내부)** | `UserRole`, `LoginStatus` | `user_id` 기준 선행 물리 삭제 | `User` 삭제 전 모듈 내부에서 먼저 제거하여 FK 제약 충돌 방지 |
| **선행 물리 삭제 (타 모듈 위임)** | `Scrap` (`News` 모듈), `Subscription` (`NewsLetter` 모듈) | 각 소유 모듈 공개 인터페이스 호출로 선행 물리 삭제 | `User` 삭제 전 각 모듈의 삭제 API를 호출해 연관 데이터 정리 |
| **이력·기록 보존** | `LoginLog`, `AuthCode`, `NewsLetterLog` | 데이터 유지 (비FK `user_id` 스냅샷만 보관) | 보안 감사, 발송 증빙 목적 유지 (개인정보 미포함) |
| **향후 확장 보존** | `Comment` (`Community` 모듈, 4단계 — 커뮤니티(댓글) 기능) | 데이터 유지 (비FK `user_id` 스냅샷만 보관) | 회원 정보 매핑 불가 시 화면에 `'탈퇴한 회원'`으로 표시 |

### 5.3 논리 삭제(Soft Delete) 정책 (`RssResource`)
- **삭제 처리**: `RssResource` 삭제 요청 시 물리 삭제하지 않고 `deleted = 1` (및 필요 시 `active = 0`) 상태로 변경한다.
- **영향 범위**:
  - `deleted = 1`인 출처는 수집 스케줄러 대상과 일반 관리 목록 조회에서 제외한다.
  - 기존에 수집된 `News` 및 `RssCollectingLog`는 삭제하지 않고 유지하며, 출처 정보 참조 시 `rss_resource_id`로 조회할 수 있다.
- **동일 URL 재등록**: 논리 삭제된 출처와 동일한 URL을 재등록할 때는 기존 삭제 레코드를 복구하지 않고 **신규 `RssResource` 레코드(`deleted = 0`)를 새로 생성**한다.

### 5.4 인증 코드 만료 및 장기 이력 보존 정책
- **`AuthCode` 생명주기**:
  - 발급 시 만료 일시(`expired_at`)를 함께 저장하며, 검증 시 현재 시각이 `expired_at` 이전인지와 `valid = 1` 여부를 함께 확인한다.
  - 관리자 2차 로그인 인증에 성공해 사용된 코드(또는 재발급으로 무효화된 기존 코드)는 `valid = 0`으로 갱신한다.
  - 인증 코드 발급 횟수(10분 내 최대 5회)와 재발송 제한(마지막 발급 후 30초)은 별도 카운터 없이 `AuthCode` 이력으로 계산한다(3.1 `AuthCode` 비고).
- **장기 이력 로그 (`LoginLog`, `RssCollectingLog`, `NewsLetterLog`)**:
  - 서비스 운영 기간이 길어져 데이터 누적량이 증가하면 일시 컬럼(`attempt_at`, `created_at`) 기준 기간별 파티셔닝(Range Partitioning) 및 보관 주기 정책 도입을 검토한다.

---

## 6. 초기 데이터 (Seed Data)

시스템 초기 구축 시 등록하는 마스터 데이터다(2026-12-17 확정, `RV-043`). `Topic`의 `topic_code`와 `Role`의 `role_code`는 각각 업무 식별자이고 `topic_id`, `role_id`는 대리 식별자다. 초기 데이터는 업무 식별자를 기준으로 등록하고 대리 식별자는 아래 표와 같이 1부터 순서대로 지정한다(이후 신규 데이터는 시퀀스/IDENTITY가 생성). 명칭은 `topic_desc`·`role_desc`에 넣는다. 애플리케이션 코드 상수(주제 코드·역할 코드)는 해당 업무 식별자 값과 같게 정의한다.

### 6.1 Topic 초기 데이터 (6건)

| `topic_id` | `topic_code` | `topic_desc` | 비고 |
| :--- | :--- | :--- | :--- |
| `1` | `AI` | 인공지능 (AI) | - |
| `2` | `SECURITY` | 보안 (Security) | - |
| `3` | `SOFTWARE_DEV` | 소프트웨어 개발 (Software Development) | - |
| `4` | `CLOUD_INFRA` | 클라우드 및 인프라 (Cloud & Infrastructure) | - |
| `5` | `DATA_ENGINEERING` | 데이터 기술 (Data Engineering) | - |
| `6` | `TECH_TRENDS` | IT 산업 및 기술 동향 (Tech Trends) | - |

### 6.2 Role 초기 데이터 (3건)

| `role_id` | `role_code` | `role_desc` | 설명 |
| :--- | :--- | :--- | :--- |
| `1` | `USER` | 일반 회원 | 일반 서비스 이용자 (뉴스 조회, 스크랩, 뉴스레터 구독 등) |
| `2` | `CONTENT_ADMIN` | 콘텐츠 관리자 | RSS 출처 관리, 뉴스 공개/비공개 관리, 회원 현황 관리, RSS 수집 현황 조회 등 콘텐츠 운영 담당 |
| `3` | `INFRA_ADMIN` | 인프라 관리자 | RSS 수집 주기 설정, RSS 수집 현황 조회 등 시스템/인프라 운영 담당 |

### 6.3 등록·운영 기준
- `Topic`·`Role`의 등록 기능이 MVP 범위에 없으므로(`FR-TOPIC-001`, `FR-ADMIN-002`) 초기 데이터는 **시스템 초기 구축 시점에 DB에 직접 등록**한다. 반영 방법(스키마 생성 후 초기 데이터 SQL 또는 마이그레이션 스크립트)과 파일 위치는 구현 단계에서 정한다.
- `topic_code`와 `Role.role_code`는 애플리케이션 코드 상수·권한 판정과 결합된 업무 키이므로 초기 등록 후 변경하지 않는다. 표시 명칭(`topic_desc`, `role_desc`)만 변경할 수 있다.
- 관리자 계정은 `User` + `UserRole`로 `CONTENT_ADMIN`·`INFRA_ADMIN` 역할을 부여해 **DB에 직접 입력**해 등록한다(2026-12-17 확정). 한 계정에 두 관리자 역할을 함께 부여할 수 있다(`FR-ADMIN-002`). 관리자 계정·역할을 등록하는 기능은 단계별 범위(1~4단계)에 없으며, 등록 값도 환경 공통 값으로 초기 구축 시점에 입력한다.
- SC-01 (B) 확정(2026-12-28)에 따라 MVP에서는 `RssResource`(RSS 출처)와 `News.status`(공개 여부)를 DB에 직접 입력해 운영하고, 관리자 인증·권한과 관리자 관리 기능(RSS 출처 관리·뉴스 공개 상태 관리)은 1단계에서 구현한다.
- 새로 수집한 뉴스의 `News.status` 기본값은 `1`(공개)이며, MVP에서는 비공개 전환만 DB에 직접 입력해 운영한다(2026-12-28 PR #30 후속 코멘트 확정).
- MVP RSS 수집 스케줄러의 수집 주기 초기값은 애플리케이션 기동으로부터 1시간 후 첫 수집, 이후 24시간 주기이며, 수집 주기·시작 시각은 DB에 저장하지 않고 애플리케이션 설정의 초기값으로 운영한다(2026-12-28 PR #30 후속 코멘트 확정).
- `Topic`에는 사용 여부(활성) 플래그를 두지 않는다. 주제 관리 기능이 MVP 범위에 없으므로 6.1절의 6건이 곧 조회·선택 가능한 전체 목록이며, 주제 사용 중지가 필요해지면 주제 관리 기능 도입 시 컬럼과 정책을 함께 정한다(7장).
- 역할 코드와 액터 대응: `USER` = 일반 회원(ACT-002), `CONTENT_ADMIN` = 콘텐츠 관리자(ACT-003), `INFRA_ADMIN` = 인프라 관리자(ACT-004). 같은 대응을 `docs/02-analysis/actor-definition.md` 6장 권한 정책에도 적었다.
- 초기 데이터는 개발·테스트 환경도 같은 값을 쓴다. 테스트가 역할·주제 코드에 의존하므로 환경별로 다른 값을 넣지 않는다.

---

## 7. 미결 과제 및 후속 확정 사항

2026-12-17 PR #14 코멘트 결정에서 확정하지 않고 남긴 사항, 같은 날 확정한 초기 데이터(`RV-043`)에서 파생해 PR #15 코멘트 답변으로 대부분 확정한 사항(Role의 `role_code`는 2026-12-26 API·화면에 노출하지 않는 것으로 확정, Topic API 필드는 2026-12-25 `topicCode`로 확정), 그리고 앞선 검토에서 "향후 과제"로 미뤄 둔 설계 항목을 모아 추적한다.

| 구분 | 미결 사항 | 현재 상태 |
| :--- | :--- | :--- |
| 범위 | MVP 축소(2026-12-28)에 따른 관리자 인증·권한(`AuthCode`·관리자 `Role`)·관리자 관리 기능(RSS 출처 관리, RSS 수집 주기/현황, 뉴스 공개 상태 관리)과 `News`·`Topic`의 적용 단계 | 2026-12-28 SC-01 (B)·SC-02 (A) 확정으로 정리: `News`·`Topic`과 `RssResource`·`RssCollectingLog`는 MVP(스케줄러 RSS 자동 수집·공개 뉴스 조회)에 두고, 관리자 인증·권한(`AuthCode`·관리자 `Role`)과 관리자 관리 기능은 1단계로 이동한다. MVP에서는 `RssResource`·`News.status`를 DB에 직접 입력해 운영한다. PR #30 후속 코멘트 확정으로 `News.status` 기본값 `1`(공개)을 명시한다 |
| 뉴스 | `News.status` 기본값 — MVP에서 새로 수집한 뉴스의 초기 공개 상태 | 확정 — 수집한 뉴스의 공개 상태 기본값은 `1`(공개)로 한다(2026-12-28 PR #30 후속 코멘트). 3.4절 `status` 컬럼에 `DEFAULT 1`로 반영 |
| 댓글 | 비공개 처리 정보(비공개 처리일·비공개 처리 사유) 저장 위치 — `Comment` 컬럼 추가 vs 별도 비공개 처리 이력 엔티티 | 저장 필요성은 확정(`FR-COMMENT-005`, `UC-COMMENT-006`). 저장 위치는 미결이며 댓글 기능(4단계 — 커뮤니티(댓글) 기능) 도입 시 확정 |
| 뉴스 | 삭제 상태 표기 방식 — `status` 값 확장 vs `status` 2값(`1` 공개·`0` 비공개) + `deleted` 컬럼(`0` 미삭제·`1` 삭제) | 뉴스 삭제 기능은 단계별 범위 밖(향후 개선). 향후 도입 시 확정하고, `Scrap` 등 연관 데이터 정리 정책도 함께 정한다 |
| 뉴스 | `News.news_issue_date`가 `NULL`인 뉴스의 정렬·필터 기준 | 향후 과제 |
| 뉴스 | URL 정규화(스킴·호스트 소문자화, `utm_*` 등 트래킹 쿼리 파라미터 제거) 도입 시점과 '정규화 URL' 컬럼 | 2026-12-17 사용자 확정으로 MVP는 원문 URL을 가공 없이 저장·비교하고 정규화는 향후 과제로 분리(`FR-RSS-002`, `RV-007`·`RV-037`). 도입 시 `normalized_url` 유니크 컬럼을 추가해 그 값으로 중복 판별 |
| 뉴스레터 | 발행 회차의 제목·상태 등 추가 속성 필요 여부, 회차 삭제 정책(회차 삭제 유스케이스 없음) | 미정. `NewsLetterArchiveNews.archive_id`는 모듈 내부 FK이므로 회차 삭제 시 선행 삭제 필요 |
| 수집 이력 | `RssCollectingLog.elapsed_time`의 단위(밀리초(ms) 등) | 구현 단계에서 확정 |
| 초기 데이터 | `Topic`·`Role`의 업무 식별자를 API·화면 식별자로 노출할지 여부(내부 참조는 `topic_id`·`role_id` 사용) | Topic API 필드는 `topicCode`로 확정(2026-12-25; 뉴스 주제 목록 응답 `topicCode`, RSS 출처 목록 응답 `topicCode`). DB 컬럼은 `Topic.topic_code`, 내부 참조는 `topic_id`를 사용한다. Role의 `role_code`는 API·화면에 노출하지 않는다(2026-12-26 확정). |
| RSS 수집 설정 | 전역 RSS 수집 주기(`intervalHours`)·수집 시작 시각(`startAt`)의 저장 위치(테이블/컬럼) | 2026-12-26 결정으로 수집 주기 관련 정보는 아직 데이터베이스에 저장하지 않는다. 저장이 필요해지면 저장 위치를 확정한다(`FR-RSS-002`, `UC-RSS-006`). SC-01 (B) 확정으로 수집 주기 설정은 1단계로 이동했다. MVP 스케줄러의 수집 주기 초기값은 2026-12-28 PR #30 후속 코멘트로 확정했다 — 애플리케이션 기동으로부터 1시간 후 첫 수집, 이후 24시간 주기(DB에 저장하지 않고 애플리케이션 설정의 초기값으로 운영, `docs/01-planning/project-scope.md` 3.4절) |
| 운영 | 장기 이력 로그의 데이터 보관 주기·파티셔닝 적용 시점 | 운영 단계 검토(5.4절) |
