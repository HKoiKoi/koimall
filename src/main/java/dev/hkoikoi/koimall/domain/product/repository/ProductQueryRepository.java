package dev.hkoikoi.koimall.domain.product.repository;

import static dev.hkoikoi.koimall.domain.product.entity.QCategory.*;
import static dev.hkoikoi.koimall.domain.product.entity.QProduct.*;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;

import dev.hkoikoi.koimall.domain.product.dto.ProductSort;
import dev.hkoikoi.koimall.domain.product.dto.ProductSummaryResponse;
import dev.hkoikoi.koimall.domain.product.entity.ProductStatus;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ProductQueryRepository {

	private final JPAQueryFactory queryFactory;

	public Page<ProductSummaryResponse> search(Long categoryId, String keyword, ProductSort sort, Pageable pageable) {

		List<ProductSummaryResponse> content = queryFactory
			.select(
				Projections.constructor(ProductSummaryResponse.class,
					product.id,
					category.id,
					category.name,
					product.name,
					product.price
				)
			)
			.from(product)
			.join(product.category, category)
			.where(
				product.status.eq(ProductStatus.ON_SALE),
				categoryIdEq(categoryId),
				productNameContains(keyword)
			)
			.orderBy(orderBy(sort))
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();

		JPAQuery<Long> countQuery = queryFactory
			.select(product.count())
			.from(product)
			.where(
				product.status.eq(ProductStatus.ON_SALE),
				categoryIdEq(categoryId),
				productNameContains(keyword)
			);

		return PageableExecutionUtils.getPage(content, pageable, countQuery::fetchOne);
	}

	private OrderSpecifier<?>[] orderBy(ProductSort sort) {
		return switch (sort) {
			case latest -> new OrderSpecifier<?>[] {product.id.desc()};
			case priceAsc -> new OrderSpecifier<?>[] {product.price.asc(), product.id.desc()};
			case priceDesc -> new OrderSpecifier<?>[] {product.price.desc(), product.id.desc()};
		};
	}

	private BooleanExpression categoryIdEq(Long categoryId) {
		return categoryId != null ? product.category.id.eq(categoryId) : null;
	}

	private BooleanExpression productNameContains(String keyword) {
		return keyword != null ? product.name.contains(keyword) : null;
	}
}
