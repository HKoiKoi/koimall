package dev.hkoikoi.koimall.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import dev.hkoikoi.koimall.domain.product.dto.UpdateProductRequest;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 커밋된 결과를 DB에서 다시 읽어 확인하기 위해 @Transactional 붙이지 않음.
class ProductServiceUpdateTests extends IntegrationTestSupport {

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
	@DisplayName("가격만 보내면 나머지 필드는 바꾸지 않는다.")
	void updateOnlyPriceWhenOtherFieldsAreAbsent() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		Product product = productRepository.save(
			Product.create(category, "그랜드 피아노", "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.", 3500000L)
		);

		// when
		productService.updateProduct(product.getId(), new UpdateProductRequest(null, null, null, 4000000L));

		// then
		Product updatedProduct = productRepository.findById(product.getId()).orElseThrow();
		assertThat(updatedProduct.getName()).isEqualTo("그랜드 피아노");
		assertThat(updatedProduct.getDescription()).isEqualTo("고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.");
		assertThat(updatedProduct.getPrice()).isEqualTo(4000000L);
		assertThat(updatedProduct.getCategory().getId()).isEqualTo(category.getId());
		assertThat(updatedProduct.getUpdatedAt()).isAfter(product.getUpdatedAt());
	}

	@Test
	@DisplayName("설명에 공백만 보내면 설명을 지운다.")
	void removeDescriptionWhenDescriptionIsBlank() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		Product product = productRepository.save(
			Product.create(category, "그랜드 피아노", "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.", 3500000L)
		);

		// when
		productService.updateProduct(product.getId(), new UpdateProductRequest(null, null, " ", null));

		// then
		Product updatedProduct = productRepository.findById(product.getId()).orElseThrow();
		assertThat(updatedProduct.getName()).isEqualTo("그랜드 피아노");
		assertThat(updatedProduct.getDescription()).isNull();
		assertThat(updatedProduct.getPrice()).isEqualTo(3500000L);
		assertThat(updatedProduct.getCategory().getId()).isEqualTo(category.getId());
		assertThat(updatedProduct.getUpdatedAt()).isAfter(product.getUpdatedAt());
	}
}
