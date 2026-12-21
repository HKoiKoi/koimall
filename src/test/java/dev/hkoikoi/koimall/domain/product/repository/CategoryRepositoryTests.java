package dev.hkoikoi.koimall.domain.product.repository;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.domain.product.entity.Category;
import dev.hkoikoi.koimall.support.IntegrationTestSupport;
import jakarta.persistence.EntityManager;

@Transactional
class CategoryRepositoryTests extends IntegrationTestSupport {

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private static LocalDateTime toUtc(Instant instant) {
		return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
	}

	@Test
	@DisplayName("[ADR-0003] 생성 시각, 수정 시각은 다시 읽어도 같다.")
	void returnSameTimestampsWhenReloaded() {

		// given
		Category savedCategory = categoryRepository.saveAndFlush(Category.create("의류"));
		Instant createdAt = savedCategory.getCreatedAt();
		Instant updatedAt = savedCategory.getUpdatedAt();
		entityManager.clear();

		// when
		Category foundCategory = categoryRepository.findById(savedCategory.getId()).orElseThrow();

		// then
		assertThat(foundCategory.getCreatedAt()).isCloseTo(createdAt, within(1, ChronoUnit.MICROS));
		assertThat(foundCategory.getUpdatedAt()).isCloseTo(updatedAt, within(1, ChronoUnit.MICROS));
	}

	@Test
	@DisplayName("[ADR-0003] 생성 시각, 수정 시각은 UTC로 저장한다.")
	void createTimestampsInUtcWhenCategoryIsSaved() {

		// given
		Category savedCategory = categoryRepository.saveAndFlush(Category.create("의류"));

		// when
		LocalDateTime createdAt = readRawTimestamp("created_at", savedCategory.getId());
		LocalDateTime updatedAt = readRawTimestamp("updated_at", savedCategory.getId());

		// then
		assertThat(createdAt).isCloseTo(toUtc(savedCategory.getCreatedAt()), within(1, ChronoUnit.MICROS));
		assertThat(updatedAt).isCloseTo(toUtc(savedCategory.getUpdatedAt()), within(1, ChronoUnit.MICROS));
	}

	private LocalDateTime readRawTimestamp(String column, Long categoryId) {

		String value = jdbcTemplate.queryForObject("""
				SELECT CAST(%s AS CHAR)
				FROM categories
				WHERE category_id = ?
				""".formatted(column),
			String.class, categoryId
		);

		assertThat(value).isNotNull();

		return LocalDateTime.parse(value.replace(" ", "T"));
	}
}
