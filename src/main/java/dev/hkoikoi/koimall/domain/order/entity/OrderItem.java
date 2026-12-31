package dev.hkoikoi.koimall.domain.order.entity;

import dev.hkoikoi.koimall.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table(name = "order_items")
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseEntity {

	@Id
	@Column(name = "order_item_id")
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false)
	private Order order;

	@Column(nullable = false)
	private Long productId;

	@Column(nullable = false, length = 100)
	private String productName;

	@Column(nullable = false)
	private Long orderPrice;

	@Column(nullable = false)
	private Integer quantity;

	//== 생성 메서드 ==//
	static OrderItem create(Order order, Long productId, String productName, Long orderPrice, Integer quantity) {

		OrderItem orderItem = new OrderItem();

		orderItem.order = order;
		orderItem.productId = productId;
		orderItem.productName = productName;
		orderItem.orderPrice = orderPrice;
		orderItem.quantity = quantity;

		return orderItem;
	}
}
