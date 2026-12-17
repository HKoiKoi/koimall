-- V1__init.sql: 1단계 초기 스키마

-- members: 회원 정보
CREATE TABLE members
(
    member_id  BIGINT       NOT NULL AUTO_INCREMENT,
    email      VARCHAR(255) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    name       VARCHAR(30)  NOT NULL,
    role       VARCHAR(20)  NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (member_id),
    CONSTRAINT uk_members_email UNIQUE (email)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- categories: 상품 카테고리 정보
CREATE TABLE categories
(
    category_id BIGINT      NOT NULL AUTO_INCREMENT,
    name        VARCHAR(50) NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (category_id),
    CONSTRAINT uk_categories_name UNIQUE (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- products: 상품 정보
CREATE TABLE products
(
    product_id  BIGINT       NOT NULL AUTO_INCREMENT,
    category_id BIGINT       NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    price       BIGINT       NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (product_id),
    CONSTRAINT fk_products_category_id FOREIGN KEY (category_id) REFERENCES categories (category_id),
    CONSTRAINT ck_products_price CHECK ( price >= 1 )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- stocks: 상품 재고 정보
CREATE TABLE stocks
(
    stock_id   BIGINT      NOT NULL AUTO_INCREMENT,
    product_id BIGINT      NOT NULL,
    quantity   INT         NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (stock_id),
    CONSTRAINT uk_stocks_product_id UNIQUE (product_id),
    CONSTRAINT ck_stocks_quantity CHECK ( quantity >= 0 )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- orders: 주문 정보
CREATE TABLE orders
(
    order_id    BIGINT      NOT NULL AUTO_INCREMENT,
    member_id   BIGINT      NOT NULL,
    status      VARCHAR(20) NOT NULL,
    total_price BIGINT      NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (order_id),
    INDEX idx_orders_member_id_order_id (member_id, order_id),
    CONSTRAINT ck_orders_total_price CHECK ( total_price >= 0 )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- order_items: 주문 상품 정보
CREATE TABLE order_items
(
    order_item_id BIGINT       NOT NULL AUTO_INCREMENT,
    order_id      BIGINT       NOT NULL,
    product_id    BIGINT       NOT NULL,
    product_name  VARCHAR(100) NOT NULL,
    order_price   BIGINT       NOT NULL,
    quantity      INT          NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (order_item_id),
    CONSTRAINT fk_order_items_order_id FOREIGN KEY (order_id) REFERENCES orders (order_id),
    CONSTRAINT uk_order_items_order_id_product_id UNIQUE (order_id, product_id),
    CONSTRAINT ck_order_items_order_price CHECK ( order_price >= 1 ),
    CONSTRAINT ck_order_items_quantity CHECK ( quantity >= 1 )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
