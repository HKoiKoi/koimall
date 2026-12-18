package dev.hkoikoi.koimall.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.AdditionalAnswers.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import dev.hkoikoi.koimall.common.exception.BusinessException;
import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.product.dto.CategoryCreateRequest;
import dev.hkoikoi.koimall.domain.product.dto.CategoryResponse;
import dev.hkoikoi.koimall.domain.product.dto.CategoryUpdateRequest;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTests {

	@InjectMocks
	private CategoryService categoryService;

	@Mock
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("이름의 앞뒤 공백은 제거하고 저장한다.")
	void createTrimmedCategoryWhenNameHasSurroundingSpaces() {

		// given
		given(categoryRepository.saveAndFlush(any(Category.class))).willAnswer(returnsFirstArg());

		// when
		CategoryResponse category = categoryService.createCategory(new CategoryCreateRequest("  카테고리  "));

		// then
		assertThat(category.name()).isEqualTo("카테고리");
	}

	@Test
	@DisplayName("[CT-01] 이미 있는 이름으로 등록하면 실패한다.")
	void rejectCreationWhenNameExists() {

		// given
		given(categoryRepository.existsByName("카테고리")).willReturn(true);

		// when
		Throwable throwable = catchThrowable(() -> categoryService.createCategory(new CategoryCreateRequest("카테고리")));

		// then
		assertThat(throwable)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_003);
	}

	@Test
	@DisplayName("[CT-01] 저장 중 이름이 겹치면 실패한다.")
	void rejectCreationWhenUniqueConstraintIsViolated() {

		// given
		given(categoryRepository.saveAndFlush(any(Category.class))).willThrow(
			new DataIntegrityViolationException("duplicate")
		);

		// when
		Throwable throwable = catchThrowable(() -> categoryService.createCategory(new CategoryCreateRequest("카테고리")));

		// then
		assertThat(throwable)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_003);
	}

	@Test
	@DisplayName("없는 카테고리를 수정하면 실패한다.")
	void rejectUpdateWhenCategoryDoesNotExist() {

		// given
		given(categoryRepository.findById(1L)).willReturn(Optional.empty());

		// when
		Throwable throwable = catchThrowable(
			() -> categoryService.updateCategory(1L, new CategoryUpdateRequest("카테고리"))
		);

		// then
		assertThat(throwable)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_002);
	}

	@Test
	@DisplayName("[CT-01] 다른 카테고리가 쓰는 이름으로 수정하면 실패한다.")
	void rejectUpdateWhenNameExists() {

		// given
		given(categoryRepository.findById(1L)).willReturn(Optional.of(Category.create("의류")));
		given(categoryRepository.existsByNameAndIdNot("잡화", 1L)).willReturn(true);

		// when
		Throwable throwable = catchThrowable(
			() -> categoryService.updateCategory(1L, new CategoryUpdateRequest("잡화"))
		);

		// then
		assertThat(throwable)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_003);
	}

	@Test
	@DisplayName("[CT-01] 수정 중 이름이 겹치면 실패한다.")
	void rejectUpdateWhenUniqueConstraintIsViolated() {

		// given
		given(categoryRepository.findById(1L)).willReturn(Optional.of(Category.create("의류")));
		willThrow(new DataIntegrityViolationException("duplicate"))
			.given(categoryRepository).flush();

		// when
		Throwable throwable = catchThrowable(
			() -> categoryService.updateCategory(1L, new CategoryUpdateRequest("잡화"))
		);

		// then
		assertThat(throwable)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PRODUCT_003);
	}
}
