package dev.hkoikoi.koimall.domain.stock.entity;

import static dev.hkoikoi.koimall.support.BusinessExceptionAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.hkoikoi.koimall.common.exception.ErrorCode;

class StockTests {

	private static final Long PRODUCT_ID = 1L;

	@Test
	@DisplayName("[ST-05] 재고가 충분하면 요청 수량만큼 차감한다.")
	void decreaseStockWhenStockIsSufficient() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		stock.decrease(3);

		// then
		assertThat(stock.getQuantity()).isEqualTo(7);
	}

	@Test
	@DisplayName("[ST-05] 남은 수량을 모두 요청하면 재고가 0이 된다.")
	void acceptDecreaseWhenQuantityEqualsStock() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		stock.decrease(10);

		// then
		assertThat(stock.getQuantity()).isZero();
	}

	@Test
	@DisplayName("[ST-05] 남은 수량보다 많이 요청하면 차감하지 않고 실패한다.")
	void rejectDecreaseWhenStockIsInsufficient() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		Throwable thrown = catchThrowable(() -> stock.decrease(11));

		// then
		assertBusinessException(thrown, ErrorCode.STOCK_001);

		assertThat(stock.getQuantity()).isEqualTo(10);
	}

	@Test
	@DisplayName("차감 수량이 1 미만이면 실패한다.")
	void rejectDecreaseWhenQuantityIsNotPositive() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		Throwable thrown = catchThrowable(() -> stock.decrease(0));

		// then
		assertThat(thrown)
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("수량은 1 이상이어야 합니다");

		assertThat(stock.getQuantity()).isEqualTo(10);
	}

	@Test
	@DisplayName("[ST-06] 재고를 복원하면 요청 수량만큼 늘어난다.")
	void restoreStockWhenQuantityIsPositive() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);
		stock.decrease(3);

		// when
		stock.restore(3);

		// then
		assertThat(stock.getQuantity()).isEqualTo(10);
	}

	@Test
	@DisplayName("복원 수량이 1 미만이면 실패한다.")
	void rejectRestoreWhenQuantityIsNotPositive() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		Throwable thrown = catchThrowable(() -> stock.restore(0));

		// then
		assertThat(thrown)
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("수량은 1 이상이어야 합니다");

		assertThat(stock.getQuantity()).isEqualTo(10);
	}

	@Test
	@DisplayName("[ST-04] 증감량이 양수면 재고가 늘어난다.")
	void increaseStockWhenDeltaIsPositive() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		stock.adjust(5);

		// then
		assertThat(stock.getQuantity()).isEqualTo(15);
	}

	@Test
	@DisplayName("[ST-04] 증감량이 음수면 재고가 줄어든다.")
	void decreaseStockWhenDeltaIsNegative() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		stock.adjust(-3);

		// then
		assertThat(stock.getQuantity()).isEqualTo(7);
	}

	@Test
	@DisplayName("[ST-02] 조정 결과가 0이면 재고를 0으로 바꾼다.")
	void acceptAdjustWhenResultIsZero() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		stock.adjust(-10);

		// then
		assertThat(stock.getQuantity()).isZero();
	}

	@Test
	@DisplayName("[ST-04] 조정 결과가 음수면 수량을 바꾸지 않고 실패한다.")
	void rejectAdjustWhenResultIsNegative() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, 10);

		// when
		Throwable thrown = catchThrowable(() -> stock.adjust(-11));

		// then
		assertBusinessException(thrown, ErrorCode.STOCK_002);

		assertThat(stock.getQuantity()).isEqualTo(10);
	}

	@Test
	@DisplayName("[ST-08] 조정 결과가 INT 범위를 넘으면 수량을 바꾸지 않고 실패한다.")
	void rejectAdjustWhenResultExceedsIntRange() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, Integer.MAX_VALUE);

		// when
		Throwable thrown = catchThrowable(() -> stock.adjust(1));

		// then
		assertBusinessException(thrown, ErrorCode.COMMON_001);

		assertThat(stock.getQuantity()).isEqualTo(Integer.MAX_VALUE);
	}

	@Test
	@DisplayName("[ST-08] 복원 결과가 INT 범위를 넘으면 수량을 바꾸지 않고 실패한다.")
	void rejectRestoreWhenResultExceedsIntRange() {

		// given
		Stock stock = Stock.create(PRODUCT_ID, Integer.MAX_VALUE);

		// when
		Throwable thrown = catchThrowable(() -> stock.restore(1));

		// then
		assertBusinessException(thrown, ErrorCode.COMMON_001);

		assertThat(stock.getQuantity()).isEqualTo(Integer.MAX_VALUE);
	}
}
