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
import dev.hkoikoi.koimall.domain.product.dto.UpdateProductRequest;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.entity.ProductStatus;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockResponse;
import dev.hkoikoi.koimall.domain.stock.entity.Stock;
import dev.hkoikoi.koimall.domain.stock.repository.StockRepository;
import dev.hkoikoi.koimall.domain.stock.service.StockService;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import dev.hkoikoi.koimall.support.fixture.CategoryFixture;
import dev.hkoikoi.koimall.support.fixture.ProductFixture;

// 롤백 여부, 지연 로딩, 커밋 결과를 확인하기 위해 @Transactional 붙이지 않음.
class ProductServiceIntegrationTests extends IntegrationTestSupport {

	@MockitoSpyBean
	private StockService stockService;

	@Autowired
	private ProductService productService;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	private static CreateProductRequest createRequest(Long categoryId) {
		return new CreateProductRequest(categoryId, ProductFixture.PIANO_NAME, ProductFixture.PIANO_DESCRIPTION,
			ProductFixture.PIANO_PRICE, 100);
	}

	@AfterEach
	void tearDown() {
		databaseCleaner.clean();
	}

	@Test
	@DisplayName("[ST-01] 상품을 등록하면 재고를 함께 만든다.")
	void createStockWhenProductIsRegistered() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		CreateProductRequest request = createRequest(category.getId());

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
		Category category = categoryRepository.save(CategoryFixture.furniture());
		CreateProductRequest request = createRequest(category.getId());
		willThrow(new IllegalStateException()).given(stockService).createStock(anyLong(), anyInt());

		// when
		Throwable thrown = catchThrowable(() -> productService.createProduct(request));

		// then
		assertThat(thrown).isInstanceOf(IllegalStateException.class);
		assertThat(productRepository.count()).isZero();
	}

	@Test
	@DisplayName("상품을 조회하면 카테고리 이름을 함께 반환한다.")
	void returnCategoryNameWhenProductExists() {

		// given
		Product product = saveProduct();

		// when
		ProductResponse response = productService.getProduct(product.getId());

		// then
		assertThat(response.categoryName()).isEqualTo("가구");
	}

	@Test
	@DisplayName("가격만 보내면 나머지 필드는 바꾸지 않는다.")
	void updateOnlyPriceWhenOtherFieldsAreAbsent() {

		// given
		Product product = saveProduct();

		// when
		productService.updateProduct(product.getId(), new UpdateProductRequest(null, null, null, 4000000L));

		// then
		Product updatedProduct = productRepository.findById(product.getId()).orElseThrow();
		assertThat(updatedProduct.getName()).isEqualTo(ProductFixture.PIANO_NAME);
		assertThat(updatedProduct.getDescription()).isEqualTo(ProductFixture.PIANO_DESCRIPTION);
		assertThat(updatedProduct.getPrice()).isEqualTo(4000000L);
		assertThat(updatedProduct.getCategory().getId()).isEqualTo(product.getCategory().getId());
		assertThat(updatedProduct.getUpdatedAt()).isAfter(product.getUpdatedAt());
	}

	@Test
	@DisplayName("설명에 공백만 보내면 설명을 지운다.")
	void removeDescriptionWhenDescriptionIsBlank() {

		// given
		Product product = saveProduct();

		// when
		productService.updateProduct(product.getId(), new UpdateProductRequest(null, null, " ", null));

		// then
		Product updatedProduct = productRepository.findById(product.getId()).orElseThrow();
		assertThat(updatedProduct.getName()).isEqualTo(ProductFixture.PIANO_NAME);
		assertThat(updatedProduct.getDescription()).isNull();
		assertThat(updatedProduct.getPrice()).isEqualTo(ProductFixture.PIANO_PRICE);
		assertThat(updatedProduct.getCategory().getId()).isEqualTo(product.getCategory().getId());
		assertThat(updatedProduct.getUpdatedAt()).isAfter(product.getUpdatedAt());
	}

	@Test
	@DisplayName("상품을 중지하면 상태가 STOPPED가 된다.")
	void updateStatusWhenProductIsStopped() {

		// given
		Product product = saveProduct();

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
		Product product = saveProduct();
		productService.stopProduct(product.getId());

		// when
		Throwable thrown = catchThrowable(() -> productService.stopProduct(product.getId()));

		// then
		assertThat(thrown).isNull();
		Product stoppedProduct = productRepository.findById(product.getId()).orElseThrow();
		assertThat(stoppedProduct.getStatus()).isEqualTo(ProductStatus.STOPPED);
	}

	@Test
	@DisplayName("[PD-05] 중지한 상품도 상세 조회가 된다.")
	void returnProductWhenProductIsStopped() {

		// given
		Product product = saveProduct();
		productService.stopProduct(product.getId());

		// when
		ProductResponse response = productService.getProduct(product.getId());

		// then
		assertThat(response.status()).isEqualTo(ProductStatus.STOPPED);
	}

	@Test
	@DisplayName("[ST-07] 중지한 상품도 재고를 조회한다.")
	void returnStockWhenProductIsStopped() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		ProductResponse product = productService.createProduct(createRequest(category.getId()));
		productService.stopProduct(product.productId());

		// when
		StockResponse response = productService.getProductStock(product.productId());

		// then
		assertThat(response.productId()).isEqualTo(product.productId());
		assertThat(response.quantity()).isEqualTo(100);
	}

	@Test
	@DisplayName("[ST-07] 중지한 상품도 재고를 조정한다.")
	void acceptAdjustmentWhenProductIsStopped() {

		// given
		Category category = categoryRepository.save(CategoryFixture.furniture());
		ProductResponse product = productService.createProduct(createRequest(category.getId()));
		productService.stopProduct(product.productId());

		// when
		StockResponse response = productService.adjustProductStock(product.productId(), new AdjustStockRequest(-50));

		// then
		assertThat(response.productId()).isEqualTo(product.productId());
		assertThat(response.quantity()).isEqualTo(50);
		assertThat(stockRepository.findByProductId(product.productId()).orElseThrow().getQuantity()).isEqualTo(50);
	}

	private Product saveProduct() {
		Category category = categoryRepository.save(CategoryFixture.furniture());
		return productRepository.save(ProductFixture.piano(category));
	}
}
