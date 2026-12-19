package dev.hkoikoi.koimall.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 트랜잭션 밖의 지연 로딩을 잡기 위해 @Transactional 붙이지 않음.
class ProductServiceQueryTests extends IntegrationTestSupport {

	@Autowired
	private ProductService productService;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@AfterEach
	void tearDown() {
		productRepository.deleteAll();
		categoryRepository.deleteAll();
	}

	@Test
	@DisplayName("상품을 조회하면 카테고리 이름을 함께 반환한다.")
	void returnCategoryNameWhenProductExists() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		Product product = productRepository.save(
			Product.create(category, "그랜드 피아노", "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.", 3500000L)
		);

		// when
		ProductResponse response = productService.getProduct(product.getId());

		// then
		assertThat(response.categoryName()).isEqualTo("가구");
	}
}
