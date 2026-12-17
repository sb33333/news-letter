# DevLetter 데이터베이스 설계서
(Database Design)

- 문서 단계: 설계
- 문서 상태: 작성 중
- 최근 변경: 2026-12-17 URL 정규화 적용 시점 확정(RV-037) — `News.url`은 수집된 원문 URL을 가공 없이 저장·비교하고, URL 정규화는 향후 과제로 분리해 도입 시 '정규화 URL' 컬럼을 추가하는 계획으로 정리(6장) / 2026-12-17 PR #14 사용자 결정 반영 — 로그인·인증 코드 이력 보존 확정, `RssCollectingLog` 수집 건수·소요 시간 컬럼 추가, `Scrap.news_id`·`Comment.parent_comment_id` FK 전환과 이력·로그 테이블 스냅샷 원칙 정리, `NewsLetterLog` 유일성 미적용·`archive_id` 인덱스, 로그인 잠금 판정 기준(`last_failed_at`), 인증 코드 발급 횟수 산정 방식, `NewsLetterArchive` 회차 속성·발송 뉴스 건수 기준, 뉴스 삭제 상태 미도입, 인덱스 보완 및 6장 미결 과제 정리 / 2026-12-17 정합성 검토 보완 — `RssResource`의 `topic_id` 컬럼 누락 추가, AuthCode 용어를 인증 코드로 통일 / 2026-12-17 데이터베이스 설계서 초안 작성 — 설계 개요 및 아키텍처 원칙, 도메인별 엔티티 관계 요약, 엔티티 상세 명세(컬럼·타입·제약조건), 유니크 제약조건 및 인덱스 설계, 삭제 및 데이터 보존 정책
- 관련 문서: `docs/02-analysis/requirements-specification.md`, `docs/03-design/architecture.md`

## 1. 설계 개요 및 아키텍처 원칙

### 1.1 프로젝트 및 아키텍처 기준
- **대상 시스템**: DevLetter (개발자·IT 종사자 대상 RSS 기반 IT 뉴스 큐레이션 및 정기 이메일 뉴스레터 서비스)
- **아키텍처**: 단일 배포 단위 기반 모듈러 모놀리스(Modular Monolith)
- **목표 DBMS 기준**: Oracle RDB / JPA 기반 영속화 모델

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

---

## 2. 도메인별 엔티티 관계 요약

### 2.1 User 도메인
- `User` (1) ── (N) `UserRole` (N) ── (1) `Role`: 회원과 역할의 다대다 해소 매핑
- `User` (1) ── (1) `LoginStatus`: 회원별 실시간 로그인 실패 횟수 및 마지막 실패 일시 상태 관리
- `User` (1) ── (N) `LoginLog`: 로그인 시도마다 1행씩 적재되는 순수 감사/보안 이력 (비FK 스냅샷 참조)
- `User` (1) ── (N) `AuthCode`: 관리자 2차 로그인 인증 코드 발급·만료·사용 이력 (비FK 스냅샷 참조)

### 2.2 Topic 도메인
- `Topic`: 사전 정의 뉴스 주제 마스터 (`RssResource`, `News`에서 `topic_id` 스냅샷 참조)

### 2.3 Rss 도메인
- `RssResource` (1) ── (N) `RssCollectingLog`: RSS 출처별 피드 수집 실행 및 실패 이력 (비FK 스냅샷 참조)
- `RssResource` ──> `Topic`: 기본 뉴스 주제 식별자(`topic_id`) 스냅샷 참조

### 2.4 News 도메인
- `News` (1) ── (N) `Scrap`: 회원별 뉴스 스크랩 매핑 (`Scrap.news_id`는 모듈 내부 FK)
- `News` ──> `RssResource`, `Topic`: 출처 식별자(`rss_resource_id`) 및 주제 식별자(`topic_id`) 스냅샷 참조(비FK)
- `Scrap` ──> `User`: 회원 식별자(`user_id`) 스냅샷 참조(비FK)
- `Scrap` ── `News`: 뉴스 식별자(`news_id`) 모듈 내부 FK 참조

### 2.5 NewsLetter 도메인
- `Subscription` ──> `User`: 회원별 뉴스레터 구독/수신 동의 상태 (`user_id` 스냅샷 참조)
- `NewsLetterArchive` (1) ── (N) `NewsLetterArchiveNews`: 발송 회차 메타데이터와 회차별 발송 뉴스(최신 공개 10건 및 노출 순서) 분리 관리
- `NewsLetterArchiveNews` ──> `News`: 발송 시점 기준 선택된 뉴스 식별자(`news_id`) 스냅샷 보관
- `NewsLetterLog` ──> `NewsLetterArchive`, `User`: 회차별·회원별 메일 발송 결과(성공/실패, 실패 사유) 이력

### 2.6 Community 도메인 (MVP 제외 · 향후 확장 경계)
- `Comment`: 뉴스 댓글 및 대댓글(`parent_comment_id`는 `Comment` 자기 참조 모듈 내부 FK), 작성자(`user_id`) 및 뉴스(`news_id`) 스냅샷 참조(비FK)

---

## 3. 엔티티 상세 명세 (컬럼 · 타입 · 제약조건)

> **타입 표기 기준**: 논리 타입(`long`, `문자열(N)`, `number`, `number(1)`, `timestamp`)은 Oracle RDB 기준 `NUMBER(19)`, `VARCHAR2(N)`(본문 확장 시 `CLOB`), `NUMBER`, `NUMBER(1)`(0: false / 1: true), `TIMESTAMP`에 대응한다.

### 3.1 User 도메인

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
| `role_id` | 역할 식별자 | `long` | `PK` |
| `role_desc` | 역할 설명/명칭 | `문자열(100)` | `NOT NULL` |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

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

### 3.2 Topic 도메인

#### `Topic` (뉴스 주제 마스터)
| 컬럼명 | 설명 | 데이터 타입 | 제약조건 / 비고 |
| :--- | :--- | :--- | :--- |
| `topic_id` | 뉴스 주제 식별자 | `long` | `PK` |
| `topic_desc` | 뉴스 주제 설명/명칭 | `문자열(100)` | `NOT NULL` |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

---

### 3.3 Rss 도메인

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
| `elapsed_time` | 수집 소요 시간 | `number` | `NULL` 허용 (소요 시간 단위는 구현 단계에서 확정, 6장) |
| `created_at` | 수집 실행 일시 | `timestamp` | `NOT NULL` |

---

### 3.4 News 도메인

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
| `news_issue_date` | 뉴스 발행일시 | `timestamp` | `NULL` 허용 (원문 시간 정보 부재 시 일자 기준 저장). `NULL` 값의 정렬·필터 기준은 향후 과제(6장) |
| `url` | 원문 URL | `문자열(200)` | `NOT NULL`, `UNIQUE` (수집된 원문 URL을 가공 없이 그대로 저장하고 그 문자열로 중복을 판별한다. URL 정규화는 MVP 범위에서 제외한 향후 과제이며, 도입 시 '정규화 URL' 컬럼을 추가해 그 값으로 비교한다 — 6장, `FR-RSS-002`, `RV-037`) |
| `status` | 공개 여부 | `number(1)` | `NOT NULL` (`1`: 공개/PUBLISHED, `0`: 비공개). 뉴스 삭제는 MVP 제외이며, 삭제 상태를 도입할 때 `status` 값 확장(`2`: 삭제) 또는 `deleted` 컬럼 추가 방식을 검토한다(6장) |
| `created_at` | 생성일시 | `timestamp` | `NOT NULL` |
| `updated_at` | 수정일시 | `timestamp` | `NOT NULL` |

> **뉴스 삭제 (MVP 제외)**: `News`의 삭제 기능은 MVP 범위에서 제외하고 공개/비공개 상태로 운영한다(`FR-NEWS-002`, `docs/01-planning/project-scope.md` 3.2). 삭제 상태를 도입할 때는 상태 표기 방식(`status` 3값 또는 `status` + `deleted` 컬럼)과 `Scrap` 등 연관 데이터 정리 정책을 함께 정한다(6장).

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

### 3.5 NewsLetter 도메인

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

> **회차 속성 (2026-12-17 확정)**: `created_at`은 회차 레코드 생성일시이며, 실제 발송 일시는 회원별 발송 이력(`NewsLetterLog.created_at`)으로 확인한다. 회차 제목·상태 등 추가 속성의 필요 여부와 회차 삭제 정책(회차 삭제 유스케이스 없음)은 정해지지 않아 6장 미결 과제로 둔다.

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

### 3.6 Community 도메인 (MVP 제외 · 향후 확장)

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

> **댓글 비공개 처리 정보 (미결)**: `FR-COMMENT-005`·`UC-COMMENT-006`은 비공개 댓글 목록에 비공개 처리일·비공개 처리 사유를 출력하므로 두 값을 저장해야 하지만, `Comment` 컬럼으로 둘지 별도 비공개 처리 이력 엔티티로 관리할지는 정해지지 않았다. 댓글 기능은 MVP 제외이며, 도입 시 6장 미결 과제를 확정한다.

---

## 4. 유니크 제약조건 및 인덱스 설계

### 4.1 유니크 제약조건 (`UNIQUE`) 요약
| 테이블 | 대상 컬럼 | 설계 목적 |
| :--- | :--- | :--- |
| `User` | `(email)` | 활성 계정 간 동일 이메일 중복 가입 방지 (탈퇴 시 물리 삭제로 재가입 허용) |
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
| **향후 확장 보존** | `Comment` (`Community` 모듈, MVP 제외) | 데이터 유지 (비FK `user_id` 스냅샷만 보관) | 회원 정보 매핑 불가 시 화면에 `'탈퇴한 회원'`으로 표시 |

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

## 6. 미결 과제 및 후속 확정 사항

2026-12-17 PR #14 코멘트 결정에서 확정하지 않고 남긴 사항과, 앞선 검토에서 "향후 과제"로 미뤄 둔 설계 항목을 모아 추적한다.

| 구분 | 미결 사항 | 현재 상태 |
| :--- | :--- | :--- |
| 댓글 | 비공개 처리 정보(비공개 처리일·비공개 처리 사유) 저장 위치 — `Comment` 컬럼 추가 vs 별도 비공개 처리 이력 엔티티 | 저장 필요성은 확정(`FR-COMMENT-005`, `UC-COMMENT-006`). 저장 위치는 미결이며 댓글 기능 도입 시 확정 |
| 뉴스 | 삭제 상태 표기 방식 — `status` 3값(`0` 공개·`1` 비공개·`2` 삭제) vs `status` 2값 + `deleted` 컬럼(`0` 미삭제·`1` 삭제) | 뉴스 삭제 기능은 MVP 제외. 향후 도입 시 확정하고, `Scrap` 등 연관 데이터 정리 정책도 함께 정한다 |
| 뉴스 | `News.news_issue_date`가 `NULL`인 뉴스의 정렬·필터 기준 | 향후 과제 |
| 뉴스 | URL 정규화(스킴·호스트 소문자화, `utm_*` 등 트래킹 쿼리 파라미터 제거) 도입 시점과 '정규화 URL' 컬럼 | 2026-12-17 사용자 확정으로 MVP는 원문 URL을 가공 없이 저장·비교하고 정규화는 향후 과제로 분리(`FR-RSS-002`, `RV-007`·`RV-037`). 도입 시 `normalized_url` 유니크 컬럼을 추가해 그 값으로 중복 판별 |
| 뉴스레터 | 발행 회차의 제목·상태 등 추가 속성 필요 여부, 회차 삭제 정책(회차 삭제 유스케이스 없음) | 미정. `NewsLetterArchiveNews.archive_id`는 모듈 내부 FK이므로 회차 삭제 시 선행 삭제 필요 |
| 수집 이력 | `RssCollectingLog.elapsed_time`의 단위(밀리초(ms) 등) | 구현 단계에서 확정 |
| 초기 데이터 | `Topic`(초기 뉴스 주제 목록)과 `Role`(기본 역할 목록)의 실제 항목·명칭 | 미정의. 향후 과제로 추적하며 확정 시 설계서·요구사항의 초기 데이터 항목에 반영. `Role.role_desc`는 레코드 설명문이므로 `UNIQUE` 제약을 두지 않는다 |
| 운영 | 장기 이력 로그의 데이터 보관 주기·파티셔닝 적용 시점 | 운영 단계 검토(5.4절) |

