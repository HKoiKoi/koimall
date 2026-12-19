package dev.hkoikoi.koimall.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.product.dto.CreateProductRequest;
import dev.hkoikoi.koimall.domain.product.dto.UpdateProductRequest;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.service.StockService;

@ExtendWith(MockitoExtension.class)
class ProductServiceTests {

	private static final Long PRODUCT_ID = 1L;
	private static final Long CATEGORY_ID = 1L;

	@Mock
	private StockService stockService;

	@InjectMocks
	private ProductService productService;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("[PD-01] 없는 카테고리로 등록하면 실패한다.")
	void rejectProductWhenCategoryDoesNotExist() {

		// given
		CreateProductRequest request = new CreateProductRequest(CATEGORY_ID, "상품명", "상품설명", 40000L, 100);
		given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.empty());

		// when
		Throwable throwable = catchThrowable(() -> productService.createProduct(request));

		// then
		assertThat(throwable)
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PRODUCT_002)
			);

		then(productRepository).should(never()).save(any());
		then(stockService).should(never()).createStock(any(), anyInt());
	}

	@Test
	@DisplayName("없는 상품을 조회하면 실패한다.")
	void rejectQueryWhenProductDoesNotExist() {

		// given
		given(productRepository.findWithCategoryById(PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable throwable = catchThrowable(() -> productService.getProduct(PRODUCT_ID));

		// then
		assertThat(throwable)
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PRODUCT_001)
			);
	}

	@Test
	@DisplayName("없는 상품을 수정하면 실패한다.")
	void rejectUpdateWhenProductDoesNotExist() {

		// given
		given(productRepository.findWithCategoryById(PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable throwable = catchThrowable(() -> productService.updateProduct(PRODUCT_ID,
			new UpdateProductRequest(CATEGORY_ID, "상품명", "상품설명", 40000L))
		);

		// then
		assertThat(throwable)
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PRODUCT_001)
			);
	}

	@Test
	@DisplayName("[PD-01] 없는 카테고리로 수정하면 실패한다.")
	void rejectUpdateWhenCategoryDoesNotExist() {

		// given
		given(productRepository.findWithCategoryById(PRODUCT_ID)).willReturn(
			Optional.of(Product.create(null, "상품명", "상품설명", 40000L))
		);
		given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.empty());

		// when
		Throwable throwable = catchThrowable(() -> productService.updateProduct(PRODUCT_ID,
			new UpdateProductRequest(CATEGORY_ID, "상품명", "상품설명", 40000L))
		);

		// then
		assertThat(throwable)
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PRODUCT_002)
			);
	}

	@Test
	@DisplayName("없는 상품을 중지하면 실패한다.")
	void rejectStopWhenProductDoesNotExist() {

		// given
		given(productRepository.findWithCategoryById(PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable throwable = catchThrowable(() -> productService.stopProduct(PRODUCT_ID));

		// then
		assertThat(throwable)
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PRODUCT_001)
			);
	}
}
