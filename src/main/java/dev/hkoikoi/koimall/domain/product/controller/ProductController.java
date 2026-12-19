package dev.hkoikoi.koimall.domain.product.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.hkoikoi.koimall.common.response.ApiResponse;
import dev.hkoikoi.koimall.domain.product.dto.ProductCreateRequest;
import dev.hkoikoi.koimall.domain.product.dto.ProductResponse;
import dev.hkoikoi.koimall.domain.product.dto.ProductUpdateRequest;
import dev.hkoikoi.koimall.domain.product.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

	private final ProductService productService;

	@GetMapping("/{productId}")
	public ApiResponse<ProductResponse> getProduct(@PathVariable Long productId) {
		return ApiResponse.of(productService.getProduct(productId));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody ProductCreateRequest request) {
		return ApiResponse.of(productService.createProduct(request));
	}

	@PostMapping("/{productId}/stop")
	public ApiResponse<ProductResponse> stopProduct(@PathVariable Long productId) {
		return ApiResponse.of(productService.stopProduct(productId));
	}

	@PatchMapping("/{productId}")
	public ApiResponse<ProductResponse> updateProduct(
		@PathVariable Long productId,
		@Valid @RequestBody ProductUpdateRequest request
	) {
		return ApiResponse.of(productService.updateProduct(productId, request));
	}
}
