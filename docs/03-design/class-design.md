# DevLetter 클래스 설계서
(Class Design)

- 문서 단계: 설계
- 문서 상태: 작성 예정
- 기준일: 2026-12-19
- 최근 변경: 2026-12-19 문서 메타데이터 템플릿(`docs/AGENTS.md`) 적용 — 최근 변경 항목 추가
- 관련 문서: `docs/03-design/architecture.md`, `docs/03-design/database-design.md`

## 작성 예정

=== 이하 내용은 초안입니다.

1. 설계 개요
   - 설계 목적
		- 모듈러 모놀리스 아키텍처에 맞게 데이터 및 API 규약을 Java/SpringBoot 구조로 표현한다.
		- 구현 단계에서 모듈 간 내부 클래스 직접 참조, 순환 참조, 트랜잭션 경계 혼선을 방지한다.
   - 설계 범위
		- 최소 구현 기능(MVP): User, Rss, NewsLetter, Topic, News 5개 도메인 모듈의 핵심 컴포넌트와 경계 인터페이스 및 협력 흐름
		- 경계 예약: MVP 제외 기능인 Community 도메인은 패키지 및 공개 계약 수준만 예약.
		- 횡단 관심사: 인증/인가 필터, 예외 매핑, 스케줄러/잡 등 특정 도메인에 한정되지 않은 기술 계층.
   - 설계 기본 원칙
		- 소유권 및 직접 참조 금지: 각 모듈은 자기 데이터의 쓰기 책임을 가지며, 타 모듈의 @Service 구현체·Repository·JPA 엔티티를 직접 참조하지 않습니다.   
		- 공개 인터페이스와 불변 DTO: 모듈 간 협력은 공개 API/Facade와 불변 경계 DTO(record)를 통해 수행합니다.   
		- 식별자(Snapshot ID) 참조 우선: 크로스 모듈 JPA 연관관계와 FK를 피하고 식별자 값 스냅샷을 우선하며, 이력(*Log)도 비FK 스냅샷으로 둡니다.   
		- 위임 기반 삭제: DB ON DELETE CASCADE를 쓰지 않고, 회원 탈퇴 등 연쇄 정리는 소유 모듈의 공개 인터페이스로 위임합니다.   
		- 단방향 의존: 모듈 간 순환 참조를 금지하고, 다중 모듈 조립이 필요한 흐름은 기술/인프라 계층의 Job 등에서 조합합니다.   

2. 패키지 구조 설계
   - 최상위 패키지 구조
		- common 
			- config
			- web
			- security
		- job
		- module
			- user
				- api
				- presentation
				- internal
			- rss
			- news
			- newsletter
			- topic
			- community

   - 비즈니스 모듈 구성과 역할
		- 공통 원칙
			- 각 모듈은 자기 데이터를 관리하며 다른 모듈의 데이터를 수정하지 않는다.
			- 각 모듈은 다른 모듈과 협업을 위한 인터페이스를 갖는다.
			- 타 모듈의 기능이 필요한 경우 인터페이스 호출을 사용해 위임처리한다.		
		- user
			- User, Role, UserRole, LoginStatus, LoginLog, AuthCode
			- 회원 정보의 생성, 수정, 삭제 및 역할 규칙을 담당.
			- 회원 탈퇴 시 news, newsletter의 인터페이스를 사용해 연관 데이터 정리를 위임한다.
			
		- rss
			- rssResource, rssCollectingLog
			- rss 출처의 생성, 수정, 삭제 및 rss 자원 수집을 담당한다.
			- rss 출처에서 뉴스 정보를 수집 후 news 모듈에 저장을 위임한다.

		- news
			- News, Scrap
		- newsletter
			- 뉴스레터 회차, 발송 정보
		- topic
			- 뉴스 주제 정보
		- community

3. 모듈별 클래스 설계

   - 클래스 목록
		- user.api.UserFacade: 모듈 간 협력을 위한 외부 인터페이스.
		- user.api.dto.*: 경계용 불변 클래스
		- user.presentation.UserController: api 앤드포인트를 위한 controller. HTTP 요청/응답 매핑
		- user.internal.UserService: 회원 가입, 회원정보 수정 기능
		- user.internal.AuthenticationService: 인증, 인가 기능
		- user.internal.UserRepository
		- user.internal.RoleRepository
		- user.internal.AuthCodeRepository
		- user.internal.domain.*: 엔티티 클래스

		- rss.api.RssFacade
		- rss.presentation.RssController
		- rss.internal.RssResourceService
		- rss.internal.RssCollectingService

		- news.api.NewsFacade
		- news.api.dto.RegisterNewsCommand (뉴스 정보 등록 요청)
		- news.api.dto.RegisterNewsResult(뉴스 정보 등록 결과)
		- news.api.dto.NewsletterArticleResult (뉴스레터 발송용 뉴스 기사 결과)
		- news.presentation.NewsController
		- news.internal.NewsService
		- news.internal.NewsRepository
		- news.internal.ScrapRepository
		- news.internal.domain.News
		- news.internal.domain.Scrap
		- news.internal.domain.NewsStatus

		- newsletter.api.NewsletterFacade
		- newsletter.presentation.NewsletterController
		- newsletter.internal.NewsletterSubscriptionService
		- newsletter.internal.NewsletterIssueService
		- newsletter.internal.domain.*
		
		- topic.api.TopicFacade
		- topic.api.dto.TopicResult
		- topic.presentation.TopicController
		- topic.internal.TopicService
		- topic.internal.TopicRepository
		- topic.internal.domain.Topic
		
		
   - 클래스별 책임
		- ***Facade: 외부 모듈이 해당 모듈의 기능이 필요할 때 사용하는 경계. 외부 모듈이 위임하는 모듈 내부의 상태 변화는 Facade를 통해 이루어져야 함.
		- ***Service: 트랜잭션 경계 관리 및 엔티티의 상태 전이. 타 도메인의 엔티티 상태 전이가 필요한 경우 다른 도메인의 모듈로 위임.
		- ***Repository: 엔티티의 영속성을 관리한다.

   - 주요 속성 및 메서드
		- NewsFacade
			- 뉴스 정보 등록. Rss 수집에서 수집된 정보로 뉴스 등록을 위임한다. (RegisterNewsCommand)
			- 스크랩 정보 삭제. User에서 회원 탈퇴 시 스크랩 정보 삭제를 위임한다. (Long userId)
			- 뉴스레터용 뉴스 기사 조회. Newsletter에서 뉴스레터 발송 시 필요하다.
		- NewsController
			- 공개 뉴스 목록 조회 (검색용 파라미터)
			- 뉴스 상세 보기 (newsId)
			- (관리자) 뉴스 목록 조회 (검색용 파라미터)
			- (관리자) 뉴스 공개 (newsId)
			- (관리자) 뉴스 비공개 (newsId)
			- 스크랩 목록 조회			
			- 스크랩 등록 (newsId)
			- 스크랩 취소 (newsId)
		- NewsService
			- 뉴스 정보 등록 (newsTitle, newsThumbnail, ...)
			- 뉴스 공개 상태 수정 (newsId, status)
			- 스크랩 등록 (userId, newsId)
			- 스크랩 삭제 (userId, newsId)
			- 회원의 모든 스크랩 삭제(userId)
			- 회원의 모든 스크랩 조회(userId, page, size)
			- 뉴스 목록 조회 (검색용 파라미터)
			- 뉴스 정보 조회 (newsId)
			- 뉴스레터용 뉴스 목록 조회 

		- NewsletterFacade
			- 뉴스레터 구독 해지
		- NewsletterController
			- 뉴스레터 구독 신청
			- 뉴스레터 구독 해지
			- 뉴스레터 구독 해지(토큰)
		- NewsletterSubscriptionService
			- 뉴스레터 구독 신청
			- 뉴스레터 구독 해지
		- NewsletterIssueService
			- 뉴스레터 회차 조회
			- 뉴스레터 회차별 뉴스 조회
			- 뉴스레터 발송
			- 뉴스레터 발송 이력 조회
4. 클래스 관계 및 협력 구조
   - 주요 클래스 관계
		- ***Facade 클래스는 자신이 속한 모듈의 기능을 외부 모듈에 공개한다.
		- ***Service 클래스는 자신이 속한 모듈의 ***Facade, ***Controller에 기능을 제공한다.
		- ***Service는 타 모듈의 기능이 필요한 경우 해당 모듈의 ***Facade에 의존한다.
		
   - 클래스 간 의존 관계
		
   - 주요 비즈니스 처리 흐름

			
		- 스크랩 등록
			1) 선택된 뉴스 존재 확인
				-> 뉴스가 없으면 오류 반환 및 종료
			2) 뉴스의 공개 상태 확인
				-> 비공개 상태의 뉴스면 오류 반환 및 종료
			3) 이미 스크랩 등록되어있는지 확인
				-> 이미 스크랩이 존재하는 경우 기존 Scrap 정보 반환. 멱등 처리
				-> 스크랩이 없었으면 신규 Scrap 저장 후 정보 반환.
		- 뉴스레터 구독 신청
			1) 뉴스레터 구독 상태 확인
				-> 구독 정보가 없다면 Subscription을 생성 후 정보 반환.
				-> 이미 구독 상태인 경우 기존 Subscription 정보 반환. 멱등 처리
				-> 구독 중이 아니었다면 Subscription 상태를 변경 후 정보 반환.
	- 트랜잭션 경계 및 시퀀스 흐름
		- 회원 탈퇴
			1) user 모듈에서 회원 존재 유무 확인
			2) user 모듈이 news 모듈을 호출하여 Scrap 정보 삭제 요청
			3) user 모듈이 newsletter 모듈을 호출하여 Subscription 정보 삭제 요청
			4) user 모듈에서 회원 정보 삭제
			- 회원 삭제 중 위임한 요청에서 오류가 발생 시 전체 롤백
		- RSS 수집
		- 뉴스레터 발송
5. 모듈 간 의존성 설계
   - 모듈 간 의존 관계
		- user -> news
		- user -> newsletter
		- rss -> topic
		- rss -> news
		- newsletter -> news
		- news -> topic
   - 모듈 간 통신 방식
		- 모듈은 각 모듈이 공개한 인터페이스를 사용해 통신한다.
		- 엔티티 또는 도메인 모델을 모듈 외부로 전달하지 않는다. 모듈 외부와는 식별자와 불변 DTO를 사용해 정보를 전달한다.
		- 트랜잭션에 의한 정합성 보장이 필요한 경우에는 동기 호출을 사용한다. 외부 I/O나 장애 격리가 필요한 경우에는 비동기 호출을 고려한다.
   - 의존성 관리 원칙
		- 서로 다른 모듈이 순환 참조하지 않도록 한다. 
		- internal 내의 패키지를 직접 참조하지 않는다.
6. 설계 결정 사항
	- 회원 탈퇴 시 연관 데이터의 위임 삭제
		결정: 회원 탈퇴 시 스크랩(Scrap) 정보와 구독(Subscription) 정보를 각 모듈에 삭제를 위임한다.
		기각한 대안과 이유: 
			- 스크랩과 구독 정보를 DB CASCADE로 삭제하는 방법.
			- 모듈의 데이터 주체성을 보장하기 위해 DB CASCADE로 삭제하지 않음.
		남는 리스크 및 완화책: 스크랩 정보 삭제와 구독 정보 삭제 중 장애가 발생한 경우 회원 탈퇴 트랜잭션으로 전파될 수 있음.
		
