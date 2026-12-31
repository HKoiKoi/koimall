package dev.hkoikoi.koimall.domain.order.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.hkoikoi.koimall.common.entity.BaseEntity;
import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table(name = "orders")
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseEntity {

	@Id
	@Column(name = "order_id")
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long memberId;

	@Column(nullable = false, length = 20)
	@Enumerated(EnumType.STRING)
	private OrderStatus status;

	@Column(nullable = false)
	private Long totalPrice;

	@OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST, fetch = FetchType.LAZY)
	private List<OrderItem> items = new ArrayList<>();

	//== 생성 메서드 ==//
	public static Order create(Long memberId) {

		Order order = new Order();

		order.memberId = memberId;
		order.status = OrderStatus.ORDERED;
		order.totalPrice = 0L;

		return order;
	}

	//== 연관관계 편의 메서드 ==//
	public void addItem(Long productId, String productName, Long orderPrice, Integer quantity) {

		try {
			totalPrice = Math.addExact(totalPrice, Math.multiplyExact(orderPrice, (long)quantity));
		} catch (ArithmeticException e) {
			throw new BusinessException(ErrorCode.COMMON_001, "주문 금액이 허용 범위를 넘습니다.");
		}

		items.add(OrderItem.create(this, productId, productName, orderPrice, quantity));
	}

	public List<OrderItem> getItems() {
		return Collections.unmodifiableList(items);
	}
}
