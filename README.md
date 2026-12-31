# KoiMall

[![CI](https://github.com/HKoiKoi/koimall/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/HKoiKoi/koimall/actions/workflows/ci.yml)

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)

모놀리식 이커머스 백엔드에서 시작해 대규모 트래픽 대응, AI 검색, MSA 전환, Kubernetes 배포까지 단계적으로 확장하는 학습 · 포트폴리오 프로젝트입니다.

각 단계마다 **문제를 정의하고 측정하고 해결한 뒤, 수치로 증명하는 과정**을 코드와 문서로 남깁니다.<br>
기술을 나열하는 대신 "왜 이 선택을 했는가"를 [ADR](docs/adr/README.md)로 기록합니다.

## 진행 단계

| 단계 | 주제               | 핵심 내용                                                              | 상태               |
| ---- | ------------------ | ---------------------------------------------------------------------- | ------------------ |
| 1    | 모놀리식과 JPA     | 회원·상품·재고·주문 도메인, 연관관계 매핑, N+1 재현과 해결             | 설계 완료, 구현 중 |
| 2    | 대규모 트래픽 대응 | 동시성 제어(락 방식 비교), Redis 캐싱, k6 부하 테스트와 개선 전후 수치 | 예정               |
| 3    | AI 확장            | Spring AI, RAG 기반 자연어 상품 검색                                   | 예정               |
| 4    | MSA 전환           | 도메인 분리, 이벤트 기반 협력(Outbox, Saga), 분산 추적                 | 예정               |
| 5    | Kubernetes 배포    | Helm, HPA, CI/CD, 부하 테스트로 스케일아웃 효과 검증                   | 예정               |

현재는 1단계의 설계 문서를 마치고 DB 스키마(Flyway `V1`)와 JPA 공통 기반(`BaseEntity`, 설정), API 공통 응답과 에러 처리, 카테고리 API(등록, 이름 수정, 목록 조회), 상품 API(등록, 수정, 목록 조회, 상세 조회, 판매 중지), 재고(상품 등록 시 생성, 조회와 조정 API, 주문에서 쓸 차감과 복원), 회원 가입 API, 로그인 API(JWT Access Token 발급), 내 정보 조회·수정 API, 주문 생성 API(재고 차감과 한 트랜잭션), 토큰 검증과 역할별 인가, 관리자 계정 생성까지 구현한 상태입니다.<br>
2단계부터는 측정 결과를 이 표에 연결합니다.

## 설계 하이라이트

### 처음부터 모듈러 모놀리스

단일 애플리케이션이지만 도메인 경계를 지켜 두어 4단계에서 서비스로 분리하는 비용을 줄입니다.

```
dev.hkoikoi.koimall
├── common/            # 전역 예외, 응답 포맷, BaseEntity, 보안 설정
└── domain/
    ├── member/
    ├── product/
    ├── stock/
    ├── order/
    └── ...            # 도메인마다 controller, service, repository, entity, dto
```

- 도메인 사이에는 Entity를 직접 참조하지 않고 **ID로만** 참조합니다. DB 외래 키도 도메인 안에서만 겁니다.
- 다른 도메인에 공개하는 것은 `service`와 `dto`뿐입니다. 이 규칙은 ArchUnit 테스트로 검증합니다.
- 도메인 간 협력은 1단계에서 공개 Service의 동기 호출이고 4단계에서 이벤트 방식으로 바뀝니다.

### 주요 결정

| 결정        | 요약                                                         | 문서                                                   |
| ----------- | ------------------------------------------------------------ | ------------------------------------------------------ |
| 패키지 구조 | 도메인 단위 모듈러 모놀리스                                  | [ADR-0001](docs/adr/0001-modular-monolith.md)          |
| 연관관계    | 도메인 안에서만 연관관계를 맺고 지연 로딩과 단방향이 기본    | [ADR-0002](docs/adr/0002-jpa-association-rules.md)     |
| 데이터 타입 | `BIGINT` PK, 원 단위 `BIGINT` 금액, UTC 시간, 삭제 기능 없음 | [ADR-0003](docs/adr/0003-identifier-and-data-types.md) |
| 도메인 협력 | 공개 Service의 동기 호출과 단일 트랜잭션                     | [ADR-0004](docs/adr/0004-domain-collaboration.md)      |
| 인증        | JWT Access Token 단독, HS256                                 | [ADR-0005](docs/adr/0005-authentication.md)            |

### 일부러 남겨 둔 한계

1단계의 재고 차감은 **락 없이** 구현합니다.<br>
동시에 주문이 몰리면 초과 판매가 일어날 수 있습니다.<br>
이를 재현하는 테스트를 먼저 만들어 2단계의 개선 전 기준선으로 씁니다.<br>
그다음 락 방식을 비교하며 수치로 개선을 증명합니다.

## 기술 스택

| 영역         | 사용 기술                                                                                                        |
| ------------ | ---------------------------------------------------------------------------------------------------------------- |
| 언어, 런타임 | Java 25                                                                                                          |
| 프레임워크   | Spring Boot 4.2 (Web MVC, Validation, Data JPA), QueryDSL, Spring Security(비밀번호 해시, JWT 발급과 검증, 인가) |
| 데이터베이스 | MySQL 8.4, Flyway                                                                                                |
| 테스트       | JUnit, Testcontainers(실제 MySQL), ArchUnit                                                                      |
| 빌드, 실행   | Gradle, Docker Compose                                                                                           |
| CI           | GitHub Actions                                                                                                   |
| 계획         | Redis, k6, Prometheus·Grafana, Spring AI, Kafka, Kubernetes                                                      |

## 문서

| 문서                                           | 내용                                             |
| ---------------------------------------------- | ------------------------------------------------ |
| [기능 범위](docs/requirements/phase1-scope.md) | 1단계 유스케이스, 역할별 권한, 제외 범위         |
| [용어집](docs/requirements/glossary.md)        | 도메인 용어와 코드 영문명                        |
| [도메인 규칙](docs/domain/rules.md)            | 비즈니스 규칙, 주문 상태 전이, 주문 생성 흐름    |
| [ERD](docs/erd/phase1-erd.md)                  | 테이블 정의와 제약, 도메인 간 ID 참조            |
| [API 규약](docs/api/conventions.md)            | 응답 포맷, 페이징, 에러 응답, API 문서화         |
| [에러 코드](docs/api/error-codes.md)           | 에러 코드 목록                                   |
| [ADR](docs/adr/README.md)                      | 기술 결정 기록과 작성 방법                       |
| [개발 컨벤션](docs/conventions/development.md) | 브랜치, 커밋, 패키지 구조, 테스트, 아키텍처 규칙 |

## 로컬 실행

> 1단계를 구현하는 중이라 지금은 [카테고리, 상품, 재고, 회원 가입, 로그인, 내 정보 조회·수정, 주문 생성 API](docs/api/phase1-api.md)만 호출할 수 있습니다. 상품·카테고리의 등록과 수정, 판매 중지, 재고 조정은 `ADMIN` 토큰이, 주문은 `USER` 토큰이 필요합니다.

필요한 것은 JDK 25와 Docker입니다.

1. 환경 변수 파일을 만들고 비밀번호와 JWT 서명 키를 채웁니다. `MYSQL_PASSWORD`와 `MYSQL_ROOT_PASSWORD`가 비어 있으면 MySQL 컨테이너가 뜨지 않고, `JWT_SECRET`이 32바이트보다 짧으면 애플리케이션이 기동하지 않습니다. 서명 키는 `openssl rand -base64 48`로 만들 수 있습니다.

   ```bash
   cp .env.sample .env
   ```

   관리자 API를 호출하려면 `ADMIN_EMAIL`과 `ADMIN_PASSWORD`도 채웁니다. 기동할 때 계정이 없으면 만들며, 이 계정으로 로그인해 받은 토큰을 `Authorization: Bearer {accessToken}` 헤더로 보냅니다. 둘 다 비우면 만들지 않고, 하나만 채우거나 가입 규칙에 맞지 않으면 애플리케이션이 기동하지 않습니다.

2. 애플리케이션을 실행합니다. 개발 모드에서는 `spring-boot-docker-compose`가 `compose.yaml`의 MySQL을 자동으로 올립니다. 기동하면 Flyway가 `src/main/resources/db/migration`의 `V1__init.sql`을 적용해 테이블 6개를 만듭니다.

   ```bash
   ./gradlew bootRun
   ```

   기동한 뒤에는 카테고리 목록을 조회해 확인할 수 있습니다.

   ```bash
   curl http://localhost:8080/api/v1/categories
   ```

3. 테스트는 Docker가 켜진 상태에서 실행합니다. Testcontainers가 실제 MySQL 컨테이너를 띄웁니다.

   ```bash
   ./gradlew test
   ```

`.env`에는 비밀번호가 들어가므로 저장소에 올리지 않습니다(`.gitignore`에 포함).

## 작업 방식

[GitHub Flow](docs/conventions/development.md)를 따릅니다.<br>
이슈를 만들고 브랜치에서 작업한 뒤 PR로 `main`에 합칩니다.<br>
PR에서는 GitHub Actions가 빌드와 테스트를 실행하며, 통과해야 머지합니다.<br>머지는 **merge commit**으로 해서 브랜치에서 쌓은 커밋 이력이 그대로 남도록 합니다.<br>
커밋 메시지는 `type(scope): 한글 설명` 형식입니다.
