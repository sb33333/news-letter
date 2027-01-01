# DevLetter 개발 환경 구성서
(Development Environment)

- 문서 단계: 구현
- 문서 상태: 작성 중
- 기준일: 2027-01-01
- 최근 변경: 2027-01-01 PR #37 추가 코멘트 반영 — IDE VS Code·MariaDB 메이저 버전 10·DB Client DBeaver 확정, 테스트 코드 변경(`@ActiveProfiles("local")`, `src/test/resources/application-local.yaml`, `schema.sql` MariaDB DDL) 반영 및 8장 확인 필요 사항 갱신
- 관련 문서: `docs/03-design/architecture.md`, `docs/03-design/database-design.md`, `docs/03-design/class-design.md`, `docs/01-planning/project-scope.md`

> 이하 내용은 구현 단계 초안이다. 초안에서 확정되지 않은 항목은 `[확인 필요]`로 표시하고 8장에 정리한다.

## 1. 문서 개요

### 1.1 작성 목적

- 프로젝트에 참여하는 인원이 동일한 기술 스택과 설정으로 개발 환경을 구축할 수 있도록 한다.

### 1.2 적용 범위

- 프로젝트 개발에 필요한 개발 스택 및 도구 버전
- 협업 기준 제정

## 2. 개발 기술 스택

- **Backend**: Java, Spring Boot (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`), MyBatis (`SqlSession` 기반 DAO)
- **Frontend**: JS
- **Database**: H2 (Local / Testing), MariaDB (Dev / Prod)
- **Build Tool**: Gradle
- **Test Framework**: JUnit (`junit-platform-launcher`, `spring-boot-starter-*-test`, `mybatis-spring-boot-starter-test`)

## 3. 개발 도구

- **IDE**: VS Code
- **JDK**: `openjdk-21-jdk`
- **Git**: GitHub
- **DB Client**: DBeaver (로컬 환경에서 H2 콘솔 보조 활용)
- **기타 도구**: Docker Desktop(로컬 MariaDB·메일 테스트용), Postman 또는 HTTP Client, GitHub Actions(CI)

## 4. 기술 및 도구 버전

### 4.1 기본 버전

| 항목 | 버전 | 비고 |
|---|---|---|
| Java | 21 | - |
| Spring Boot | `4.1.4` | BOM 기준 |
| Gradle | `9.9.4` | Gradle Wrapper 기준 |
| H2 (Local / Test) | `build.gradle` `runtimeOnly` 관리 버전 | 로컬·테스트용 |
| MariaDB (Dev / Prod) | `10` | 메이저 버전 10 |

### 4.2 주요 라이브러리 버전

| 라이브러리 | 버전 | 비고 |
|---|---|---|
| `org.springframework.boot:spring-boot-h2console` | `4.1.4` | BOM 위임 |
| `org.springframework.boot:spring-boot-starter-validation` | `4.1.4` | BOM 위임 |
| `org.springframework.boot:spring-boot-starter-webmvc` | `4.1.4` | BOM 위임 |
| `org.springframework.boot:spring-boot-devtools` | `4.1.4` | BOM 위임, `developmentOnly` |
| `org.mybatis.spring.boot:mybatis-spring-boot-starter` | `4.1.0` | 명시 고정 |
| `org.springframework.boot:spring-boot-starter-validation-test` | `4.1.4` | BOM 위임, `testImplementation` |
| `org.springframework.boot:spring-boot-starter-webmvc-test` | `4.1.4` | BOM 위임, `testImplementation` |
| `org.mybatis.spring.boot:mybatis-spring-boot-starter-test` | `4.1.0` | 명시 고정, `testImplementation` |
| `com.h2database:h2` | BOM/Gradle 관리 버전 | `runtimeOnly` |
| `org.junit.platform:junit-platform-launcher` | BOM/Gradle 관리 버전 | `testRuntimeOnly` |
| `org.mariadb.jdbc:mariadb-java-client` | BOM 관리 버전 | MariaDB JDBC Driver, `runtimeOnly` |

## 5. 개발 환경 구성

### 5.1 로컬 개발 환경

- JDK 21 설치 및 `JAVA_HOME` 확인
- GitHub 저장소 클론 후 `./gradlew test`로 의존성 다운로드 및 컨텍스트 로딩 검증
- 프로파일별 설정 파일을 분리한다: `application.yaml`(공통, 기본 활성 프로파일 `local`), `application-local.yaml`(H2 인메모리, H2 콘솔 활성), `application-dev.yaml`·`application-prod.yaml`(MariaDB, H2 콘솔 비활성)
- `local` 프로파일은 H2 인메모리(`jdbc:h2:mem:testdb;MODE=MariaDB`, 사용자 `sa`)와 H2 콘솔(`/h2-console`)을 사용하고, `dev`·`prod` 프로파일은 MariaDB(`org.mariadb.jdbc.Driver`)를 사용하며 H2 콘솔을 비활성화한다
- `dev`·`prod` 프로파일의 MariaDB 접속 값은 환경변수(`DB_URL`·`DB_USERNAME`·`DB_PASSWORD`)로 주입한다
- `.env` 파일은 Git 추적에서 제외한다(`.gitignore`)

### 5.2 데이터베이스 환경

- 영속성 처리는 MyBatis `SqlSession`(`SqlSessionTemplate`) 기반 DAO 객체와 Mapper XML 매핑으로 구성
- `local` 프로파일과 단위/통합 테스트는 인메모리 H2를 사용하며, H2 URL에 `MODE=MariaDB`를 적용해 MariaDB와의 SQL 방언 차이를 최소화
- 테스트는 `@ActiveProfiles("local")`로 실행하며(`PersistenceConfigTest`), `src/test/resources/application-local.yaml`이 테스트 시 `local` 프로파일 설정(H2 인메모리 `jdbc:h2:mem:testdb;MODE=MariaDB`, 사용자 `sa`, H2 콘솔 활성)을 덮어쓴다
- `schema.sql`·`data.sql`은 `src/test/resources`에 두고 테스트 시에만 사용하며, `schema.sql`은 MariaDB DDL(`CREATE TABLE IF NOT EXISTS`, `AUTO_INCREMENT`, `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci`, `DEFAULT CURRENT_TIMESTAMP`·`ON UPDATE CURRENT_TIMESTAMP`)로 작성해 H2 `MODE=MariaDB`에서 실행한다(테이블은 `rss_resource` 1개이며 인덱스 정의는 없음)
- 개발·운영 MariaDB는 `ddl-auto`에 의존하지 않고 SQL 스크립트(또는 마이그레이션 도구)로 스키마를 관리

### 5.3 외부 서비스 연동 환경

- RSS 피드 수집: 타임아웃·재시도 정책을 분리해 외부 사이트 장애가 서비스 전체에 전파되지 않도록 구성
- 이메일 뉴스레터 발송: Dev(테스트 수신자/샌드박스)와 Prod(실발송 계정·키) 설정을 분리하고 발송 제한 확인

## 6. 환경별 구성

| 구분 | Database | 설정 및 시크릿 | 외부 연동 / 로깅 |
|---|---|---|---|
| **Local** | H2 인메모리(`MODE=MariaDB`) | `local` 프로파일(`application-local.yaml`), `.env`(Git 제외) | Mock/샌드박스 메일, `DEBUG` 로그, `devtools` 활성, H2 콘솔(`/h2-console`) 활성 |
| **Dev** | 공유 개발 MariaDB | `dev` 프로파일(`application-dev.yaml`), CI/CD 환경변수(`DB_URL`·`DB_USERNAME`·`DB_PASSWORD`), H2 콘솔 비활성 | 테스트 수신자 제한 발송, SQL·에러 추적 강화 |
| **Prod** | 운영 MariaDB (백업·복구 정책 필수) | `prod` 프로파일(`application-prod.yaml`), Secret Manager / 서버 환경변수(`DB_URL`·`DB_USERNAME`·`DB_PASSWORD`), H2 콘솔 비활성 | 실발송·모니터링·알림, 민감정보 마스킹 |

## 7. 기술 선택 근거

| 기술 선택 이유 | 대안 검토 |
|---|---|
| **ORM(JPA) 대신 SQL Mapper(MyBatis)와 `SqlSession` 기반 DAO 채택.** 쿼리 작성 분량이 많지 않고 SQL을 직접 제어해 직관적으로 튜닝·점검할 수 있음. 기존 RDBMS·SQL 중심 실무 경험과 정합성이 높음. | **Spring Data JPA(ORM)**: SQL 작성 및 영속성 관리를 ORM에 위임해 기본 CRUD와 비즈니스 로직에 집중하기 유리하나, 영속성 컨텍스트 경계 관리와 복합 조회/통계 쿼리 튜닝 비용이 발생함. |

## 8. 결정·확인 필요 사항

초안에 미확정으로 남아 있거나 저장소의 다른 파일과 값이 다른 항목이다. 확정 전까지는 초안의 내용을 유지한다. 이전 정리 시점의 확인 항목 중 MariaDB JDBC 드라이버 추가와 Spring Boot·MyBatis 버전 정합은 후속 커밋(`67dfee2`, `a234a66`)으로 해소되어 표에서 제외했다. PR #37 코멘트(2027-01-01)로 확정된 프로파일별 설정 파일 분리(`local`/`dev`/`prod`), `local` H2 URL의 `MODE=MariaDB`, `.env` Git 제외, `schema.sql`·`data.sql`의 `src/test/resources` 이동도 해소되어 설정 파일·데이터베이스 프로파일 설정·테스트 DB 방언 항목은 표에서 제외했다. PR #37 추가 코멘트(2027-01-01)로 확정된 IDE(VS Code), MariaDB 메이저 버전(10), DB Client(DBeaver)도 해소되어 표에서 제외했다. 스키마·시드 SQL은 테스트 리소스 이동 외에 Dev/Prod MariaDB 관리 방식이 남아 있고, 코멘트 4번 항목이 비어 있어 표에 유지한다.

| 구분 | 확인 필요 사항 | 현재 상태·의견 |
|---|---|---|
| 스키마·시드 SQL | Dev / Prod MariaDB 스키마 관리 방식과 `schema.sql` 컬럼 타입 정합 | 테스트용 `schema.sql`(`rss_resource` 테이블 1개, `AUTO_INCREMENT`·`BIGINT`·`SMALLINT`·`TIMESTAMP`, `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci`, 인덱스 없음)·`data.sql`(테스트용 `http://example.com` RSS 출처 1건, `current_time` 사용)은 `src/test/resources`에 두고 테스트 시에만 사용하며(`mappers/test_mapper.xml`은 연습용으로 남아 있음), 커밋 `fcb62d5`에서 `schema.sql`이 MariaDB DDL로 변경됐다. 5.2절의 `ddl-auto`는 JPA 전용 표현이고, Dev/Prod MariaDB용 DDL·마이그레이션 도구·파일 위치는 아직 없음. `schema.sql` 컬럼 타입이 `docs/03-design/database-design.md`의 타입 기준과 맞는지도 확인 필요. `[확인 필요]` |
