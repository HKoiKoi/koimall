package dev.hkoikoi.koimall;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.*;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static org.assertj.core.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import jakarta.persistence.Entity;

public class ArchitectureTests {

	private static final String ROOT = "dev.hkoikoi.koimall";
	private static final String DOMAIN = ROOT + ".domain.";
	private static final List<String> DOMAINS = List.of("member", "product", "stock", "order");

	private static final JavaClasses CLASSES = new ClassFileImporter()
		.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
		.importPackages(ROOT);

	private static ArchCondition<JavaField> notHaveOtherDomainEntity() {
		return new ArchCondition<>("다른 도메인의 Entity를 필드로 갖지 않는다") {
			@Override
			public void check(JavaField field, ConditionEvents events) {
				field.getType().getAllInvolvedRawTypes().stream()
					.filter(type -> type.isAnnotatedWith(Entity.class))
					.filter(type -> !domainOf(type).equals(domainOf(field.getOwner())))
					.forEach(type -> events.add(SimpleConditionEvent.violated(
						field,
						field.getFullName() + "이 " + type.getName() + "을 참조한다"
					)));
			}
		};
	}

	private static ArchCondition<JavaMethod> notExposeEntity() {
		return new ArchCondition<>("Entity를 인자나 반환값으로 쓰지 않는다") {
			@Override
			public void check(JavaMethod method, ConditionEvents events) {
				Stream.concat(method.getParameterTypes().stream(), Stream.of(method.getReturnType()))
					.flatMap(type -> type.getAllInvolvedRawTypes().stream())
					.filter(type -> type.isAnnotatedWith(Entity.class))
					.forEach(type -> events.add(SimpleConditionEvent.violated(
						method,
						method.getFullName() + "이 " + type.getName() + "을 노출한다"
					)));
			}
		};
	}

	private static String domainOf(JavaClass javaClass) {
		return javaClass.getPackageName().substring(DOMAIN.length()).split("\\.")[0];
	}

	@Test
	@DisplayName("[AR-01] common은 domain에 의존하지 않는다.")
	void rejectDependencyWhenCommonUsesDomain() {

		// given
		ArchRule rule = noClasses()
			.that()
			.resideInAPackage(ROOT + ".common..")
			.should()
			.dependOnClassesThat()
			.resideInAPackage(ROOT + ".domain..");

		// when
		Throwable thrown = catchThrowable(() -> rule.check(CLASSES));

		// then
		assertThat(thrown).isNull();
	}

	@ValueSource(strings = {"member", "product", "stock", "order"})
	@ParameterizedTest
	@DisplayName("[AR-02] 다른 도메인의 entity, repository를 쓰지 않는다.")
	void rejectAccessWhenOtherDomainUsesEntityOrRepository(String domain) {

		// given
		ArchRule rule = noClasses()
			.that().resideInAPackage(ROOT + ".domain..")
			.and().resideOutsideOfPackage(DOMAIN + domain + "..")
			.should().dependOnClassesThat().resideInAnyPackage(
				DOMAIN + domain + ".entity..",
				DOMAIN + domain + ".repository.."
			);

		// when
		Throwable thrown = catchThrowable(() -> rule.check(CLASSES));

		// then
		assertThat(thrown).isNull();
	}

	@ValueSource(strings = {"member", "product", "stock", "order"})
	@ParameterizedTest
	@DisplayName("[AR-03] 다른 도메인은 service와 dto에만 접근한다.")
	void rejectAccessWhenOtherDomainUsesNonPublicPackage(String domain) {

		// given
		ArchRule rule = noClasses()
			.that().resideInAPackage(ROOT + ".domain..")
			.and().resideOutsideOfPackage(DOMAIN + domain + "..")
			.should().dependOnClassesThat(
				resideInAPackage(DOMAIN + domain + "..")
					.and(resideOutsideOfPackages(
						DOMAIN + domain + ".service..",
						DOMAIN + domain + ".dto.."
					))
			);

		// when
		Throwable thrown = catchThrowable(() -> rule.check(CLASSES));

		// then
		assertThat(thrown).isNull();
	}

	@Test
	@DisplayName("[AR-04] Entity는 다른 도메인의 Entity를 필드로 갖지 않는다.")
	void rejectFieldWhenEntityHasOtherDomainEntity() {

		// given
		ArchRule rule = fields()
			.that().areDeclaredInClassesThat().areAnnotatedWith(Entity.class)
			.should(notHaveOtherDomainEntity());

		// when
		Throwable thrown = catchThrowable(() -> rule.check(CLASSES));

		// then
		assertThat(thrown).isNull();
	}

	@CsvSource({
		"member, ''",
		"stock, ''",
		"product, stock",
		"order, product stock"
	})
	@ParameterizedTest
	@DisplayName("[AR-05] 도메인 간 호출은 허용한 방향만 있다.")
	void rejectDependencyWhenCallDirectionIsNotAllowed(String from, String allowed) {

		// given
		List<String> allowedDomains = Arrays.asList(allowed.split(" "));
		String[] forbidden = DOMAINS.stream()
			.filter(domain -> !domain.equals(from) && !allowedDomains.contains(domain))
			.map(domain -> DOMAIN + domain + "..")
			.toArray(String[]::new);

		ArchRule rule = noClasses()
			.that().resideInAPackage(DOMAIN + from + "..")
			.should().dependOnClassesThat().resideInAnyPackage(forbidden)
			// member, order 도메인을 만들면 지운다.
			.allowEmptyShould(from.equals("member") || from.equals("order"));

		// when
		Throwable thrown = catchThrowable(() -> rule.check(CLASSES));

		// then
		assertThat(thrown).isNull();
	}

	@Test
	@DisplayName("[AR-06] controller는 repository에 직접 의존하지 않는다.")
	void rejectDependencyWhenControllerUsesRepository() {

		// given
		ArchRule rule = noClasses()
			.that().resideInAPackage("..controller..")
			.should().dependOnClassesThat().resideInAPackage("..repository..");

		// when
		Throwable thrown = catchThrowable(() -> rule.check(CLASSES));

		// then
		assertThat(thrown).isNull();
	}

	@Test
	@DisplayName("[AR-06] controller는 Entity를 인자나 반환값으로 쓰지 않는다.")
	void rejectSignatureWhenControllerExposesEntity() {

		// given
		ArchRule rule = methods()
			.that().areDeclaredInClassesThat().resideInAPackage("..controller..")
			.should(notExposeEntity());

		// when
		Throwable thrown = catchThrowable(() -> rule.check(CLASSES));

		// then
		assertThat(thrown).isNull();
	}
}
