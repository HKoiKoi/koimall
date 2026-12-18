package dev.hkoikoi.koimall.domain.product.repository;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import dev.hkoikoi.koimall.TestcontainersConfiguration;
import dev.hkoikoi.koimall.domain.product.entity.Category;
import jakarta.persistence.EntityManager;

@Import(TestcontainersConfiguration.class)
@Transactional
@SpringBootTest
class CategoryRepositoryTests {

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private EntityManager entityManager;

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
}
