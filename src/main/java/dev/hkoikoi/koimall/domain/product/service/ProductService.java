package dev.hkoikoi.koimall.domain.product.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.response.PageResponse;
import dev.hkoikoi.koimall.common.util.TextUtils;
import dev.hkoikoi.koimall.domain.product.dto.CreateProductRequest;
import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.dto.ProductSnapshotResponse;
import dev.hkoikoi.koimall.domain.product.dto.ProductSort;
import dev.hkoikoi.koimall.domain.product.dto.ProductSummaryResponse;
import dev.hkoikoi.koimall.domain.product.dto.UpdateProductRequest;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductQueryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockResponse;
import dev.hkoikoi.koimall.domain.stock.service.StockService;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProductService {

	private final StockService stockService;

	private final ProductRepository productRepository;
	private final CategoryRepository categoryRepository;
	private final ProductQueryRepository productQueryRepository;

	public ProductResponse getProduct(Long productId) {

		Product product = findProduct(productId);

		return ProductResponse.from(product);
	}

	public List<ProductSnapshotResponse> getProductSnapshots(List<Long> productIds) {
		return productRepository.findAllById(productIds).stream()
			.map(ProductSnapshotResponse::from)
			.toList();
	}

	public StockResponse getProductStock(Long productId) {

		validateProductExists(productId);

		return stockService.getStock(productId);
	}

	public PageResponse<ProductSummaryResponse> searchProducts(
		Long categoryId,
		String keyword,
		ProductSort sort,
		int page,
		int size
	) {

		PageRequest pageRequest = PageRequest.of(page, size);

		return PageResponse.from(
			productQueryRepository.search(categoryId, TextUtils.trimToNull(keyword), sort, pageRequest)
		);
	}

	@Transactional
	public ProductResponse createProduct(CreateProductRequest request) {

		Category category = findCategory(request.categoryId());

		Product product = Product.create(category, request.name(), request.description(), request.price());

		Product savedProduct = productRepository.save(product);

		stockService.createStock(savedProduct.getId(), request.initialStock());

		return ProductResponse.from(savedProduct);
	}

	@Transactional
	public ProductResponse updateProduct(Long productId, UpdateProductRequest request) {

		Product product = findProduct(productId);

		Category category = null;

		if (request.categoryId() != null) {
			category = findCategory(request.categoryId());
		}

		product.update(category, request.name(), request.description(), request.price());

		productRepository.flush();

		return ProductResponse.from(product);
	}

	@Transactional
	public ProductResponse stopProduct(Long productId) {

		Product product = findProduct(productId);

		product.stop();
		productRepository.flush();

		return ProductResponse.from(product);
	}

	@Transactional
	public StockResponse adjustProductStock(Long productId, AdjustStockRequest request) {

		validateProductExists(productId);

		return stockService.adjustStock(productId, request);
	}

	private Product findProduct(Long productId) {
		return productRepository.findWithCategoryById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_001));
	}

	private Category findCategory(Long categoryId) {
		return categoryRepository.findById(categoryId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_002));
	}

	private void validateProductExists(Long productId) {
		if (!productRepository.existsById(productId)) {
			throw new BusinessException(ErrorCode.PRODUCT_001);
		}
	}
}
