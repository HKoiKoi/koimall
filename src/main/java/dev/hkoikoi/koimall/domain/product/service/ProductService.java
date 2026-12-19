package dev.hkoikoi.koimall.domain.product.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.product.dto.ProductCreateRequest;
import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.dto.ProductUpdateRequest;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.domain.product.repository.ProductRepository;
import dev.hkoikoi.koimall.domain.stock.service.StockService;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProductService {

	private final StockService stockService;

	private final ProductRepository productRepository;
	private final CategoryRepository categoryRepository;

	public ProductResponse getProduct(Long productId) {

		Product product = productRepository.findWithCategoryById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_001));

		return ProductResponse.from(product);
	}

	@Transactional
	public ProductResponse createProduct(ProductCreateRequest request) {

		Category category = categoryRepository.findById(request.categoryId())
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_002));

		Product product = Product.create(category, request.name(), request.description(), request.price());

		Product savedProduct = productRepository.save(product);

		stockService.createStock(savedProduct.getId(), request.initialStock());

		return ProductResponse.from(savedProduct);
	}

	@Transactional
	public ProductResponse updateProduct(Long productId, ProductUpdateRequest request) {

		Product product = productRepository.findWithCategoryById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_001));

		Category category = null;

		if (request.categoryId() != null) {
			category = categoryRepository.findById(request.categoryId())
				.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_002));
		}

		product.update(category, request.name(), request.description(), request.price());

		productRepository.flush();

		return ProductResponse.from(product);
	}

	@Transactional
	public ProductResponse stopProduct(Long productId) {

		Product product = productRepository.findWithCategoryById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_001));
		
		product.stop();
		productRepository.flush();

		return ProductResponse.from(product);
	}
}
