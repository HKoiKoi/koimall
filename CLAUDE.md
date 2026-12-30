# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 프로젝트

KoiMall은 Spring Boot 4.2, Java 25, MySQL 8.4 기반 이커머스 백엔드다. 모놀리식(1단계)에서 시작해 트래픽 대응, AI 검색, MSA, Kubernetes로 단계별 확장하는 학습·포트폴리오 프로젝트이며, 단계 계획은 [README](README.md)에 있다.

**1단계 구현 중이다.** 지금 있는 것은 Flyway `V1__init.sql`(스키마), `common` 기반(`BaseEntity`, `JpaConfig`, `QuerydslConfig`, 공통 응답, 전역 예외 처리), `domain/product`의 카테고리 등록·수정·목록 조회와 상품 등록·수정·목록 조회·상세 조회·판매 중지, `domain/stock`의 재고 생성·조회·조정·차감·복원, `domain/member`의 회원 가입과 로그인, 기동할 때의 관리자 계정 생성(`AdminInitializer`)이다. 비밀번호 해시용 `PasswordEncoder` 빈, JWT 발급(`JwtTokenProvider`)과 검증, 경로별 권한을 정하는 `SecurityConfig`, 401·403 응답을 쓰는 `SecurityErrorHandler`, 인증된 회원을 담는 `AuthenticatedMember`는 `common/security`에 있다. 관리자 API는 `SecurityConfig`의 경로 규칙과 `@PreAuthorize`를 함께 쓴다. 경로 규칙에 없는 요청은 인증이 필요하다. 재고 조회·조정 API는 `domain/product`의 `ProductController`에 있고, 차감·복원은 API 없이 `StockService` 메서드만 있다. 상품 목록 조회는 QueryDSL(OpenFeign 포크)을 쓰는 `ProductQueryRepository`에 있다. 아키텍처 규칙(`AR-01`~`AR-06`)은 `ArchitectureTests`가 검증한다. `order` 도메인과 내 정보 조회·수정은 아직 없다. `order`를 만들 때 `ArchitectureTests`의 `allowEmptyShould` 조건에서 뺀다. 1단계 설계는 `docs/`에 확정돼 있고 **구현의 기준은 그 문서들이다.** 코드를 쓰기 전에 해당 문서를 먼저 읽는다. 문서와 코드가 어긋나면 코드를 임의로 바꾸지 말고 문서를 먼저 고치거나 사용자에게 확인한다.

## 명령어

| 목적                  | 명령                                                                   |
| --------------------- | ---------------------------------------------------------------------- |
| 빌드                  | `./gradlew build`                                                      |
| 테스트 전체           | `./gradlew test`                                                       |
| 테스트 클래스 하나    | `./gradlew test --tests 'dev.hkoikoi.koimall.KoimallApplicationTests'` |
| 테스트 메서드 하나    | `./gradlew test --tests '*ClassName.methodName'`                       |
| 실행                  | `./gradlew bootRun`                                                    |
| Testcontainers로 실행 | `./gradlew bootTestRun` (`TestKoimallApplication`)                     |

- 린트와 포맷 도구는 설정돼 있지 않다.
- 테스트는 Docker가 필요하다. Testcontainers가 실제 MySQL(`mysql:8.4`)을 띄우며, 이 버전은 `compose.yaml`과 맞춘다.
- `bootRun`은 `spring-boot-docker-compose`가 `compose.yaml`의 MySQL을 자동으로 올린다. 처음에는 `cp .env.sample .env`로 만들고 `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`을 채운다. MySQL 비밀번호가 비어 있으면 compose가, `JWT_SECRET`이 32바이트보다 짧으면 앱이 기동에 실패한다. `ADMIN_EMAIL`과 `ADMIN_PASSWORD`를 둘 다 채우면 기동할 때 관리자 계정을 만들고, 하나만 채우면 기동에 실패한다. 테스트는 `src/test/resources/config/application.yml`의 값을 쓴다. `.env`는 커밋하지 않는다.

## 설계 제약

아래는 코드를 쓸 때 어기면 안 되는 것의 요약이다. 이유와 세부는 링크한 문서에 있다.

- **패키지**: `dev.hkoikoi.koimall.common`과 `domain/{member,product,stock,order}`. 도메인 안은 `controller/service/repository/entity/dto`다. `common`은 `domain`에 의존하지 않는다. ([ADR-0001](docs/adr/0001-modular-monolith.md), [개발 컨벤션](docs/conventions/development.md))
- **도메인 간 경계**: Entity를 직접 참조하지 않고 ID로만 참조한다. 도메인 사이에는 DB 외래 키도 걸지 않는다. 다른 도메인에 공개하는 것은 `service`와 `dto`뿐이고, 호출 방향은 `order → product`, `order → stock`, `product → stock`만 허용한다. 아키텍처 테스트 규칙(`AR-01`~`AR-06`)의 기준표는 개발 컨벤션 7장이다.
- **JPA**: 모든 연관관계에 `LAZY`를 명시한다. 단방향이 기본이고 양방향은 `Order ↔ OrderItem`뿐이다. `open-in-view=false`, `default_batch_fetch_size=100`을 쓰고 컬렉션 fetch join에는 페이징을 걸지 않는다. ([ADR-0002](docs/adr/0002-jpa-association-rules.md))
- **데이터**: PK는 `BIGINT AUTO_INCREMENT`이고 컬럼 이름은 `{단수 엔티티}_id`(`member_id`)이며 엔티티 필드는 `id`다. 금액은 원 단위 `BIGINT`, 시간은 UTC `DATETIME(6)`(`Instant`), Enum은 `STRING`이다. 삭제 기능은 만들지 않는다. 스키마는 Flyway로만 바꾸고 `ddl-auto`는 `validate`다. **`docs/erd/phase1-erd.md`가 `V1__init.sql`의 원본**이다. ([ADR-0003](docs/adr/0003-identifier-and-data-types.md), [ADR-0006](docs/adr/0006-pk-column-naming.md))
- **도메인 협력**: 같은 트랜잭션 안에서 공개 Service를 동기 호출한다. 여러 상품의 재고는 상품 ID 오름차순으로 차감한다. 1단계 재고 차감은 **일부러 락 없이** 구현하고, 동시성 재현 테스트를 남겨 2단계의 개선 전 기준선으로 쓴다. ([ADR-0004](docs/adr/0004-domain-collaboration.md), [도메인 규칙](docs/domain/rules.md))
- **인증**: JWT Access Token 단독, HS256이다. 토큰 발급·검증과 보안 설정은 `common/security`에 둔다. ([ADR-0005](docs/adr/0005-authentication.md))
- **API**: 성공 응답은 `data`로 감싸고 에러는 RFC 9457 Problem Details에 `code`를 더한다. 에러 코드의 기준은 [`docs/api/error-codes.md`](docs/api/error-codes.md)다. 컨트롤러의 `@RequestMapping`에는 `produces = {"application/json", "application/*+json"}`를 지정한다. 빠지면 `406`을 응답하면서도 데이터가 바뀐다. 규칙 ID(`OD-07` 등)는 테스트 `@DisplayName`에 붙인다. ([API 규약](docs/api/conventions.md))

JPA·시간대 설정(`ddl-auto: validate` 등 5개)은 `application.yml`에 반영돼 있다. 남은 `domain/*` 패키지는 구현하면서 문서대로 만든다.

## 작업 방식

- GitHub Flow다. 이슈를 만들고 `{type}/{이슈번호}-{짧은-설명}` 브랜치에서 작업한 뒤 PR로 합친다. 머지는 **merge commit**만 쓰고 squash와 rebase는 쓰지 않는다. 문서화 단계가 끝났으므로 `main`에 직접 커밋하지 않는다. 템플릿은 `.github/`에 있다.
- 이슈는 `/git-issue`, PR은 `/git-pr` 스킬(`.claude/skills/`)로 만든다. 직접 호출할 때만 실행되며, 승인받기 전에는 GitHub에 올리지 않는다.
- CI(`.github/workflows/ci.yml`)는 `main` 대상 PR과 `main` 푸시에서 `./gradlew build`를 실행한다. `build` 검사가 통과해야 머지한다.
- 커밋 메시지는 `type(scope): 한글 설명`이고 제목 끝에 마침표를 붙이지 않으며, 본문 끝에 `Issue: #{이슈번호}`를 붙인다. 브랜치의 커밋이 머지 후에도 남으므로 모든 커밋이 이 형식을 따른다.

## 문서 작성 규칙

- 문서 본문은 `~한다` 평서체다. README와 API 응답 문구는 `~합니다`다. 문장, 표 셀, 불릿 끝에는 마침표를 붙인다.
- 표는 열을 정렬해서 쓴다(한글은 2칸 폭). 다이어그램은 Mermaid를 쓴다.
- 상태는 일반 문서가 `초안 → 확정`, ADR이 `제안 → 채택`이다. **채택된 ADR의 본문은 고치지 않는다**(오탈자와 링크 제외). 결정을 바꾸려면 새 ADR을 쓰고 기존 것을 `대체됨`으로 표시한다. 채택하면 `docs/adr/README.md` 목차에 추가한다.
- 에러 코드를 추가하거나 바꿀 때는 `docs/api/error-codes.md`를 먼저 고친다. 규칙은 `rules.md`, 용어는 `glossary.md`가 기준이다.
