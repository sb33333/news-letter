

# 개발 환경 구성서

## 1. 문서 개요

* **작성 목적**
* 프로젝트에 참여하는 인원이 동일한 기술 스택과 설정으로 개발 환경을 구축할 수 있도록 한다.


* **적용 범위**
* 프로젝트 개발에 필요한 개발 스택 및 도구 버전
* 협업 기준 제정



## 2. 개발 기술 스택

* **Backend:** Java, Spring Boot (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`), MyBatis (`SqlSession` 기반 DAO)
* **Frontend:** JS
* **Database:** H2 (Testing), MariaDB (Dev / Prod)
* **Build Tool:** Gradle
* **Test Framework:** JUnit (`junit-platform-launcher`, `spring-boot-starter-*-test`, `mybatis-spring-boot-starter-test`)

## 3. 개발 도구

* **IDE:** IntelliJ IDEA (또는 VS Code — *사용 도구 최종 기입*)
* **JDK:** `openjdk-21-jdk`
* **Git:** GitHub
* **DB Client:** DBeaver / DataGrip 중 택 1 (테스트 시 H2 콘솔 보조 활용)
* **기타 도구:** Docker Desktop(로컬 MariaDB·메일 테스트용), Postman 또는 HTTP Client, GitHub Actions(CI)

## 4. 기술 및 도구 버전

* **Java 버전:** Java 21
* **Spring Boot 버전:** `4.1.4` (BOM 기준)
* **Gradle 버전:** `9.9.4` (Gradle Wrapper 기준)
* **Database 버전:**
* Test: H2 (`build.gradle` `runtimeOnly` 관리 버전)
* Dev / Prod: MariaDB *(사용할 메이저 버전 확정 후 기입, 예: LTS 11.x 등)*


* **주요 라이브러리 버전:**
* `org.springframework.boot:spring-boot-h2console`: `4.1.4` (BOM 위임)
* `org.springframework.boot:spring-boot-starter-validation`: `4.1.4` (BOM 위임)
* `org.springframework.boot:spring-boot-starter-webmvc`: `4.1.4` (BOM 위임)
* `org.springframework.boot:spring-boot-devtools`: `4.1.4` (BOM 위임, `developmentOnly`)
* `org.mybatis.spring.boot:mybatis-spring-boot-starter`: `4.1.0` (명시 고정)
* `org.springframework.boot:spring-boot-starter-validation-test`: `4.1.4` (BOM 위임, `testImplementation`)
* `org.springframework.boot:spring-boot-starter-webmvc-test`: `4.1.4` (BOM 위임, `testImplementation`)
* `org.mybatis.spring.boot:mybatis-spring-boot-starter-test`: `4.1.0` (명시 고정, `testImplementation`)
* `com.h2database:h2`: BOM/Gradle 관리 버전 (`runtimeOnly`)
* `org.junit.platform:junit-platform-launcher`: BOM/Gradle 관리 버전 (`testRuntimeOnly`)
* *(추가 필요)* MariaDB JDBC Driver: `org.mariadb.jdbc:mariadb-java-client`



## 5. 개발 환경 구성

* **로컬 개발 환경**
* JDK 21 설치 및 `JAVA_HOME` 확인
* GitHub 저장소 클론 후 `./gradlew test`로 의존성 다운로드 및 컨텍스트 로딩 검증
* 로컬 전용 설정(`application-local.yml` 또는 `.env`)은 Git 추적에서 제외하고 환경변수로 주입


* **데이터베이스 환경**
* 영속성 처리는 MyBatis `SqlSession`(`SqlSessionTemplate`) 기반 DAO 객체와 Mapper XML 매핑으로 구성
* 단위/통합 테스트는 인메모리 H2를 사용하되 MariaDB와의 SQL 방언 차이를 최소화
* 개발·운영 MariaDB는 `ddl-auto`에 의존하지 않고 SQL 스크립트(또는 마이그레이션 도구)로 스키마를 관리


* **외부 서비스 연동 환경**
* RSS 피드 수집: 타임아웃·재시도 정책을 분리해 외부 사이트 장애가 서비스 전체에 전파되지 않도록 구성
* 이메일 뉴스레터 발송: Dev(테스트 수신자/샌드박스)와 Prod(실발송 계정·키) 설정을 분리하고 발송 제한 확인



## 6. 환경별 구성

| 구분 | Database | 설정 및 시크릿 | 외부 연동 / 로깅 |
| --- | --- | --- | --- |
| **Local** | H2(테스트) 또는 로컬 MariaDB | `local` 프로파일, 로컬 `.env` | Mock/샌드박스 메일, `DEBUG` 로그, `devtools` 활성 |
| **Dev** | 공유 개발 MariaDB | `dev` 프로파일, CI/CD 환경변수 | 테스트 수신자 제한 발송, SQL·에러 추적 강화 |
| **Prod** | 운영 MariaDB (백업·복구 정책 필수) | `prod` 프로파일, Secret Manager / 서버 환경변수 | 실발송·모니터링·알림, 민감정보 마스킹 |

## 7. 기술 선택 근거

| 기술 선택 이유 | 대안 검토 |
| --- | --- |
| **ORM(JPA) 대신 SQL Mapper(MyBatis)와 `SqlSession` 기반 DAO 채택.** 쿼리 작성 분량이 많지 않고 SQL을 직접 제어해 직관적으로 튜닝·점검할 수 있음. 기존 RDBMS·SQL 중심 실무 경험과 정합성이 높음. | **Spring Data JPA(ORM):** SQL 작성 및 영속성 관리를 ORM에 위임해 기본 CRUD와 비즈니스 로직에 집중하기 유리하나, 영속성 컨텍스트 경계 관리와 복합 조회/통계 쿼리 튜닝 비용이 발생함. |

