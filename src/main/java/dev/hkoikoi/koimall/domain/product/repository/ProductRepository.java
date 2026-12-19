package dev.hkoikoi.koimall.domain.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import dev.hkoikoi.koimall.domain.product.entity.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
}
