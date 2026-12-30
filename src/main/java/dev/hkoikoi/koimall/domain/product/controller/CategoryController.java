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
import dev.hkoikoi.koimall.domain.product.dto.CategoryResponse;
import dev.hkoikoi.koimall.domain.product.dto.CreateCategoryRequest;
import dev.hkoikoi.koimall.domain.product.dto.UpdateCategoryRequest;
import dev.hkoikoi.koimall.domain.product.service.CategoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(value = "/api/v1/categories", produces = {"application/json", "application/*+json"})
@RequiredArgsConstructor
public class CategoryController {

	private final CategoryService categoryService;

	@GetMapping
	public ApiResponse<PageResponse<CategoryResponse>> getCategories(

		@RequestParam(defaultValue = "0")
		@Min(value = 0, message = "페이지 번호는 0 이상이어야 합니다.")
		int page,

		@RequestParam(defaultValue = "20")
		@Min(value = 1, message = "페이지 크기는 1 이상이어야 합니다.")
		@Max(value = 100, message = "페이지 크기는 100 이하이어야 합니다.")
		int size
	) {
		return ApiResponse.of(categoryService.getCategories(page, size));
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<CategoryResponse> createCategory(
		@Valid @RequestBody CreateCategoryRequest request
	) {
		return ApiResponse.of(categoryService.createCategory(request));
	}

	@PatchMapping("/{categoryId}")
	@PreAuthorize("hasRole('ADMIN')")
	public ApiResponse<CategoryResponse> updateCategory(
		@PathVariable Long categoryId,
		@Valid @RequestBody UpdateCategoryRequest request
	) {
		return ApiResponse.of(categoryService.updateCategory(categoryId, request));
	}
}
