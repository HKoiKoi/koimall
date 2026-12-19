package dev.hkoikoi.koimall.support;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;

@TestComponent
public class DatabaseCleaner {

	// 외래 키 때문에 자식 테이블부터 비운다. 테이블을 추가하면 여기에도 추가한다.
	private static final List<String> TABLES = List.of(
		"order_items", "orders", "stocks", "products", "categories", "members"
	);

	@Autowired
	private JdbcTemplate jdbcTemplate;

	public void clean() {
		TABLES.forEach(table -> jdbcTemplate.update("DELETE FROM " + table));
	}
}
