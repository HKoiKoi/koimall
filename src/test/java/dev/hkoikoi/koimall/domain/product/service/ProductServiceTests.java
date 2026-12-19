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
import dev.hkoikoi.koimall.domain.product.dto.ProductCreateRequest;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.service.StockService;

@ExtendWith(MockitoExtension.class)
class ProductServiceTests {

	private static final Long CATEGORY_ID = 1L;

	@InjectMocks
	private ProductService productService;

	@Mock
	private StockService stockService;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("[PD-01] 없는 카테고리로 등록하면 실패한다.")
	void rejectProductWhenCategoryDoesNotExist() {

		// given
		ProductCreateRequest request = new ProductCreateRequest(CATEGORY_ID, "상품명", "상품설명", 40000L, 100);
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
}
