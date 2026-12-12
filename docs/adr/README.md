# Architecture Decision Records

설계 결정과 **그 이유**를 남기는 문서입니다.

## 언제 쓰나

- 되돌리기 어려운 결정 (연관관계 구조, 서비스 분리, 메시징 도입 등)
- 대안을 비교해서 고른 결정 (비관적 락 vs 낙관적 락 vs Redis 분산 락 등)

## 작성 방법

1. `0000-template.md`를 복사해 `NNNN-kebab-case-title.md`로 만듭니다.
2. 번호는 순서대로 붙이고 재사용하지 않습니다.
3. 아래 목록에 한 줄을 추가합니다.
4. Accepted 상태의 결정이 바뀌면 본문을 고치지 말고 새 ADR을 쓰고, 기존 ADR의 상태만 바꿉니다.

## 상태

- `Proposed`: 검토 중
- `Accepted`: 채택
- `Deprecated`: 더 이상 적용하지 않음
- `Superseded by ADR-NNNN`: 다른 결정으로 대체됨

## 목록

| 번호                                        | 제목           | 상태     | 날짜       |
| ------------------------------------------- | -------------- | -------- | ---------- |
| [0001](0001-stock-deduction-timing.md)      | 재고 차감 시점 | Accepted | 2026-12-09 |
| [0002](0002-separate-stock-from-product.md) | 재고 분리      | Accepted | 2026-12-09 |
| [0003](0003-authentication-method.md)       | 인증 방식      | Accepted | 2026-12-09 |
| [0004](0004-soft-delete-product.md)         | 상품 삭제 방식 | Accepted | 2026-12-09 |
