package dev.hkoikoi.koimall.domain.product.dto;

import dev.hkoikoi.koimall.domain.product.entity.Product;
import dev.hkoikoi.koimall.domain.product.entity.ProductStatus;

public record ProductSnapshotResponse(

	Long productId,
	String name,
	Long price,
	boolean onSale
) {

	public static ProductSnapshotResponse from(Product product) {
		return new ProductSnapshotResponse(
			product.getId(),
			product.getName(),
			product.getPrice(),
			product.getStatus() == ProductStatus.ON_SALE
		);
	}
}
