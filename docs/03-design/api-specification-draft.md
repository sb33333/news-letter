# DevLetter API 명세서 초안
(API Specification Draft)

- 문서 단계: 설계
- 문서 상태: 초안
- 기준일: 2026-12-25
- 최근 변경: 2026-12-25 제공된 사용자·RSS·뉴스·뉴스레터 엔드포인트, 오류 코드 및 페이징 규약 반영
- 관련 문서: `docs/03-design/api-specification.md`, `docs/03-design/architecture.md`, `docs/02-analysis/use-case-list.md`, `docs/02-analysis/use-case-specification.md`

> 이 문서는 기존 `api-specification.md`를 변경하지 않고 새로 작성하는 구조 초안이다. 기존 명세에 기재된 엔드포인트를 목록으로 옮겼으며, 인증 방식·역할·필드·세부 상태 코드 등 미확정 사항은 확정값으로 간주하지 않는다. `[확인 필요]` 항목은 설계 결정 후 갱신한다.

## 목차

1. [문서 메타데이터 및 버전/기준일](#1-문서-메타데이터-및-버전기준일)
2. [설계 범위 및 비-API 경계](#2-설계-범위-및-비-api-경계)
3. [인증·인가 및 역할 매트릭스](#3-인증인가-및-역할-매트릭스)
4. [공통 규약](#4-공통-규약)
5. [엔드포인트 개요표](#5-엔드포인트-개요표)
6. [엔드포인트 상세 명세](#6-엔드포인트-상세-명세)

## 1. 문서 메타데이터 및 버전/기준일

| 항목 | 내용 |
|---|---|
| 문서명 | DevLetter API 명세서 |
| 문서 버전 | 초안 0.1 |
| API 버전 | `[확인 필요: URL 또는 헤더 버전 관리 여부]` |
| 기준일 | 2026-12-25 |
| 문서 상태 | 초안 |
| 담당자 | `[확인 필요]` |

### 변경 이력

| 문서 버전 | 일자 | 변경 내용 |
|---|---|---|
| 초안 0.1 | 2026-12-25 | 문서 구조와 기존 초안에 기재된 엔드포인트 목록 구성 |

## 2. 설계 범위 및 비-API 경계

### 2.1 설계 범위

- DevLetter의 클라이언트가 호출하는 HTTP API의 경로, 메서드, 인증·인가, 요청·응답, 오류 규칙을 정의한다.
- 회원 및 관리자 인증, 회원 관리, 뉴스 주제 조회, RSS 출처 관리, RSS 수집 설정·현황 조회를 현재 초안의 대상 후보로 둔다.
- 엔드포인트의 실제 제공 여부와 MVP 포함 여부는 요구사항 및 유스케이스와 대조해 확정한다.

### 2.2 비-API 경계

- 스케줄러·배치가 수행하는 RSS 수집 및 이메일 발송의 내부 실행 방식은 HTTP API 명세 범위에 포함하지 않는다. 단, 해당 작업을 제어하거나 상태를 조회하는 API가 확정되면 외부 계약만 이 문서에 기술한다.
- 모듈 내부 인터페이스, 데이터베이스 스키마, 트랜잭션 및 배포 구성은 각각 아키텍처·데이터베이스 설계 문서에서 다룬다.
- Community 등 MVP 제외 기능은 범위 확정 전까지 엔드포인트로 확정하지 않는다.

## 3. 인증·인가 및 역할 매트릭스

### 3.1 인증·인가 원칙

- 역할 코드는 아키텍처 문서 기준으로 `USER`, `CONTENT_ADMIN`, `INFRA_ADMIN`을 사용한다.
- 인증 수단(세션 또는 토큰), 쿠키/헤더 전달 방식, 만료·갱신·로그아웃 동작은 `[확인 필요]`이다.
- 관리자 2차 인증의 challenge 전달 방식과 인증 코드 소비 시점은 `[확인 필요]`이다.
- 인증 실패는 `401`, 인증된 사용자의 권한 부족은 `403`으로 구분한다(아키텍처 문서의 공통 오류 정책).

### 3.2 역할 매트릭스

| 기능 | 비인증 | USER | CONTENT_ADMIN | INFRA_ADMIN | 비고 |
|---|---:|---:|---:|---:|---|
| 회원 가입·로그인 | 허용 후보 | 해당 없음 | 확인 필요 | 확인 필요 | 관리자 계정 생성 정책 확인 필요 |
| 본인 정보 수정·탈퇴·로그아웃 | 거부 | 허용 후보 | 확인 필요 | 확인 필요 | 관리자 계정에도 동일 정책인지 확인 필요 |
| 관리자 2차 인증·로그인 | 인증 절차 | 해당 없음 | 허용 후보 | 허용 후보 | 역할별 접근 정책 확인 필요 |
| 일반 회원 목록 조회 | 거부 | 거부 | 확인 필요 | 확인 필요 | 기존 초안에는 관리자 기능으로 기재 |
| 뉴스 주제 목록 조회 | 허용 후보 | 허용 후보 | 허용 후보 | 허용 후보 | 공개 조회 여부 확인 필요 |
| RSS 출처 등록·수정·활성화·삭제 | 거부 | 거부 | 확인 필요 | 확인 필요 | 역할별 책임 확정 필요 |
| RSS 수집 설정 변경 | 거부 | 거부 | 확인 필요 | 확인 필요 | 인프라 관리자 전용 여부 확인 필요 |
| RSS 수집 현황 조회 | 거부 | 거부 | 허용 후보 | 허용 후보 | 기존 초안에는 콘텐츠·인프라 관리자 모두 가능하다고 기재 |
| 뉴스 목록·상세 조회 | 허용 후보 | 허용 후보 | 허용 후보 | 허용 후보 | 공개 뉴스만 조회하는 API로 기재 |
| 뉴스 관리·공개 상태 변경 | 거부 | 거부 | 확인 필요 | 확인 필요 | 관리자 역할 확인 필요 |
| 뉴스 스크랩 등록·취소·목록 조회 | 거부 | 허용 후보 | 확인 필요 | 확인 필요 | 본인 스크랩 기준 |
| 뉴스레터 구독 설정 변경 | 거부 | 허용 후보 | 확인 필요 | 확인 필요 | 본인 설정 기준 |
| 뉴스레터 수신 거부 화면·처리 | 토큰 기반 허용 후보 | 해당 없음 | 해당 없음 | 해당 없음 | 토큰 검증 및 화면 응답 방식 확인 필요 |

> 표의 `허용 후보`는 기존 설계 초안의 내용 또는 기능 성격을 바탕으로 둔 검토 대상이며 확정 권한이 아니다.

## 4. 공통 규약

### 4.1 요청·응답 기본 형식

- Base URL: `[확인 필요]`
- API 버전 경로 또는 헤더: `[확인 필요]`
- 요청·응답 미디어 타입 및 문자 인코딩: `[확인 필요]` (JSON 사용 여부 포함)
- 필드 네이밍 규칙: `[확인 필요]` (기존 초안에 `created_at`, `createdAt`이 혼재)
- 알 수 없는 필드, 생략 필드, `null` 값 처리: `[확인 필요]`

### 4.2 날짜·시간 및 식별자

- 날짜·시간 형식, 시간대, 정밀도: `[확인 필요]`
- 식별자 표현 형식과 경로 변수 규칙: `[확인 필요]`

### 4.3 페이지네이션·정렬·필터

- 요청 필드: `pageNo`, `pageSize`를 사용한다. 페이지 번호 시작값, 기본·최대 페이지 크기는 `[확인 필요]`이다.
- 정렬 필드 허용 목록, 방향 표현 및 기본 정렬: `[확인 필요]`
- 필터 조건과 복수 조건 조합 방식: `[확인 필요]`
- 목록 응답 메타데이터는 아래 구조를 사용한다.

| 필드 | 타입 | 설명 |
|---|---|---|
| `elements` | `List<?>` | 표시할 정보 목록 |
| `currentPage` | `number` | 현재 페이지 번호 |
| `pageSize` | `number` | 한 페이지에 출력할 `elements`의 개수 |
| `totalCount` | `number` | 전체 원소 개수 |

### 4.4 HTTP 상태 코드 및 오류 응답

아키텍처 문서의 오류 정책을 기준으로 HTTP 상태 코드를 사용하고, JSON의 `code`에는 아래 문자열 오류 코드를 담는다. HTTP 상태와 본문 오류 코드는 함께 반환한다.

- 공통 오류 응답 예시:

```json
{
  "code": "INVALID_INPUT",
  "message": "입력값을 확인해 주세요.",
  "timestamp": "2026-12-24T11:28:00Z",
  "traceId": "8f3c2a1b9d4e",
  "errors": [
    {
      "field": "passwd",
      "reason": "비밀번호 정책을 만족하지 않습니다."
    }
  ]
}
```

| 필드 | 타입 | 설명 |
|---|---|---|
| `code` | 문자열 | UPPER_SNAKE_CASE 오류 코드 |
| `message` | 문자열 | 민감한 내용을 포함하지 않는 오류 메시지 |
| `timestamp` | 문자열(timestamp) | 오류 발생 일시. UTC `Z` 기준 |
| `traceId` | 문자열 | 요청 추적 식별자. 헤더 연동 규칙은 `[확인 필요]` |
| `errors` | 객체 배열 | 필드별 오류 상세. 각 객체는 `field`, `reason`을 포함 |

`errors`를 필드 검증 오류가 없는 응답에서 생략할지 빈 배열로 반환할지는 `[확인 필요]`이다. JSON에 HTTP 숫자 상태 코드를 별도 필드로 중복 기재하지 않고, HTTP 응답 상태 코드와 문자열 `code`를 함께 사용한다.

### 대표 오류 코드

| 오류 코드 | HTTP 상태 | 설명 |
|---|---:|---|
| `INVALID_INPUT` | `400` | 입력값이 정책에 어긋나거나 형식이 유효하지 않음 |
| `AUTHENTICATION_FAILED` | `401` | 계정 정보가 없거나 비밀번호가 일치하지 않음 |
| `AUTHENTICATION_BLOCKED` | `401` | 로그인 차단 상태 |
| `UNAUTHENTICATED` | `401` | 인증되지 않음 |
| `UNAUTHORIZED` | `403` | 인가되지 않음 |
| `RESOURCE_MISSING` | `404` | 요청한 자원이 없음 |
| `DUPLICATED` | `409` | 중복됨 |
| `INTERNAL_ERROR` | `500` | 서버 오류 |
| `SERVICE_UNAVAILABLE` | `503` | 서비스를 일시적으로 사용할 수 없음 |

도메인별 대표 코드:

- User: `INVALID_INPUT`, `AUTHENTICATION_FAILED`, `AUTHENTICATION_BLOCKED`, `UNAUTHENTICATED`, `UNAUTHORIZED`
- Rss: `INVALID_INPUT`, `DUPLICATED`
- News: `RESOURCE_MISSING`, `UNAUTHORIZED`
- NewsLetter: `[대표 코드 확인 필요]`

- 오류 응답에 내부 예외·민감 정보를 노출하지 않는다.

### 4.5 운영 및 보안 규약

- 요청 제한·재시도·멱등성 키·타임아웃: `[확인 필요]`
- 인증 정보 및 개인정보의 로그 마스킹 기준: `[확인 필요]`
- 요청 추적 ID 전달·반환 방식: `[확인 필요]`

## 5. 엔드포인트 개요표

아래 목록은 기존 `api-specification.md`의 미검토 초안에서 추출한 항목이다. 경로와 메서드는 검토 전 후보이며, 권한은 3장의 매트릭스에서 확정한다.

| ID | 메서드 | 경로 | 기능 | 인증·역할 |
|---|---|---|---|---|
| API-001 | `POST` | `/users` | 회원 가입 | 비인증 허용 후보 |
| API-002 | `POST` | `/users/auth/login` | 회원 로그인 | 비인증 허용 후보 |
| API-003 | `PATCH` | `/users/me` | 본인 비밀번호 변경 | `USER` 후보 |
| API-004 | `POST` | `/admin/auth/code` | 관리자 2차 인증 코드 요청 | 비인증 허용 후보 |
| API-005 | `POST` | `/admin/auth/login` | 관리자 로그인 완료 | 2차 인증 절차 후보 |
| API-006 | `POST` | `/users/auth/logout` | 로그아웃 | 인증 필요 후보 |
| API-007 | `DELETE` | `/users/me` | 본인 회원 탈퇴 | `USER` 후보 |
| API-008 | `GET` | `/admin/users` | 일반 회원 목록 조회 | 관리자 역할 확인 필요 |
| API-009 | `GET` | `/topics` | 뉴스 주제 목록 조회 | 공개 여부 확인 필요 |
| API-010 | `POST` | `/rss/resources` | RSS 출처 등록 | 관리자 역할 확인 필요 |
| API-011 | `GET` | `/rss/resources` | RSS 출처 목록 조회 | 관리자 역할 확인 필요 |
| API-012 | `PATCH` | `/rss/resources/{rssResourceId}/activation` | RSS 출처 활성화 변경 | 관리자 역할 확인 필요 |
| API-013 | `PATCH` | `/rss/resources/{rssResourceId}` | RSS 출처 정보 수정 | 관리자 역할 확인 필요 |
| API-014 | `DELETE` | `/rss/resources/{rssResourceId}` | RSS 출처 삭제 | MVP 제외 후보, 범위 확인 필요 |
| API-015 | `PATCH` | `/rss/collect` | RSS 수집 주기 변경 | 관리자 역할 확인 필요 |
| API-016 | `GET` | `/rss/collect/news` | RSS 수집 현황 조회 | 콘텐츠·인프라 관리자 후보 |
| API-017 | `GET` | `/news` | 공개 뉴스 목록 조회 | 공개 허용 후보 |
| API-018 | `GET` | `/news/{newsId}` | 뉴스 상세 조회 | 공개 허용 후보 |
| API-019 | `GET` | `/admin/news` | 시스템 뉴스 목록 조회 | 관리자 역할 확인 필요 |
| API-020 | `PATCH` | `/admin/news/{newsId}` | 뉴스 공개 상태 변경 | 관리자 역할 확인 필요 |
| API-021 | `POST` | `/news/{newsId}/scrap` | 뉴스 스크랩 등록 | `USER` 후보 |
| API-022 | `DELETE` | `/news/{newsId}/scrap` | 뉴스 스크랩 취소 | `USER` 후보 |
| API-023 | `GET` | `/news/scrap` | 본인 스크랩 뉴스 목록 조회 | `USER` 후보 |
| API-024 | `PATCH` | `/newsletter/subscription` | 뉴스레터 구독 여부 변경 | `USER` 후보 |
| API-025 | `GET` | `/newsletter/unsubscribe` | 구독 취소 확인 화면 조회 | 토큰 기반 후보 |
| API-026 | `PATCH` | `/newsletter/unsubscribe` | 뉴스레터 구독 취소 | 토큰 기반 후보 |

## 6. 엔드포인트 상세 명세

아래 양식은 엔드포인트 명세의 공통 작성 템플릿이다. 제공된 내용이 있는 항목은 뒤에 기입했고, 정보가 없는 항목은 별도로 확정한다.

### 상세 명세 작성 양식

#### `[API-ID] 기능명`

| 항목 | 내용 |
|---|---|
| 메서드 / 경로 | `[HTTP method] [path]` |
| 목적 | `[처리 목적]` |
| 인증 | `[필요 여부 및 인증 방식]` |
| 허용 역할 | `[역할 코드]` |
| 멱등성 | `[보장 여부 및 기준]` |

**Path parameters**

| 이름 | 타입 | 필수 | 제약 | 설명 |
|---|---|---:|---|---|
| 해당 없음 또는 항목 |  |  |  |  |

**Query parameters**

| 이름 | 타입 | 필수 | 기본값·제약 | 설명 |
|---|---|---:|---|---|
| 해당 없음 또는 항목 |  |  |  |  |

**Headers**

| 이름 | 필수 | 설명 |
|---|---:|---|
| 해당 없음 또는 항목 |  |  |

**Request body**

| 필드 | 타입 | 필수 | 제약 | 설명 |
|---|---|---:|---|---|
| 해당 없음 또는 항목 |  |  |  |  |

**Responses**

| HTTP 상태 | 조건 | 응답 필드 또는 공통 오류 |
|---|---|---|
| 성공 상태 | 성공 조건 | `[응답 스키마]` |
| 오류 상태 | 오류 조건 | `[공통 오류 스키마 및 오류 코드]` |

**요청 예시**

```http
[확정 후 작성]
```

**성공 응답 예시**

```json
{}
```

**검증 및 상태 변화**

- `[입력 검증, 권한 검사, 상태 전이 또는 부수 효과]`

**관련 유스케이스**

- `[유스케이스 ID 및 문서 링크]`

### 엔드포인트별 상세 항목

- [API-001 회원 가입](#api-001-회원-가입)
- [API-002 회원 로그인](#api-002-회원-로그인)
- [API-003 본인 비밀번호 변경](#api-003-본인-비밀번호-변경)
- [API-004 관리자 2차 인증 코드 요청](#api-004-관리자-2차-인증-코드-요청)
- [API-005 관리자 로그인 완료](#api-005-관리자-로그인-완료)
- [API-006 로그아웃](#api-006-로그아웃)
- [API-007 본인 회원 탈퇴](#api-007-본인-회원-탈퇴)
- [API-008 일반 회원 목록 조회](#api-008-일반-회원-목록-조회)
- [API-009 뉴스 주제 목록 조회](#api-009-뉴스-주제-목록-조회)
- [API-010 RSS 출처 등록](#api-010-rss-출처-등록)
- [API-011 RSS 출처 목록 조회](#api-011-rss-출처-목록-조회)
- [API-012 RSS 출처 활성화 변경](#api-012-rss-출처-활성화-변경)
- [API-013 RSS 출처 정보 수정](#api-013-rss-출처-정보-수정)
- [API-014 RSS 출처 삭제](#api-014-rss-출처-삭제)
- [API-015 RSS 수집 주기 변경](#api-015-rss-수집-주기-변경)
- [API-016 RSS 수집 현황 조회](#api-016-rss-수집-현황-조회)
- [API-017 공개 뉴스 목록 조회](#api-017-공개-뉴스-목록-조회)
- [API-018 뉴스 상세 조회](#api-018-뉴스-상세-조회)
- [API-019 뉴스 목록 조회](#api-019-뉴스-목록-조회)
- [API-020 뉴스 공개 상태 변경](#api-020-뉴스-공개-상태-변경)
- [API-021 뉴스 스크랩 등록](#api-021-뉴스-스크랩-등록)
- [API-022 뉴스 스크랩 취소](#api-022-뉴스-스크랩-취소)
- [API-023 본인 스크랩 뉴스 목록 조회](#api-023-본인-스크랩-뉴스-목록-조회)
- [API-024 뉴스레터 구독 여부 변경](#api-024-뉴스레터-구독-여부-변경)
- [API-025 뉴스레터 구독 취소 화면 조회](#api-025-뉴스레터-구독-취소-화면-조회)
- [API-026 뉴스레터 구독 취소](#api-026-뉴스레터-구독-취소)

> 인증 방식·역할 매트릭스의 `확인 필요` 표시는 권한 세부 결정을 남긴 것이다. 아래 응답 및 요청 필드는 제공된 내용에 따라 기입했다.

### API-001 회원 가입

- `POST /users`

요청: `email`(문자열, 이메일), `passwd`(문자열, 비밀번호), `subscribe`(boolean, 뉴스레터 구독 여부)

응답: `201` 가입 성공 — `userId`(long), `createdAt`(timestamp); `400` 비밀번호 정책 위반(`INVALID_INPUT`); `409` 이메일 중복(`DUPLICATED`)

### API-002 회원 로그인

- `POST /users/auth/login`

요청: `email`(문자열), `passwd`(문자열)

응답: `200` 로그인 성공 — `userId`(long), `attemptAt`(timestamp); `401` 회원 정보 없음·비밀번호 불일치(`AUTHENTICATION_FAILED`), 로그인 차단(`AUTHENTICATION_BLOCKED`) — 오류 상세 `cause`(문자열)

### API-003 본인 비밀번호 변경

- `PATCH /users/me`

요청: `passwd`(문자열, 현재 비밀번호), `newPasswd`(문자열, 신규 비밀번호)

응답: `200` 수정 성공 — `userId`(long), `updatedAt`(timestamp); `400` 현재 비밀번호 불일치·신규 비밀번호 정책 위반·이전 비밀번호와 동일 — `cause`(문자열)

### API-004 관리자 2차 인증 코드 요청

- `POST /admin/auth/code`

요청: `email`(문자열), `passwd`(문자열)

응답: `200` 1차 인증 성공 — `challengeCode`(문자열, 임시 토큰); `400` 회원 정보 없음 또는 비밀번호 불일치; `401` 로그인 차단; `429` 직전 발급 후 30초 미경과 또는 최근 10분 발급 횟수 5회 도달

### API-005 관리자 로그인 완료

- `POST /admin/auth/login`

요청: `email`(문자열), `authCode`(문자열, 이메일로 발송된 2차 인증 코드)

응답: `200` 로그인 성공 — `userId`(long), `attemptAt`(timestamp); `401` 회원 정보 없음·로그인 차단·인증 코드 불일치·인증 코드 만료

### API-006 로그아웃

- `POST /users/auth/logout`

요청: 없음

응답: `200` 로그아웃 성공; `401` 미인증 상태

### API-007 본인 회원 탈퇴

- `DELETE /users/me`

요청: `passwd`(문자열)

응답: `200` 탈퇴 성공 — `deletedAt`(timestamp); `401` 비밀번호 불일치; `404` 회원 정보 없음

### API-008 일반 회원 목록 조회

- `GET /admin/users`

Query: `pageNo`(number), `pageSize`(number)

응답: `200` 회원 목록 — 각 원소에 `email`(문자열), `createdAt`(timestamp), `subscribe`(boolean); `401` 미인증; `403` 권한 부족

### API-009 뉴스 주제 목록 조회

- `GET /topics`

요청: 없음

응답: `200` 주제 목록 — `code`(문자열), `topicDesc`(문자열)

### API-010 RSS 출처 등록

- `POST /rss/resources`

요청: `url`(문자열, RSS 주소), `topicCode`(문자열, 뉴스 주제 코드)

응답: `201` 등록 성공 — `rssResourceId`(long), `createdAt`(timestamp); `400` URL 형식 오류; `401` 미인증; `403` 권한 부족; `409` URL 중복. 서버가 `topicCode`를 `topicId`로 변환한다.

### API-011 RSS 출처 목록 조회

- `GET /rss/resources`

Query: `pageNo`(number), `pageSize`(number), `sortBy`(문자열), `sortDir`(number, 0 오름차순·1 내림차순)

응답: `200` 목록 — `rssResourceId`(long), `url`(문자열), `topicId`(long), `active`(boolean), `createdAt`·`updatedAt`(timestamp), `collectedCount`(number); `401` 미인증; `403` 권한 부족

### API-012 RSS 출처 활성화 변경

- `PATCH /rss/resources/{rssResourceId}/activation`

Path: `rssResourceId` (RSS 출처 식별자)

요청: `active`(boolean)

응답: `200` 수정 성공 — `updatedAt`(timestamp), `rssResourceId`(long), `active`(boolean); `401` 미인증; `403` 권한 부족

### API-013 RSS 출처 정보 수정

- `PATCH /rss/resources/{rssResourceId}`

Path: `rssResourceId` (RSS 출처 식별자)

요청: `url`(문자열), `code`(문자열, 뉴스 주제 코드)

응답: `200` 수정 성공 — `rssResourceId`(long), `updatedAt`(timestamp); `400` URL 형식 오류; `401` 미인증; `403` 권한 부족; `404` RSS 출처 없음; `409` URL 중복. 주제 코드를 서버에서 주제 식별자로 변환하는 설명은 기존 초안에 등록 API 기준으로 기재되어 있어 수정 API 적용 여부는 `[확인 필요]`이다.

### API-014 RSS 출처 삭제

- `DELETE /rss/resources/{rssResourceId}`

Path: `rssResourceId` (RSS 출처 식별자)

기존 초안에 “삭제 상태로 수정” 및 “MVP 제외”로 기재됨. 제공된 내용에 응답·오류 명세는 없음.

### API-015 RSS 수집 주기 변경

- `PATCH /rss/collect`

요청: `intervalHours`(number(3), 시간 단위, 최소 0·최대 200), `startAt`(timestamp)

응답: `200` 변경 성공 — `intervalHours`(number(3)), `startAt`(timestamp); `400` 유효하지 않은 시간 값; `401` 미인증; `403` 권한 부족

### API-016 RSS 수집 현황 조회

- `GET /rss/collect/news`

Query: `sortBy`(문자열), `sortDir`(number, 0 오름차순·1 내림차순), `pageNo`(number), `pageSize`(number)

응답: `200` 수집 현황 목록 — `url`(문자열), `createdAt`(timestamp), `success`(boolean), `collectedCount`(number), `causeOfFailure`(문자열), `elapsedTime`(number); `401` 미인증; `403` 권한 부족. 콘텐츠 관리자와 인프라 관리자가 조회 가능하다고 기재됨.

### API-017 공개 뉴스 목록 조회

- `GET /news`

Query: `topicCode`(문자열 배열, 복수 주제 코드), `pageNo`(number), `pageSize`(number), `sortBy`(문자열), `sortDir`(number, 0 오름차순·1 내림차순)

응답: `200` 공개 뉴스 목록 — `newsTitle`(문자열), `newsThumbnail`(문자열, URL), `newsSummary`(문자열), `newsIssueDate`(timestamp), `topicCode`(문자열), `scrapped`(boolean)

### API-018 뉴스 상세 조회

- `GET /news/{newsId}`

Path: `newsId` (뉴스 식별자)

응답: `200` 뉴스 상세 — `newsTitle`(문자열), `newsSummary`(문자열), `newsDetail`(문자열), `newsIssueDate`(timestamp), `url`(문자열), `scrapped`(boolean); `403` 비공개 뉴스; `404` 뉴스 없음

### API-019 뉴스 목록 조회

- `GET /admin/news`

Query: `topicCode`(문자열 배열), `pageNo`(number), `pageSize`(number), `sortBy`(문자열), `sortDir`(number(1), 0 오름차순·1 내림차순), `status`(number, 0 비공개·1 공개)

응답: `200` 뉴스 목록 — `newsTitle`(문자열), `createdAt`(timestamp, 뉴스 수집 일시), `status`(number, 0 비공개·1 공개); `401` 미인증; `403` 권한 부족

### API-020 뉴스 공개 상태 변경

- `PATCH /admin/news/{newsId}`

Path: `newsId` (뉴스 식별자)

요청: `status`(number, 0 비공개·1 공개)

응답: `200` 변경 성공 — `newsId`(long), `updatedAt`(timestamp), `status`(number); `401` 미인증; `403` 권한 부족

### API-021 뉴스 스크랩 등록

- `POST /news/{newsId}/scrap`

Path: `newsId` (뉴스 식별자); 요청 본문 없음

응답: `201` 등록 완료 또는 `200` 이미 등록되어 있음 — `scrapId`(long), `createdAt`(timestamp); `401` 미인증; `403` 권한 부족; `404` 뉴스 없음

### API-022 뉴스 스크랩 취소

- `DELETE /news/{newsId}/scrap`

Path: `newsId` (뉴스 식별자); 요청 본문 없음

응답: `200` 삭제 완료 또는 스크랩하지 않은 뉴스 — `deletedAt`(timestamp, 서버 처리 완료 시각); `401` 미인증; `403` 권한 부족

### API-023 본인 스크랩 뉴스 목록 조회

- `GET /news/scrap`

Query: `pageNo`(number), `pageSize`(number), `sortBy`(문자열), `sortDir`(number(1), 0 오름차순·1 내림차순)

응답: `200` 목록 — `newsTitle`(문자열), `newsIssueDate`(timestamp), `createdAt`(timestamp, 스크랩 등록 시각), `newsId`(long), `url`(문자열); `401` 미인증; `403` 권한 부족

### API-024 뉴스레터 구독 여부 변경

- `PATCH /newsletter/subscription`

요청: `subscribe`(boolean, true 수신 동의·false 수신 거부)

응답: `200` 변경 성공 — `userId`(long), `subscribe`(boolean), `updatedAt`(timestamp); `401` 미인증; `403` 권한 부족

### API-025 뉴스레터 구독 취소 화면 조회

- `GET /newsletter/unsubscribe`

Query: `token`(문자열, userId와 만료 시각을 포함한 payload에 HMAC 서명)

응답: `200` 구독 취소 화면 조회 — `token`(문자열); `401` 유효하지 않은 토큰

### API-026 뉴스레터 구독 취소

- `PATCH /newsletter/unsubscribe`

요청: `token`(문자열, userId와 만료 시각을 포함한 payload에 HMAC 서명)

응답: `200` 구독 취소 완료 — `userId`(long), `subscribe`(boolean, false 수신 거부), `updatedAt`(timestamp)
