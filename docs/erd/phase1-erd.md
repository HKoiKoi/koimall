# 1단계 ERD

- 상태: 확정
- 날짜: 2026-12-19
- 대상 단계: 1단계 모놀리식 + JPA
- 관련 문서: [도메인 규칙](../domain/rules.md), [용어집](../requirements/glossary.md), [ADR-0002](../adr/0002-jpa-association-rules.md), [ADR-0003](../adr/0003-identifier-and-data-types.md), [ADR-0006](../adr/0006-pk-column-naming.md)

도메인 규칙과 ADR에서 정한 내용을 테이블로 옮긴다.<br>
이 문서가 Flyway `V1__init.sql`의 원본이다.

## 다이어그램

실선은 **같은 도메인 안의 외래 키**이고, 점선은 **도메인 간 ID 참조**다.<br>
점선 관계에는 DB 외래 키를 걸지 않는다(ADR-0003).

```mermaid
erDiagram
    members {
        BIGINT member_id PK
        VARCHAR(255) email UK
        VARCHAR(255) password "BCrypt 해시"
        VARCHAR(30) name
        VARCHAR(20) role "USER, ADMIN"
        DATETIME(6) created_at
        DATETIME(6) updated_at
    }
    categories {
        BIGINT category_id PK
        VARCHAR(50) name UK
        DATETIME(6) created_at
        DATETIME(6) updated_at
    }
    products {
        BIGINT product_id PK
        BIGINT category_id FK
        VARCHAR(100) name
        TEXT description "NULL 허용"
        BIGINT price "원 단위, 1 이상"
        VARCHAR(20) status "ON_SALE, STOPPED"
        DATETIME(6) created_at
        DATETIME(6) updated_at
    }
    stocks {
        BIGINT stock_id PK
        BIGINT product_id UK "ID 참조"
        INT quantity "0 이상"
        DATETIME(6) created_at
        DATETIME(6) updated_at
    }
    orders {
        BIGINT order_id PK
        BIGINT member_id "ID 참조"
        VARCHAR(20) status "ORDERED, CANCELED"
        BIGINT total_price "원 단위"
        DATETIME(6) created_at
        DATETIME(6) updated_at
    }
    order_items {
        BIGINT order_item_id PK
        BIGINT order_id FK
        BIGINT product_id "ID 참조"
        VARCHAR(100) product_name "주문 시점 사본"
        BIGINT order_price "주문 시점 가격, 1 이상"
        INT quantity "1 이상"
        DATETIME(6) created_at
        DATETIME(6) updated_at
    }

    categories ||--o{ products : "category_id"
    orders ||--|{ order_items : "order_id"
    members ||..o{ orders : "member_id"
    products ||..o{ order_items : "product_id"
    products ||..|| stocks : "product_id"
```

## 공통 규칙

모든 테이블이 따르는 원칙이다.<br>
근거는 ADR-0003과 ADR-0006이다.

| 항목        | 규칙                                                                                                                                                                                                                                                                             |
| ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| PK          | `{단수 테이블명}_id BIGINT AUTO_INCREMENT`. 예: `members`의 PK는 `member_id`다. 다른 테이블이 이 값을 가리키는 컬럼(외래 키, ID 참조)도 같은 이름을 쓴다. 엔티티 필드는 `id`로 두고 `@Column(name = "member_id")`처럼 컬럼 이름을 지정한다. 엔티티는 `Long`과 `IDENTITY`를 쓴다. |
| 생성·수정일 | `created_at`, `updated_at`을 `DATETIME(6) NOT NULL`로 둔다. UTC로 저장하고 앱이 값을 채운다(DB 기본값 없음).                                                                                                                                                                     |
| 금액        | `BIGINT`, 원 단위 정수다.                                                                                                                                                                                                                                                        |
| 수량        | `INT`다. 금액과 달리 합계로 21억을 넘을 일이 없다.                                                                                                                                                                                                                               |
| 상태값      | `VARCHAR(20)`에 Enum 이름(`STRING`)으로 저장한다.                                                                                                                                                                                                                                |
| 문자 집합   | `utf8mb4`, 엔진은 `InnoDB`다.                                                                                                                                                                                                                                                    |
| 삭제        | 삭제 기능이 없다. 외래 키의 `ON DELETE`는 기본값(`RESTRICT`)을 쓴다.                                                                                                                                                                                                             |
| 제약 이름   | 외래 키 `fk_{테이블}_{컬럼}`, 유니크 `uk_{테이블}_{컬럼}`, 체크 `ck_{테이블}_{내용}`, 일반 인덱스 `idx_{테이블}_{컬럼}`                                                                                                                                                          |

## 테이블 정의

생성·수정일(`created_at`, `updated_at`)은 모든 테이블에 있으므로 아래 표에서 생략한다.

### `members`

| 컬럼        | 타입           | NULL | 제약                      | 설명                                                | 규칙  |
| ----------- | -------------- | ---- | ------------------------- | --------------------------------------------------- | ----- |
| `member_id` | `BIGINT`       | X    | PK                        | 식별자다.                                           |       |
| `email`     | `VARCHAR(255)` | X    | `uk_members_email` 유니크 | 로그인 ID다. 대소문자를 구분하지 않고 비교한다.     | MB-01 |
| `password`  | `VARCHAR(255)` | X    |                           | BCrypt 해시다. 평문은 저장하지 않는다.              | MB-02 |
| `name`      | `VARCHAR(30)`  | X    |                           | 이름이다. 1자 이상 30자 이하다.                     | MB-03 |
| `role`      | `VARCHAR(20)`  | X    |                           | `USER` 또는 `ADMIN`이다. 가입 시 `USER`로 저장한다. | MB-04 |

- MySQL 8.4의 기본 정렬 규칙(`utf8mb4_0900_ai_ci`)은 대소문자를 구분하지 않아 `uk_members_email`이 대소문자만 다른 이메일도 막는다. 앱은 그래도 저장 전에 이메일을 소문자로 바꾼다.

### `categories`

| 컬럼          | 타입          | NULL | 제약                        | 설명               | 규칙  |
| ------------- | ------------- | ---- | --------------------------- | ------------------ | ----- |
| `category_id` | `BIGINT`      | X    | PK                          | 식별자다.          |       |
| `name`        | `VARCHAR(50)` | X    | `uk_categories_name` 유니크 | 카테고리 이름이다. | CT-01 |

### `products`

| 컬럼          | 타입           | NULL | 제약                                                 | 설명                                                       | 규칙         |
| ------------- | -------------- | ---- | ---------------------------------------------------- | ---------------------------------------------------------- | ------------ |
| `product_id`  | `BIGINT`       | X    | PK                                                   | 식별자다.                                                  |              |
| `category_id` | `BIGINT`       | X    | `fk_products_category_id` → `categories.category_id` | 상품은 카테고리 하나에 속한다.                             | PD-01        |
| `name`        | `VARCHAR(100)` | X    |                                                      | 상품명이다. 필수이며 100자 이하다.                         | PD-02        |
| `description` | `TEXT`         | O    |                                                      | 상품 설명이다. 5,000자 이하이며 애플리케이션에서 검증한다. | PD-08        |
| `price`       | `BIGINT`       | X    | `ck_products_price`: `price >= 1`                    | 현재 판매 가격이다. 원 단위 정수다.                        | PD-02        |
| `status`      | `VARCHAR(20)`  | X    |                                                      | `ON_SALE` 또는 `STOPPED`이다.                              | PD-03, PD-04 |

### `stocks`

| 컬럼         | 타입     | NULL | 제약                                            | 설명                                            | 규칙         |
| ------------ | -------- | ---- | ----------------------------------------------- | ----------------------------------------------- | ------------ |
| `stock_id`   | `BIGINT` | X    | PK                                              | 식별자다.                                       |              |
| `product_id` | `BIGINT` | X    | `uk_stocks_product_id` 유니크. **외래 키 없음** | 상품 하나에 재고가 하나다. 도메인 간 ID 참조다. | ST-01        |
| `quantity`   | `INT`    | X    | `ck_stocks_quantity`: `quantity >= 0`           | 지금 판매할 수 있는 개수다.                     | ST-02, ST-03 |

### `orders`

| 컬럼          | 타입          | NULL | 제약                                                    | 설명                                  | 규칙         |
| ------------- | ------------- | ---- | ------------------------------------------------------- | ------------------------------------- | ------------ |
| `order_id`    | `BIGINT`      | X    | PK                                                      | 식별자다.                             |              |
| `member_id`   | `BIGINT`      | X    | `idx_orders_member_id_order_id`(복합). **외래 키 없음** | 주문한 회원이다. 도메인 간 ID 참조다. | OD-01, OD-14 |
| `status`      | `VARCHAR(20)` | X    |                                                         | `ORDERED` 또는 `CANCELED`다.          | OD-09, OD-13 |
| `total_price` | `BIGINT`      | X    | `ck_orders_total_price`: `total_price >= 0`             | 서버가 계산한 총 주문 금액이다.       | OD-06        |

- 복합 인덱스 `idx_orders_member_id_order_id (member_id, order_id)`는 "내 주문 목록 최신순"(`O-02`)을 위한 것이다.

### `order_items`

| 컬럼            | 타입           | NULL | 제약                                             | 설명                                  | 규칙  |
| --------------- | -------------- | ---- | ------------------------------------------------ | ------------------------------------- | ----- |
| `order_item_id` | `BIGINT`       | X    | PK                                               | 식별자다.                             |       |
| `order_id`      | `BIGINT`       | X    | `fk_order_items_order_id` → `orders.order_id`    | 소속 주문이다.                        |       |
| `product_id`    | `BIGINT`       | X    | **외래 키 없음**                                 | 주문한 상품이다. 도메인 간 ID 참조다. | OD-04 |
| `product_name`  | `VARCHAR(100)` | X    |                                                  | 주문 시점의 상품명 사본이다.          | OD-05 |
| `order_price`   | `BIGINT`       | X    | `ck_order_items_order_price`: `order_price >= 1` | 주문 시점의 가격 사본이다.            | OD-05 |
| `quantity`      | `INT`          | X    | `ck_order_items_quantity`: `quantity >= 1`       | 주문 수량이다.                        | OD-03 |

- `uk_order_items_order_id_product_id (order_id, product_id)` 유니크 제약이 있다. 한 주문에 같은 상품을 두 줄 넣을 수 없다(`OD-03`). `order_id`로 시작하므로 외래 키 `fk_order_items_order_id`의 인덱스 역할도 한다.
- 주문 상품 금액(`order_price × quantity`)은 저장하지 않고 계산한다. 총 주문 금액은 `orders.total_price`에 있다.

## 도메인 간 ID 참조

DB 외래 키를 걸지 않는 참조다(ADR-0003).<br>
대상이 존재하는지는 Service가 확인한다.

| 컬럼                     | 가리키는 곳           | 확인하는 곳                                                                  |
| ------------------------ | --------------------- | ---------------------------------------------------------------------------- |
| `orders.member_id`       | `members.member_id`   | 인증된 회원의 ID를 쓴다.                                                     |
| `order_items.product_id` | `products.product_id` | `OrderService`가 `ProductService`로 상품을 조회해 확인한다(`OD-04`).         |
| `stocks.product_id`      | `products.product_id` | `ProductService`가 상품을 등록할 때 `StockService`를 호출해 만든다(`CO-03`). |

## 엔티티와 연관관계

JPA 매핑은 ADR-0002를 따른다.<br>
도메인 안의 연관관계만 객체로 연결한다.

| 엔티티      | 테이블        | 연관관계                                                                            |
| ----------- | ------------- | ----------------------------------------------------------------------------------- |
| `Member`    | `members`     | 없다.                                                                               |
| `Category`  | `categories`  | 없다. 카테고리에서 상품 컬렉션을 두지 않는다.                                       |
| `Product`   | `products`    | `Category`에 대한 `@ManyToOne(LAZY)`, 단방향이다.                                   |
| `Stock`     | `stocks`      | 없다. `productId` 컬럼만 둔다.                                                      |
| `Order`     | `orders`      | `OrderItem`에 대한 `@OneToMany`, 양방향이다. 루트 Entity다. `memberId` 컬럼만 둔다. |
| `OrderItem` | `order_items` | `Order`에 대한 `@ManyToOne(LAZY)`이며 연관관계의 주인이다. `productId` 컬럼만 둔다. |

## 규칙이 지켜지는 위치

도메인 규칙 중 DB 제약으로 막는 것과 앱에서만 지키는 것을 나눈다.

| 규칙                              | DB 제약                                                         | 앱(Service·Entity)                             |
| --------------------------------- | --------------------------------------------------------------- | ---------------------------------------------- |
| MB-01 이메일 유일                 | `uk_members_email`                                              | 저장 전 소문자 변환, 중복 시 예외 변환         |
| CT-01 카테고리 이름 유일          | `uk_categories_name`                                            | 중복 시 예외 변환                              |
| PD-02 가격 1원 이상               | `ck_products_price`                                             | 입력 검증(`@Valid`)                            |
| ST-01 상품당 재고 하나            | `uk_stocks_product_id`                                          | 상품 등록과 재고 생성을 같은 트랜잭션으로 처리 |
| ST-02 재고 0 이상                 | `ck_stocks_quantity`                                            | 차감 전 부족 여부를 확인                       |
| OD-03 수량 1 이상, 상품 중복 금지 | `ck_order_items_quantity`, `uk_order_items_order_id_product_id` | 입력 검증, 중복 상품 거부                      |
| OD-04 판매 중인 상품만            | 없음                                                            | 상품 상태와 존재 확인                          |
| OD-07, OD-08 전체 성공·실패       | 없음                                                            | 하나의 트랜잭션, 실패 시 롤백                  |
| OD-10, OD-11 취소 조건            | 없음                                                            | `Order.cancel()`이 상태를 확인                 |

- 재고가 음수가 되는 것은 `ck_stocks_quantity`가 마지막으로 막는다. 락이 없는 1단계에서는 동시 주문 중 일부가 이 제약에 걸려 실패할 수 있다. 다만 갱신 유실로 재고가 실제보다 많이 남는 초과 판매는 이 제약으로 막지 못한다. 두 현상 모두 "알려진 한계"(`rules.md` 6장)로 재현할 대상이다.

## 1단계에서 일부러 두지 않는 것

2단계에서 측정한 근거로 추가한다.<br>
개선 전후를 수치로 남기려고 지금은 최소로 둔다.

| 항목                                   | 이유와 시점                                                                                     |
| -------------------------------------- | ----------------------------------------------------------------------------------------------- |
| 상품 목록용 인덱스(상태·가격·카테고리) | 2단계에서 `EXPLAIN`으로 필요성을 보인 뒤 추가한다. 지금은 외래 키 인덱스만 둔다.                |
| 상품명 검색 인덱스                     | `LIKE '%키워드%'`는 일반 인덱스를 못 쓴다. 2단계에서 개선하고 3단계에서 벡터 검색으로 확장한다. |
| 낙관적 락용 `version` 컬럼             | 2단계에서 락 방식을 비교할 때 마이그레이션으로 추가한다.                                        |
| 취소 시각(`canceled_at`)               | 도메인 규칙에 없다. 필요해지면 추가하고, 지금은 `updated_at`으로 갈음한다.                      |

## Flyway 작성 순서

`V1__init.sql`의 생성 순서는 외래 키 의존에 따른다.

1. `categories`, `members`
2. `products`(→ `categories`)
3. `stocks`
4. `orders`
5. `order_items`(→ `orders`)

`stocks`와 `orders`는 다른 도메인을 외래 키로 가리키지 않으므로 순서가 자유롭다.<br>
도메인 단위로 묶어 쓰면 4단계에서 도메인별로 나눌 때 편하다.
