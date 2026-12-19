package dev.hkoikoi.koimall.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import dev.hkoikoi.koimall.domain.product.dto.CreateProductRequest;
import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.domain.stock.service.StockService;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

// 롤백 여부 확인을 위해 @Transactional 붙이지 않음.
class ProductRegistrationTests extends IntegrationTestSupport {

	@Autowired
	private ProductService productService;

	@MockitoSpyBean
	private StockService stockService;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@AfterEach
	void tearDown() {
		stockRepository.deleteAll();
		productRepository.deleteAll();
		categoryRepository.deleteAll();
	}

	@Test
	@DisplayName("[ST-01] 상품을 등록하면 재고를 함께 만든다.")
	void createStockWhenProductIsRegistered() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		CreateProductRequest request = new CreateProductRequest(
			category.getId(),
			"그랜드 피아노",
			"고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
			3500000L,
			100
		);

		// when
		ProductResponse response = productService.createProduct(request);

		// then
		Stock stock = stockRepository.findByProductId(response.productId()).orElseThrow();
		assertThat(stock.getQuantity()).isEqualTo(100);
	}

	@Test
	@DisplayName("[ST-01] 재고 생성이 실패하면 상품도 저장하지 않는다.")
	void rejectProductWhenStockCreationFails() {

		// given
		Category category = categoryRepository.save(Category.create("가구"));
		CreateProductRequest request = new CreateProductRequest(
			category.getId(),
			"그랜드 피아노",
			"고급스러움이 느껴지는 그랜드 피아노. 화려한 파티의 끝을 장식해 줄 아름다운 선율을 선사한다.",
			3500000L,
			100
		);
		willThrow(new IllegalStateException()).given(stockService).createStock(anyLong(), anyInt());

		// when
		Throwable throwable = catchThrowable(() -> productService.createProduct(request));

		// then
		assertThat(throwable).isInstanceOf(IllegalStateException.class);
		assertThat(productRepository.count()).isZero();
	}
}
