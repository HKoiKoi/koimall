package dev.hkoikoi.koimall.domain.product.entity;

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
	name = "categories",
	uniqueConstraints = @UniqueConstraint(
		name = "uk_categories_name",
		columnNames = "name"
	)
)
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category extends BaseEntity {

	@Id
	@Column(name = "category_id")
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 50)
	private String name;

	//== 생성 메서드 ==//
	public static Category create(String name) {

		Category category = new Category();

		category.name = name;

		return category;
	}

	//== 비즈니스 로직 ==//
	public void changeName(String name) {
		this.name = name;
	}
}
