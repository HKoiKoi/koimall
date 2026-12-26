package dev.hkoikoi.koimall.domain.product.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.common.response.PageResponse;
import dev.hkoikoi.koimall.domain.product.dto.CategoryResponse;
import dev.hkoikoi.koimall.domain.product.dto.CreateCategoryRequest;
import dev.hkoikoi.koimall.domain.product.dto.UpdateCategoryRequest;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CategoryService {

	private final CategoryRepository categoryRepository;

	private static void writeWithUniqueName(Runnable write) {
		try {
			write.run();
		} catch (DataIntegrityViolationException e) {
			throw new BusinessException(ErrorCode.PRODUCT_003);
		}
	}

	private static void rejectDuplicateName(boolean duplicated) {
		if (duplicated) {
			throw new BusinessException(ErrorCode.PRODUCT_003);
		}
	}

	public PageResponse<CategoryResponse> getCategories(int page, int size) {

		PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id"));

		if (pageRequest.getOffset() > Integer.MAX_VALUE) {
			return PageResponse.from(new PageImpl<>(List.of(), pageRequest, categoryRepository.count()));
		}

		Page<CategoryResponse> categories = categoryRepository.findAll(pageRequest)
			.map(CategoryResponse::from);

		return PageResponse.from(categories);
	}

	@Transactional
	public CategoryResponse createCategory(CreateCategoryRequest request) {

		rejectDuplicateName(categoryRepository.existsByName(request.name()));

		Category category = Category.create(request.name());

		writeWithUniqueName(() -> categoryRepository.saveAndFlush(category));

		return CategoryResponse.from(category);
	}

	@Transactional
	public CategoryResponse updateCategory(Long categoryId, UpdateCategoryRequest request) {

		Category category = findCategory(categoryId);

		rejectDuplicateName(categoryRepository.existsByNameAndIdNot(request.name(), categoryId));

		category.changeName(request.name());

		writeWithUniqueName(categoryRepository::flush);

		return CategoryResponse.from(category);
	}

	private Category findCategory(Long categoryId) {
		return categoryRepository.findById(categoryId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_002));
	}
}
