# ADR-0002: 연관관계는 도메인 안에서만 맺고 지연 로딩과 단방향을 기본으로 한다

- 상태: 채택
- 날짜: 2026-12-17
- 관련 단계: 1단계 모놀리식

## 맥락

1단계의 핵심 학습 목표는 JPA 연관관계 매핑과 N+1 문제의 재현 · 해결이다.<br>
그런데 ADR-0001은 도메인 간 Entity 참조를 금지하고 ID로만 참조하게 했다.<br>
그러면 연관관계는 도메인 안에서만 맺을 수 있다.

- 도메인 안의 연관관계는 두 쌍이다. 주문-주문 상품(1:N)과 상품-카테고리(N:1). 이 두 쌍으로 컬렉션 N+1, to-one N+1, fetch join, `@EntityGraph`, 배치 페치, 컬렉션 fetch join과 페이징의 충돌까지 재현할 수 있다.
- 도메인 간 조회는 ID 목록을 모아 `IN`으로 가져온다(ADR-0004). 이 방식은 연관관계 매핑이 아니라서 JPA 연관관계 학습 범위에서는 빠진다.
- JPA에서 연관관계 설정은 사고가 잦은 곳이다. `@ManyToOne`과 `@OneToOne`의 기본 페치는 `EAGER`로 시작한다. 설정을 안 하면 N+1이 숨어서 생긴다.
- Spring Boot는 웹 앱에서 기본으로 Open EntityManager in View(OSIV)를 켠다. 이 상태에서는 Controller까지 지연 로딩이 가능해서 쿼리가 어디서 나가는지 추적하기 어렵다.

## 검토한 대안

### 연관관계의 범위

| 대안                                                 | 장점                                                     | 단점                                                        |
| ---------------------------------------------------- | -------------------------------------------------------- | ----------------------------------------------------------- |
| A. 도메인 안에서만 맺고 도메인 간에는 ID로 참조한다. | ADR-0001과 일치한다. 4단계 분리 때 끊을 연관관계가 없다. | JPA 연관관계 학습 범위가 도메인 안의 두 쌍으로 한정된다.    |
| B. 도메인 간에도 `@ManyToOne`을 허용한다.            | 학습 범위가 넓고 JOIN으로 한 번에 조회할 수 있다.        | ADR-0001 위반이다. 4단계에서 연관관계를 전부 걷어내야 한다. |

### 방향

| 대안                       | 장점                                                  | 단점                                                                                  |
| -------------------------- | ----------------------------------------------------- | ------------------------------------------------------------------------------------- |
| A. 단방향을 기본으로 한다. | 연관관계의 주인이 분명하고 순환 참조가 생기지 않는다. | 반대쪽에서 탐색하려면 별도 쿼리가 필요하다.                                           |
| B. 양방향을 기본으로 한다. | 어느 쪽에서든 탐색할 수 있다.                         | 주인 혼동, 편의 메서드 누락, `toString`·JSON 직렬화의 무한 순환 같은 사고가 늘어난다. |

## 결정

### 연관관계 범위와 목록

연관관계는 **같은 도메인 안에서만** 맺는다(범위 대안 A). 다른 도메인은 ID 컬럼으로만 참조한다.

| 관계                    | 매핑                               | 방향   | 로딩   | 비고                                                                       |
| ----------------------- | ---------------------------------- | ------ | ------ | -------------------------------------------------------------------------- |
| `Product` → `Category`  | `@ManyToOne`                       | 단방향 | `LAZY` | `Category`에 상품 컬렉션을 두지 않는다. 카테고리별 상품은 쿼리로 조회한다. |
| `Order` ↔ `OrderItem`   | `@OneToMany` / `@ManyToOne`        | 양방향 | `LAZY` | 방향 원칙의 예외다. `OrderItem`이 연관관계의 주인이다(FK `order_id`).      |
| `OrderItem` → `Product` | 없음. `productId`를 컬럼으로 둔다. | -      | -      | 도메인 간이므로 ID 참조다. 이름과 가격은 주문 시점 사본을 쓴다(`OD-05`).   |
| `Order` → `Member`      | 없음. `memberId`를 컬럼으로 둔다.  | -      | -      | 도메인 간이므로 ID 참조다.                                                 |
| `Stock` → `Product`     | 없음. `productId`를 컬럼으로 둔다. | -      | -      | 도메인 간이므로 ID 참조다. `product_id`는 유니크다(`ST-01`).               |

### 방향과 집합 경계

- 단방향을 기본으로 한다(방향 대안 A). 양방향은 `Order` ↔ `OrderItem`처럼 **부모가 자식 목록을 소유하고 자식이 부모의 FK를 가지는 경우**에만 쓴다.
- 양방향에서는 연관관계 편의 메서드(`Order.addItem`)로만 관계를 바꾼다. 컬렉션을 직접 수정하지 않는다. 컬렉션은 `List`로 두고 수정 불가한 뷰로만 노출한다.
- `Order`는 집합의 루트다. `OrderItem`은 `Order`를 통해서만 만들고 조회한다. `OrderItem` 전용 Repository는 만들지 않는다.
- cascade는 집합 안에서만 `PERSIST`로 쓴다(`Order` → `OrderItem`). `REMOVE`와 `orphanRemoval`은 쓰지 않는다. 삭제 기능이 없기 때문이다(ADR-0003). `Product` → `Category`에는 cascade를 걸지 않는다.

### 로딩

- 모든 연관관계에 `FetchType.LAZY`를 **명시**한다. `@ManyToOne`과 `@OneToOne`의 기본은 `EAGER`로 시작한다. `EAGER`는 쓰지 않는다.
- 연관 데이터는 쿼리마다 필요한 만큼 명시적으로 로딩한다. 수단은 상황에 따라 고른다.

| 상황                                                   | 사용하는 수단                                                                       |
| ------------------------------------------------------ | ----------------------------------------------------------------------------------- |
| to-one 연관(`Product` → `Category`)을 함께 읽음        | `fetch join` 또는 `@EntityGraph`.                                                   |
| 컬렉션(`Order` → `OrderItem`)을 함께 읽음, 페이징 없음 | 컬렉션 `fetch join`. 한 쿼리에서 컬렉션은 하나만 함께 읽는다.                       |
| 컬렉션을 함께 읽음, **페이징 필요**                    | 컬렉션 `fetch join`을 쓰지 않는다. `default_batch_fetch_size`로 `IN` 배치 조회한다. |
| 연관 데이터가 필요 없음                                | 아무것도 로딩하지 않는다. 필요한 컬럼만 DTO로 바로 조회하는 방법도 쓴다.            |

- 컬렉션 `fetch join`과 페이징을 같이 쓰면 Hibernate가 전체를 읽어 메모리에서 자를 수 있다. 실수를 막으려고 `hibernate.query.fail_on_pagination_over_collection_fetch`를 켜서 에러로 만든다.
- `hibernate.default_batch_fetch_size`는 100으로 시작한다. 2단계 측정 결과로 조정한다.

### 트랜잭션과 DTO

- `spring.jpa.open-in-view`를 `false`로 둔다. 지연 로딩은 Service의 트랜잭션 안에서만 일어난다.
- Entity → DTO 변환은 Service 안(트랜잭션 안)에서 끝낸다. Controller에는 Entity를 넘기지 않는다.
- 조회 전용 Service 메서드에는 `@Transactional(readOnly = true)`를 쓴다.

### 학습 방법

- N+1은 피하는 것에서 끝내지 않고 **먼저 재현**한다. 의도적으로 나쁜 쿼리를 짜서 쿼리 수를 확인하고 해결 수단마다 쿼리 수가 어떻게 줄어드는지 테스트로 남긴다.

## 결과

- 장점:
  - 연관관계 사고가 날 자리가 줄어들고 쿼리가 나가는 위치가 Service 안으로 모인다.
  - 4단계에서 끊을 연관관계가 없다.
  - N+1 재현과 해결이 테스트와 문서로 남아 포트폴리오 근거가 된다.
- 단점 / 감수하는 비용:
  - 쿼리마다 로딩 전략을 직접 정해야 한다. 빠뜨리면 N+1이 나거나 `LazyInitializationException`이 난다.
  - OSIV를 끄면 Controller나 직렬화 단계에서 지연 로딩이 안 되므로 DTO 변환 위치를 지켜야 한다.
  - 도메인 간 JOIN이 없어서 JOIN 중심의 JPA 학습(QueryDSL로 다른 도메인과 조인 등)은 하지 못한다.
  - 다대다, 상속 매핑, 복합 키는 이 프로젝트에서 다루지 않는다.
- 후속 작업:
  - [ ] `application.yml`에 `spring.jpa.open-in-view: false`, `hibernate.default_batch_fetch_size: 100`, `hibernate.query.fail_on_pagination_over_collection_fetch: true`를 넣는다.
  - [ ] ERD 문서에 위 연관관계 목록을 반영한다.
  - [ ] 쿼리 수를 검증하는 방법(Hibernate Statistics 등)을 정하고 N+1 재현 테스트를 쓴다.
  - [ ] ArchUnit 규칙은 [개발 컨벤션](../conventions/development.md)의 「아키텍처 테스트 규칙」(`AR-02`, `AR-04`)으로 관리한다.

## 근거 자료

- Hibernate 문서: 컬렉션을 fetch join한 쿼리에 offset/limit 페이징을 쓰면 Hibernate가 메모리에서 제한을 적용할 수 있다. `hibernate.query.fail_on_pagination_over_collection_fetch`로 이를 에러로 바꿀 수 있다.
- Hibernate 문서: `hibernate.default_batch_fetch_size`에 1보다 큰 값을 주면 배치 페치가 켜진다.
- Hibernate 문서: `@ManyToOne`, `@OneToOne`의 페치 기본은 `EAGER`로 시작하고 컬렉션은 기본이 지연 로딩이다.
- Spring Boot 문서: 웹 애플리케이션에서는 `OpenEntityManagerInViewInterceptor`가 기본 등록되고 `spring.jpa.open-in-view=false`로 끌 수 있다.
- [ADR-0001](0001-modular-monolith.md), [ADR-0003](0003-identifier-and-data-types.md), [ADR-0004](0004-domain-collaboration.md), [도메인 규칙](../domain/rules.md)의 `OD-05`, `ST-01`
