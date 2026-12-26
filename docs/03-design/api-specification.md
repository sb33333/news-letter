# DevLetter API 명세서
(API Specification)

- 문서 단계: 설계
- 문서 상태: 작성 중
- 기준일: 2026-12-26
- 최근 변경: 2026-12-26 초안(draft)이 추가되어 문서 상태를 `작성 예정`에서 `작성 중`으로 갱신하고 머리말을 `## 작성 현황`으로 정리, 초안 오탈자 2건 정정, `api-specification-draft.md` 채택·이 문서 삭제 예정 결정 반영
- 관련 문서: `docs/02-analysis/use-case-list.md`, `docs/02-analysis/use-case-specification.md`, `docs/03-design/api-specification-draft.md`

## 작성 현황

REST API 목록(엔드포인트, 요청·응답 형식, 오류 코드)과 인증·권한 규칙 등 API 설계 내용을 작성 중이며, 아래 초안(draft)은 작성 중인 내용입니다.

`docs/03-design/api-specification-draft.md`의 초안 내용이 확정되면 그 문서를 API 명세서로 채택하고, 이 문서와 아래 옛 초안(draft)은 삭제할 예정입니다(2026-12-26 결정). 그때까지 이 문서의 옛 초안은 수정하지 않고 유지합니다.



## 초안(draft)
### 아래 내용은 수정될 수 있으므로 정합성 검토 대상이 아님.
---
 /users POST
회원 레코드를 생성한다.

요청
	필드명 | 타입 | 설명
	email | 문자열 | 이메일
	passwd | 문자열 | 비밀번호
	subscribe | boolean | 뉴스레터 구독 여부


응답
회원 가입 성공(201)
	필드명 | 타입 | 설명
	userId | long | 회원 식별키
	created_at | timestamp | 생성일시

비밀번호 입력값이 정책에 맞지 않음(400)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 원인 설명
이미 회원 등록된 이메일 주소를 입력(409)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 원인 설명

---
 /users/auth/login POST
회원을 인증한다.

요청
필드명 | 타입 | 설명
email | 문자열 | 이메일
passwd | 문자열 | 비밀번호
 
응답

로그인 성공 (200)
	필드명 | 타입 | 설명
	userId | long | 회원 식별자
	attempt_at | timestamp | 로그인 시도 일시

등록된 회원 없음 (401)
입력한 비밀번호 불일치(401)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 원인 설명. 회원 정보 없음 또는 비밀번호 불일치.
로그인 실패 횟수 누적으로 인한 차단 상태 (401)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 상태를 설명하는 문자열. 로그인 차단 상태 안내.




---
 /users/me PATCH
회원 정보를 수정한다.


요청
필드명 | 타입 | 설명
passwd | 문자열 | 비밀번호
newPasswd | 문자열 | 신규 비밀번호

응답
회원정보 수정 성공(200)
	필드명 | 타입 | 설명
	userId | long | 회원 식별자
	updatedAt | timestamp | 수정 일시

현재 비밀번호 값이 일치하지 않음(400)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 원인 설명
비밀번호 입력값이 정책에 맞지 않음(400)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 원인 설명
비밀번호 입력값이 이전 비밀번호와 일치(400)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 원인 설명




---
 /admin/auth/code POST
관리자 로그인을 위한 2차 인증 코드를 요청한다.

요청
필드명 | 타입 | 설명
email | 문자열 | 이메일
passwd | 문자열 | 비밀번호

응답
1차 인증 성공 (200)
	필드명 | 타입 | 설명
	challengeCode | 문자열 | 1차 인증 성공 시 부여되는 임시 토큰. 2차 인증 코드 요청 시 필요.

등록된 이메일이 없음(400)
입력한 비밀번호 불일치(400)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 원인 설명. 회원 정보 없음 또는 비밀번호 불일치.
로그인 차단 상태(401)
	필드명 | 타입 | 설명
	cause | 문자열 | 오류 상태를 설명하는 문자열. 로그인 차단 상태 안내.

인증 코드 발급으로부터 30초 미경과로 인한 발송 제한(429)
최근 10분 동안 인증 코드 발급 횟수가 5회 도달 (429)





---
 /admin/auth/login POST
관리자를 인증한다.

요청
필드명 | 타입 | 설명
email | 문자열 | 이메일
authCode | 문자열 | 관리자 로그인 2차 인증을 위해 이메일로 발송된 인증코드

응답
로그인 성공(200)
	필드명 | 타입 | 설명
	userId | long | 사용자 식별자
	attemptAt | timestamp | 로그인 시각

등록된 이메일이 없음(401)
로그인 차단 상태(401)
입력한 인증 코드 불일치(401)
유효시간이 지난 인증코드(401)




---
 /users/auth/logout POST
인증을 해제하고 세션 연결을 해제한다.

요청: 해당사항 없음
응답
로그아웃 성공(200)
미인증 상태에서 로그아웃(401)
---
 /users/me DELETE
시스템에 등록된 회원 정보를 삭제한다.

요청
필드명 | 타입 | 설명
passwd | 문자열 | 비밀번호

응답
회원탈퇴 성공(200)
	필드명 | 타입 | 설명
	deletedAt | timestamp | 탈퇴일시
회원정보 없음(404)
비밀번호 불일치(401)





---
 /admin/users GET
시스템에 등록된 일반 회원 목록을 조회한다.

요청
QueryParameter
	필드명 | 타입 | 설명
	pageNo | number | 페이지 번호
	pageSize | number | 페이지 크기

응답
회원 목록 조회(200)
	필드명 | 타입 | 설명
	email | 문자열 | 이메일
	createdAt | timestamp | 생성일시(가입일)
	subscribe | boolean | 뉴스레터 구독 여부

인증되지 않은 사용자(401)
불충분한 인가 (403)

---
 /topics GET
뉴스 주제 목록을 조회한다.

요청: 해당사항 없음

응답
뉴스 주제 목록 조회(200)
	필드명 | 타입 | 설명
	code | 문자열 | 뉴스 주제 코드
	topicDesc | 문자열 | 뉴스 주제 명칭

---
 /rss/resources POST
RSS 출처를 등록한다.

요청
	필드명 | 타입 | 설명
	url | 문자열 | RSS 출처 주소
	topicCode | 문자열 | 뉴스 주제 코드

응답
정상 등록(201)
	필드명 | 타입 | 설명
	rssResourceId | long | rss 출처 식별자
	createdAt | timestamp | 생성일시

미인가(401)
불충분한 권한(403)
유효하지 않은 url 형식 (400)
이미 등록된 rss 출처 url (409)


비고
	RSS 출처 등록 시 뉴스 주제는 topicCode로 서버로 제출, 서버에서 topicId로 변환한다.

---
 /rss/resources GET
등록된 RSS 출처 목록을 조회한다.

요청
query parameter
	필드명 | 타입 | 설명
	pageNo | number | 페이지 번호
	pageSize | number | 페이지 크기
	sortBy | 문자열 | 정렬 기준 컬럼
	sortDir | number | 0 오름차순, 1 내림차순

응답
RSS 출처 목록 조회(200)
	필드명 | 타입 | 설명
	rssResourceId | long | rss 출처 식별자
	url | 문자열 | rss 출처 주소
	topicId | long | 주제 식별자
	active | boolean | 수집 활성화 여부
	createdAt | timestamp | 생성일시 (rss 출처 등록일시)
	updatedAt | timestamp | 수정일시
	collectedCount | number | 수집된 뉴스 개수

미인가된 사용자(401)
불충분한 권한(403)
---
 /rss/resources/{rssResourceId}/activation PATCH
해당 RSS 출처의 활성화 여부를 변경한다.

요청
	필드명 | 타입 | 설명
	active | boolean | 수집 활성화 여부

응답
수정 완료(200)
	필드명 | 타입 | 설명
	updatedAt | timestamp | 수정일시
	rssResourceId | long | rss 출처 식별자
	active | boolean | 수집 활성화 여부 

미인가된 사용자(401)
불충분한 권한(403)
---
 /rss/resources/{rssResourceId} PATCH
해당 RSS 출처의 정보를 수정한다.

요청
	필드명 | 타입 | 설명
	url | 문자열 | rss 출처 주소
	code | 문자열 | 뉴스 주제 코드

응답
수정 완료(200)
	필드명 | 타입 | 설명
	rssResourceId | long | rss 출처 식별자
	updatedAt | timestamp | 수정일시

미인가된 사용자(401)
불충분한 권한(403)
등록되지 않은 rss 출처(404)
변경할 url의 형식이 유효하지 않음(400)
변경할 url이 이미 등록된 다른 rss 출처와 중복됨(409)

비고
	RSS 출처 등록 시 뉴스 주제는 topicCode로 서버로 제출, 서버에서 topicId로 변환한다.
---
 /rss/resources/{rssResourceId} DELETE
해당 RSS 출처의 상태를 삭제 상태로 수정한다.

(MVP 제외)

---

 /rss/collect PATCH
RSS 수집 주기를 변경한다.

요청
	필드명 | 타입 | 설명
	intervalHours | number(3) | 수집 주기 (시간. 최소 0 ~ 최대 200)
	startAt | timestamp | 새 수집 시작 시각

응답
정상 변경(200)
	필드명 | 타입 | 설명
	intervalHours | number(3) | 수집 주기 (시간)
	startAt | timestamp | 새 수집 시작 시각
	
미인가된 사용자(401)
불충분한 권한(403)
유효하지 않은 time 값(400)
---
 /rss/collect/news GET
뉴스 수집 현황을 조회한다.

요청
queryParameter
	필드명 | 타입 | 설명
	sortBy | 문자열 | 정렬 기준 컬럼
	sortDir | number | 0 오름차순, 1 내림차순
	pageNo | number | 페이지 번호
	pageSize | number | 페이지 크기
	
응답

뉴스 수집 현황 조회(200)
	필드명 | 타입 | 설명
	url | 문자열 | rss 출처 url
	created_at | timestamp | 수집 일시
	success | boolean | 수집 성공/실패 여부
	collected_count | number | 수집 건수
	cause_of_failure | 문자열 | 실패 원인
	elapsed_time | number | 수집 소요 시간

미인가된 사용자(401)
불충분한 권한(403)

비고
	뉴스 수집 현황을 콘텐츠 관리자, 인프라 관리자 모두 가능하다.
