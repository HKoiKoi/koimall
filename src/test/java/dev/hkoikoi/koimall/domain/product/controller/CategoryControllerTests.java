package dev.hkoikoi.koimall.domain.product.controller;

import static dev.hkoikoi.koimall.support.ProblemDetailAssertions.*;
import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.common.exception.ErrorCode;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.domain.product.repository.CategoryRepository;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;

@Transactional
class CategoryControllerTests extends IntegrationTestSupport {

	private static final String URL = "/api/v1/categories";

	@Autowired
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("카테고리를 등록하면 201로 응답한다.")
	void createCategoryWhenRequestIsValid() {

		// given
		String request = """
			{"name": "의류"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.hasPath("$.data.categoryId")
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("의류")
			);
	}

	@Test
	@DisplayName("이름이 공백뿐이면 등록할 수 없다.")
	void rejectCreationWhenNameIsBlank() {

		// given
		String request = """
			{"name": "   "}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("name")
			);
	}

	@Test
	@DisplayName("[CT-01] 대소문자만 다른 이름은 등록할 수 없다.")
	void rejectCreationWhenNameDiffersOnlyInCase() {

		// given
		categoryRepository.save(Category.create("Shoes"));
		String request = """
			{"name": "shoes"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.PRODUCT_003);
	}

	@Test
	@DisplayName("이름이 50자를 넘으면 등록할 수 없다.")
	void rejectCreationWhenNameIsTooLong() {

		// given
		String request = """
			{"name": "%s"}
			""".formatted("a".repeat(51));

		// when
		MvcTestResult result = mockMvcTester
			.post().uri(URL)
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("name")
			);
	}

	@Test
	@DisplayName("카테고리 이름을 수정하면 바뀐 이름을 반환한다.")
	void returnChangedNameWhenCategoryIsUpdated() {

		// given
		Category savedCategory = categoryRepository.save(Category.create("의류"));
		String request = """
			{"name": "잡화"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL + "/" + savedCategory.getId())
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
			.bodyJson()
			.hasPath("$.data.categoryId")
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("잡화")
			);
	}

	@Test
	@DisplayName("지금 이름 그대로 수정하면 성공한다.")
	void acceptUpdateWhenNameIsUnchanged() {

		// given
		Category savedCategory = categoryRepository.save(Category.create("의류"));
		String request = """
			{"name": "의류"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL + "/" + savedCategory.getId())
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
			.bodyJson()
			.hasPath("$.data.categoryId")
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("의류")
			);
	}

	@Test
	@DisplayName("[CT-01] 자기 이름의 대소문자만 바꾸면 성공한다.")
	void acceptUpdateWhenOnlyCaseOfOwnNameChanges() {

		// given
		Category savedCategory = categoryRepository.save(Category.create("shoes"));
		String request = """
			{"name": "Shoes"}
			""";

		// when
		MvcTestResult result = mockMvcTester
			.patch().uri(URL + "/" + savedCategory.getId())
			.contentType(MediaType.APPLICATION_JSON)
			.content(request)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
			.bodyJson()
			.hasPath("$.data.categoryId")
			.hasPathSatisfying("$.data.name",
				name -> assertThat(name).isEqualTo("Shoes")
			);
	}

	@Test
	@DisplayName("카테고리 목록은 ID 오름차순으로 반환한다.")
	void returnCategoriesInIdOrderWhenListIsRequested() {

		// given
		categoryRepository.save(Category.create("의류"));
		categoryRepository.save(Category.create("잡화"));
		categoryRepository.save(Category.create("식품"));

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL)
			.exchange();

		// then
		assertThat(result)
			.hasStatus(HttpStatus.OK)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
			.bodyJson()
			.hasPathSatisfying("$.data.content[0].name",
				name -> assertThat(name).isEqualTo("의류")
			)
			.hasPathSatisfying("$.data.content[1].name",
				name -> assertThat(name).isEqualTo("잡화")
			)
			.hasPathSatisfying("$.data.content[2].name",
				name -> assertThat(name).isEqualTo("식품")
			)
			.hasPathSatisfying("$.data.page",
				page -> assertThat(page).isEqualTo(0)
			)
			.hasPathSatisfying("$.data.size",
				size -> assertThat(size).isEqualTo(20)
			)
			.hasPathSatisfying("$.data.totalElements",
				totalElements -> assertThat(totalElements).isEqualTo(3)
			);
	}

	@Test
	@DisplayName("size가 100을 넘으면 COMMON-001로 응답한다.")
	void rejectListWhenSizeExceedsLimit() {

		// when
		MvcTestResult result = mockMvcTester
			.get().uri(URL + "?size=101")
			.exchange();

		// then
		assertProblemDetail(result, ErrorCode.COMMON_001);

		assertThat(result)
			.bodyJson()
			.hasPathSatisfying("$.errors[0].field",
				field -> assertThat(field).isEqualTo("size")
			);
	}
}
