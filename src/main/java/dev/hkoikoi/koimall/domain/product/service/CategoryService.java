package dev.hkoikoi.koimall.domain.product.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.response.PageResponse;
import dev.hkoikoi.koimall.domain.product.dto.CategoryCreateRequest;
import dev.hkoikoi.koimall.domain.product.dto.CategoryResponse;
import dev.hkoikoi.koimall.domain.product.dto.CategoryUpdateRequest;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CategoryService {

	private final CategoryRepository categoryRepository;

	public PageResponse<CategoryResponse> getCategories(int page, int size) {

		PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id"));

		Page<CategoryResponse> categories = categoryRepository.findAll(pageRequest)
			.map(CategoryResponse::from);

		return PageResponse.from(categories);
	}

	@Transactional
	public CategoryResponse createCategory(CategoryCreateRequest request) {

		String name = request.name().trim();

		if (categoryRepository.existsByName(name)) {
			throw new BusinessException(ErrorCode.PRODUCT_003);
		}

		Category category = Category.create(name);

		try {
			Category savedCategory = categoryRepository.saveAndFlush(category);

			return CategoryResponse.from(savedCategory);
		} catch (DataIntegrityViolationException e) {
			throw new BusinessException(ErrorCode.PRODUCT_003);
		}
	}

	@Transactional
	public CategoryResponse updateCategory(Long categoryId, CategoryUpdateRequest request) {

		Category category = categoryRepository.findById(categoryId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_002));

		String name = request.name().trim();

		if (categoryRepository.existsByNameAndIdNot(name, categoryId)) {
			throw new BusinessException(ErrorCode.PRODUCT_003);
		}

		category.changeName(name);

		try {
			categoryRepository.flush();
		} catch (DataIntegrityViolationException e) {
			throw new BusinessException(ErrorCode.PRODUCT_003);
		}

		return CategoryResponse.from(category);
	}
}
