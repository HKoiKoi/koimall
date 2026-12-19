package dev.hkoikoi.koimall.domain.product.entity;

import dev.hkoikoi.koimall.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

@Table(name = "products")
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseEntity {

	@Id
	@Column(name = "product_id")
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private Category category;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 5000)
	private String description;

	@Column(nullable = false)
	private Long price;

	@Column(nullable = false, length = 20)
	@Enumerated(EnumType.STRING)
	private ProductStatus status;

	//== 생성 메서드 ==//
	public static Product create(Category category, String name, String description, Long price) {

		Product product = new Product();

		product.category = category;
		product.name = name;
		product.description = description;
		product.price = price;
		product.status = ProductStatus.ON_SALE;

		return product;
	}

	//== 비즈니스 로직 ==//
	public void update(Category category, String name, String description, Long price) {

		changeCategory(category);
		changeName(name);
		changeDescription(description);
		changePrice(price);
	}

	public void stop() {
		this.status = ProductStatus.STOPPED;
	}

	private void changeCategory(Category category) {
		if (category != null) {
			this.category = category;
		}
	}

	private void changeName(String name) {
		if (name != null) {
			this.name = name;
		}
	}

	private void changeDescription(String description) {
		if (description != null) {
			this.description = description.isEmpty() ? null : description;
		}
	}

	private void changePrice(Long price) {
		if (price != null) {
			this.price = price;
		}
	}
}
