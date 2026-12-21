package dev.hkoikoi.koimall.domain.stock.entity;

import org.springframework.util.Assert;

import dev.hkoikoi.koimall.common.entity.BaseEntity;
import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table(
	name = "stocks",
	uniqueConstraints = @UniqueConstraint(
		name = "uk_stocks_product_id",
		columnNames = "product_id"
	)
)
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Stock extends BaseEntity {

	@Id
	@Column(name = "stock_id")
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long productId;

	@Column(nullable = false)
	private int quantity;

	//== 생성 메서드 ==//
	public static Stock create(Long productId, int quantity) {

		Stock stock = new Stock();

		stock.productId = productId;
		stock.quantity = quantity;

		return stock;
	}

	//== 비즈니스 로직 ==//
	private static void validatePositive(int quantity) {
		Assert.isTrue(quantity >= 1, () -> "수량은 1 이상이어야 합니다: " + quantity);
	}

	private static void validateWithinIntRange(long result) {
		if (result > Integer.MAX_VALUE) {
			throw new BusinessException(ErrorCode.COMMON_001, "재고 수량이 허용 범위를 넘습니다.");
		}
	}

	private static void validateNotNegative(long result) {
		if (result < 0) {
			throw new BusinessException(ErrorCode.STOCK_002);
		}
	}

	public void decrease(int quantity) {

		validatePositive(quantity);

		if (this.quantity < quantity) {
			throw new BusinessException(
				ErrorCode.STOCK_001,
				"상품 %d의 재고가 부족합니다. 요청 %d개, 남은 수량 %d개입니다."
					.formatted(this.productId, quantity, this.quantity)
			);
		}

		this.quantity -= quantity;
	}

	public void restore(int quantity) {

		validatePositive(quantity);

		long result = (long)this.quantity + quantity;

		validateWithinIntRange(result);

		this.quantity = (int)result;
	}

	public void adjust(int delta) {

		long result = (long)this.quantity + delta;

		validateNotNegative(result);

		validateWithinIntRange(result);

		this.quantity = (int)result;
	}
}
