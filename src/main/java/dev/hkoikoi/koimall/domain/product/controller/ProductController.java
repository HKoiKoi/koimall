package dev.hkoikoi.koimall.domain.product.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.hkoikoi.koimall.common.response.ApiResponse;
import dev.hkoikoi.koimall.common.response.PageResponse;
import dev.hkoikoi.koimall.domain.product.dto.CreateProductRequest;
import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.dto.ProductSort;
import dev.hkoikoi.koimall.domain.product.dto.ProductSummaryResponse;
import dev.hkoikoi.koimall.domain.product.dto.UpdateProductRequest;
import dev.hkoikoi.koimall.domain.product.service.ProductService;
import dev.hkoikoi.koimall.domain.stock.dto.AdjustStockRequest;
import dev.hkoikoi.koimall.domain.stock.dto.StockResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(value = "/api/v1/products", produces = {"application/json", "application/*+json"})
@RequiredArgsConstructor
public class ProductController {

	private final ProductService productService;

	@GetMapping("/{productId}")
	public ApiResponse<ProductResponse> getProduct(@PathVariable Long productId) {
		return ApiResponse.of(productService.getProduct(productId));
	}

	@GetMapping("/{productId}/stock")
	public ApiResponse<StockResponse> getProductStock(@PathVariable Long productId) {
		return ApiResponse.of(productService.getProductStock(productId));
	}

	@GetMapping
	public ApiResponse<PageResponse<ProductSummaryResponse>> searchProducts(
		@RequestParam(required = false) Long categoryId,
		@RequestParam(required = false) String keyword,
		@RequestParam(defaultValue = "latest") ProductSort sort,
		@RequestParam(defaultValue = "0")
		@Min(value = 0, message = "페이지 번호는 0 이상이어야 합니다.")
		int page,
		@RequestParam(defaultValue = "20")
		@Min(value = 1, message = "페이지 크기는 1 이상이어야 합니다.")
		@Max(value = 100, message = "페이지 크기는 100 이하이어야 합니다.")
		int size
	) {
		return ApiResponse.of(productService.searchProducts(categoryId, keyword, sort, page, size));
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
		return ApiResponse.of(productService.createProduct(request));
	}

	@PatchMapping("/{productId}")
	@PreAuthorize("hasRole('ADMIN')")
	public ApiResponse<ProductResponse> updateProduct(
		@PathVariable Long productId,
		@Valid @RequestBody UpdateProductRequest request
	) {
		return ApiResponse.of(productService.updateProduct(productId, request));
	}

	@PostMapping("/{productId}/stop")
	@PreAuthorize("hasRole('ADMIN')")
	public ApiResponse<ProductResponse> stopProduct(@PathVariable Long productId) {
		return ApiResponse.of(productService.stopProduct(productId));
	}

	@PreAuthorize("hasRole('ADMIN')")
	@PatchMapping("/{productId}/stock")
	public ApiResponse<StockResponse> adjustProductStock(
		@PathVariable Long productId,
		@Valid @RequestBody AdjustStockRequest request
	) {
		return ApiResponse.of(productService.adjustProductStock(productId, request));
	}
}
