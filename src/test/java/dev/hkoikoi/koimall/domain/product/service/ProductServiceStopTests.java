package dev.hkoikoi.koimall.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.entity.ProductStatus;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 커밋된 결과를 DB에서 다시 읽어 확인하기 위해 @Transactional 붙이지 않음.
class ProductServiceStopTests extends IntegrationTestSupport {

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
	@DisplayName("상품을 중지하면 상태가 STOPPED가 된다.")
	void updateStatusWhenProductIsStopped() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		Product product = productRepository.save(
			Product.create(category, "그랜드 피아노", "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.", 3500000L)
		);

		// when
		ProductResponse response = productService.stopProduct(product.getId());

		// then
		Product stoppedProduct = productRepository.findById(product.getId()).orElseThrow();
		assertThat(stoppedProduct.getStatus()).isEqualTo(ProductStatus.STOPPED);
		assertThat(response.updatedAt()).isAfter(product.getUpdatedAt());
	}

	@Test
	@DisplayName("이미 중지한 상품을 다시 중지해도 성공한다.")
	void acceptStopWhenProductIsAlreadyStopped() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		Product product = productRepository.save(
			Product.create(category, "그랜드 피아노", "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.", 3500000L)
		);
		productService.stopProduct(product.getId());

		// when
		Throwable throwable = catchThrowable(() -> productService.stopProduct(product.getId()));

		// then
		assertThat(throwable).isNull();
		Product stoppedProduct = productRepository.findById(product.getId()).orElseThrow();
		assertThat(stoppedProduct.getStatus()).isEqualTo(ProductStatus.STOPPED);
	}

	@Test
	@DisplayName("[PD-05] 중지한 상품도 상세 조회가 된다.")
	void returnProductWhenProductIsStopped() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		Product product = productRepository.save(
			Product.create(category, "그랜드 피아노", "고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.", 3500000L)
		);
		productService.stopProduct(product.getId());

		// when
		ProductResponse response = productService.getProduct(product.getId());

		// then
		assertThat(response.status()).isEqualTo(ProductStatus.STOPPED);
	}
}
