package dev.hkoikoi.koimall.domain.stock.entity;

import dev.hkoikoi.koimall.common.entity.BaseEntity;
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

}
