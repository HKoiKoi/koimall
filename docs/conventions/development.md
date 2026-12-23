# 개발 컨벤션

- 상태: 확정
- 날짜: 2026-12-17
- 관련
  문서: [ADR-0001](../adr/0001-modular-monolith.md), [ADR-0002](../adr/0002-jpa-association-rules.md), [ADR-0003](../adr/0003-identifier-and-data-types.md), [ADR-0004](../adr/0004-domain-collaboration.md)

코드와 저장소를 다루는 공통 규칙을 한 곳에 모은다.<br>
구조 결정의 이유는 ADR에 있고 이 문서는 **그 결정을 코드에서 어떻게 지키는지**를 적는다.

## 1. 브랜치와 커밋

### 작업 흐름 (GitHub Flow)

`main`은 항상 안정된 상태로 유지한다.<br>
모든 변경은 **이슈 → 브랜치 → 작업 → PR → 머지** 순서로 `main`에 들어간다.<br>
문서 변경도 같은 흐름을 따른다.<br>
다만 문서화 단계가 끝나기 전까지는 `main`에 직접 커밋하고 그 뒤로는 모든 변경에 이 흐름을 적용한다.

1. **이슈**를 만든다. 무엇을 왜 하는지와 완료 조건을 적는다. 이슈 하나는 브랜치 하나, PR 하나와 짝이 된다. 이슈 템플릿은 `.github/ISSUE_TEMPLATE/`에 있다.
2. `main`에서 **브랜치**를 만든다. 이름은 `{type}/{이슈번호}-{짧은-설명}` 형식이다. `type`은 커밋 type을 그대로 쓴다. 예: `feat/12-order-cancel`,
   `docs/3-erd`.
3. 브랜치에서 **작업**하고 커밋한다. 커밋은 아래 규칙을 따른다.
4. 브랜치를 푸시하고 **PR**을 연다. 본문에 변경 요약과 확인 방법을 적고 `Closes #이슈번호`로 이슈를 연결한다. PR 템플릿은 `.github/PULL_REQUEST_TEMPLATE.md`에 있다.
5. 테스트가 통과하고 스스로 리뷰를 마치면 **머지**한다. 머지 후 브랜치는 삭제한다.

### 머지 방식

머지는 **merge commit**으로 한다.<br>
squash 머지와 rebase 머지는 쓰지 않는다.<br>
브랜치에서 쌓은 커밋이 그대로 `main`에 남아야 하기 때문이다.

- 브랜치의 커밋 이력이 `main`에 보존되고 머지 커밋은 어떤 PR로 들어왔는지를 알려 준다.
- PR 단위로만 보려면 `git log --first-parent main`, 브랜치 작업까지 보려면 `git log`를 쓴다.
- 이력이 그대로 남으므로 브랜치의 커밋도 의미 있는 단위로 쌓는다. 임시 저장용 커밋(`wip`, `fix typo` 반복)은 푸시 전에 정리한다.
- 저장소 설정은 **Allow merge commits**만 켜고 squash, rebase 머지는 끈다. 머지 커밋 메시지의 기본값은 PR 제목과 본문으로 두어 PR 설명이 `main`에 함께 남게 한다.
- `main`은 직접 푸시를 막고 PR을 거치도록 보호한다. CI(`.github/workflows/ci.yml`)의 `build` 검사가 통과해야 머지한다.

### 커밋 메시지

형식은 `type(scope): 한글 설명`이다.<br>
`scope`는 생략할 수 있다.

| type       | 쓰는 때                                      |
| ---------- | -------------------------------------------- |
| `feat`     | 기능을 추가한다.                             |
| `fix`      | 버그를 고친다.                               |
| `refactor` | 동작을 바꾸지 않고 구조를 고친다.            |
| `test`     | 테스트를 추가하거나 고친다.                  |
| `docs`     | 문서를 추가하거나 고친다.                    |
| `style`    | 포맷, 빈 줄처럼 동작과 무관한 모양을 고친다. |
| `chore`    | 빌드, 설정, 의존성을 다룬다.                 |
| `perf`     | 성능을 개선한다.                             |

- 제목은 한글로 쓰고 끝에 마침표를 붙이지 않는다.
- 이유가 필요하면 본문에 불릿으로 적는다.
- 본문 끝에는 빈 줄을 두고 `Issue: #{이슈번호}`를 적는다. 예: `Issue: #22`. 이슈는 PR의 `Closes #{이슈번호}`로 닫으므로 커밋에는 `Closes`를 쓰지 않는다.
- `scope`는 도메인이나 영역 이름을 쓴다. 예: `feat(order): 주문 취소 시 재고 복원`, `docs(adr): ADR-0002 추가`.
- 한 커밋에는 한 가지 일만 담는다. 포맷 정리는 기능 변경과 섞지 않는다.
- 브랜치의 커밋이 머지 후에도 남으므로 **모든 커밋**이 이 형식을 따른다.

## 2. 패키지 구조

패키지 최상위는 ADR-0001의 `common`과 `domain/*`이다.<br>
**도메인 안의 구조**는 아래로 통일한다.

```
dev.hkoikoi.koimall
├── common/
│   ├── config/        # 설정 클래스 (JPA, Security 등)
│   ├── entity/        # BaseEntity
│   ├── exception/     # 공통 예외, 전역 예외 처리
│   ├── response/      # 공통 응답 포맷
│   └── util/
└── domain/{도메인}/
    ├── controller/    # 요청·응답 처리
    ├── service/       # 비즈니스 로직과 트랜잭션. 다른 도메인에 공개
    ├── repository/    # Spring Data JPA. 도메인 안에서만 사용
    ├── entity/        # JPA Entity, 상태값(enum). 도메인 안에서만 사용
    └── dto/           # 요청·응답·도메인 간 전달 객체. 다른 도메인에 공개
```

### 공개 범위

| 패키지       | 같은 도메인 | 다른 도메인 |
| ------------ | :---------: | :---------: |
| `controller` |      O      |      -      |
| `service`    |      O      |      O      |
| `repository` |      O      |      -      |
| `entity`     |      O      |      -      |
| `dto`        |      O      |      O      |

- 다른 도메인은 `service`와 `dto`만 쓴다(ADR-0004).
- 도메인 간 호출 방향은 `order → product`, `order → stock`, `product → stock`만 허용한다. 반대 방향과 순환은 만들지 않는다.

## 3. 계층별 책임

| 계층       | 하는 일                                                                              | 하지 않는 일                                                  |
| ---------- | ------------------------------------------------------------------------------------ | ------------------------------------------------------------- |
| Controller | 요청을 받아 `@Valid`로 검증하고 Service를 호출한다. 응답 DTO를 돌려준다.             | 비즈니스 로직을 두지 않는다. Entity를 받거나 돌려주지 않는다. |
| Service    | 트랜잭션 경계를 정한다. 도메인 간 협력과 Entity → DTO 변환을 트랜잭션 안에서 끝낸다. | Controller나 HTTP 타입에 의존하지 않는다.                     |
| Repository | 데이터를 읽고 쓴다. 쿼리마다 필요한 연관 로딩을 명시한다(ADR-0002).                  | 다른 도메인에서 쓰지 않는다.                                  |
| Entity     | 자기 상태를 바꾸는 규칙을 메서드로 가진다(`Order.cancel()` 등).                      | `setter`를 열지 않는다.                                       |

### Entity

- 기본 생성자는 `protected`로 두고 생성은 정적 팩토리 메서드로 한다.
- 상태를 바꾸는 일은 의미 있는 이름의 메서드로 한다. `setStatus`처럼 값만 바꾸는 `setter`는 만들지 않는다.
- 연관관계와 로딩은 ADR-0002를 따른다. 모든 연관관계는 `LAZY`를 명시한다.
- 식별자, 금액, 시간, Enum 저장 방식은 ADR-0003을 따른다.

### DTO

- DTO는 `record`로 만든다. 요청과 응답은 따로 만든다.
- 이름은 `{동작}{대상}Request`, `{대상}Response` 형식이다. 예: `CreateOrderRequest`, `OrderResponse`.
- 도메인 간에 주고받는 DTO도 `dto` 패키지에 둔다. Entity는 도메인 밖으로 나가지 않는다.

## 4. 이름 규칙

- 클래스는 단수형 명사다(`Order`, `Product`). 테이블은 복수형 snake_case다(`orders`, `products`, ADR-0003).
- 규칙 ID(`OD-07` 등)는 [도메인 규칙](../domain/rules.md)의 것을 그대로 쓴다. 테스트 이름이나 주석에서 규칙을 가리킬 때 사용한다.
- 용어는 [용어집](../requirements/glossary.md)의 영문명을 따른다.

## 5. 테스트

| 구분           | 대상                                      | 방식                                                                             |
| -------------- | ----------------------------------------- | -------------------------------------------------------------------------------- |
| 단위 테스트    | Entity의 상태 변경 규칙, Service의 분기   | 스프링 컨텍스트 없이 실행한다. 협력 객체는 대역으로 바꾼다.                      |
| 통합 테스트    | Repository, 트랜잭션, 도메인 간 협력, API | Testcontainers의 실제 MySQL로 실행한다. 이미지는 `compose.yaml`과 같은 버전이다. |
| 동시성 테스트  | 재고 차감 같은 경합 지점                  | `ExecutorService`와 `CountDownLatch`로 동시에 요청한다.                          |
| 쿼리 수 테스트 | N+1 재현과 해결                           | 쿼리 수를 세어 해결 전후를 비교한다(ADR-0002).                                   |

### 작성 규칙

- **이름**: 테스트 클래스는 영문 `{대상}Tests`, 메서드는 영문 camelCase로 `{동사}{대상}When{조건}` 형식이다. 예:
  `rejectWholeOrderWhenStockIsInsufficient`, `rejectProductWhenPriceIsZero`. 동사는 `reject`(거부), `accept`(허용), `create`
  (생성), `return`(반환)처럼 결과를 나타낸다. 조건이 항상 같은 묶음(예: 마이그레이션 적용 직후의 스키마 검증)은 `...WhenMigrationIsApplied`처럼 통일해도 된다.
- **분리**: 테스트 클래스가 300줄을 넘으면 분리를 검토한다. 준비 코드와 요청 호출의 반복을 먼저 줄이고, 그래도 길면 API나 동작 단위로 나눠 `{대상}{동작}{종류}Tests`로 이름 짓는다. 예:
  `ProductCreateControllerTests`. 나눌 기준이 없으면 그대로 둔다.
- **`@DisplayName`**: 한글로 `[규칙 ID] 조건이면 결과다.` 형식으로 쓴다. 예: `[OD-07] 재고가 부족하면 주문 전체가 실패한다.`. 규칙 ID가 없는 설계 결정은 `[ADR-0003]`
  처럼 ADR 번호를 붙이고, 둘 다 없으면 생략한다.
- **본문 구조**: `// given`, `// when`, `// then` 주석으로 세 구간을 나눈다. `given`에는 준비 데이터를(구조 검증이면 기대하는 값을), `when`에는 검증할 동작을 한 번만,
  `then`에는 단언을 둔다.
- **예외 검증**: `assertThatThrownBy`로 실행과 단언을 한 문장에 묶지 않고, `when`에서 `catchThrowable`로 예외를 받아 `then`에서 `assertThat(thrown)`
  으로 검사한다. 예외가 나지 않아야 하는 경우는 `assertThat(thrown).isNull()`이다.
- **DB 제약 위반**: 예외 메시지에 제약 이름(`ck_products_price` 등)이 들어 있는지도 확인한다. 이름 규칙이 함께 검증된다.
- 단언은 AssertJ를 쓴다.
- **static import**: 단언 메서드(`assertThat`, `assertProblemDetail` 등)는 static import로 쓴다. 픽스처의 메서드와 상수는 static import하지 않고
  클래스명을 붙인다(`CategoryFixture.furniture()`). 지역 변수와 헷갈리지 않고 테스트용 객체임이 드러난다.
- 한 테스트는 한 가지 동작만 검증한다.
- 동시성 테스트로 문제를 먼저 재현하고 해결한 뒤 같은 테스트로 통과를 확인한다. 1단계의 재현 결과는 2단계 개선 전 기준선이 된다.
- `TestcontainersConfiguration`은 `public`이다. 다른 패키지의 통합 테스트도 `@Import`해서 같은 컨테이너 설정을 쓴다.
- 통합 테스트는 `IntegrationTestSupport`를 상속한다. 롤백이 필요한 클래스에만 `@Transactional`을 붙인다.

```java
@Test
@DisplayName("[OD-07] 재고가 부족하면 주문 전체가 실패한다.")
void rejectWholeOrderWhenStockIsInsufficient() {
    // given
    // 재고가 1개인 상품과 3개를 담은 주문 요청을 준비한다.

    // when
    Throwable thrown = catchThrowable(() -> orderService.create(request));

    // then
    assertThat(thrown).isInstanceOf(...)
	// 재고와 주문이 모두 변하지 않았는지도 확인한다.
}
```

## 6. JPA 필수 설정

ADR에서 정한 설정을 `application.yml`에 넣는다.<br>
빠지면 규칙이 지켜지지 않는다.

| 설정                                                                             | 값         | 근거     |
| -------------------------------------------------------------------------------- | ---------- | -------- |
| `spring.jpa.hibernate.ddl-auto`                                                  | `validate` | ADR-0003 |
| `spring.jpa.open-in-view`                                                        | `false`    | ADR-0002 |
| `spring.jpa.properties.hibernate.default_batch_fetch_size`                       | `100`      | ADR-0002 |
| `spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch` | `true`     | ADR-0002 |
| `spring.jpa.properties.hibernate.jdbc.time_zone`                                 | `UTC`      | ADR-0003 |

## 7. 아키텍처 테스트 규칙

구조 규칙은 ArchUnit 테스트로 자동 검증한다.<br>
**규칙의 기준은 이 표 하나다.**<br>
ADR의 후속 작업은 이 표를 가리킨다.

| ID    | 규칙                                                                                                | 근거     |
| ----- | --------------------------------------------------------------------------------------------------- | -------- |
| AR-01 | `common`은 `domain`에 의존하지 않는다.                                                              | ADR-0001 |
| AR-02 | 한 도메인의 클래스는 다른 도메인의 `entity`, `repository` 패키지를 사용하지 않는다.                 | ADR-0001 |
| AR-03 | 다른 도메인에서는 `service`와 `dto` 패키지의 타입에만 접근할 수 있다.                               | ADR-0004 |
| AR-04 | Entity 클래스는 다른 도메인의 Entity 타입을 필드로 갖지 않는다.                                     | ADR-0002 |
| AR-05 | 도메인 간 호출 방향은 `order → product`, `order → stock`, `product → stock`만 허용하고 순환이 없다. | ADR-0004 |
| AR-06 | `controller`는 `repository`에 직접 의존하지 않고 Entity 타입을 인자나 반환값으로 쓰지 않는다.       | ADR-0002 |

- 규칙을 추가하거나 바꾸면 이 표를 먼저 고치고 ADR에서는 번호로 가리킨다.
- ArchUnit 의존성은 첫 아키텍처 테스트를 쓸 때 추가한다.
