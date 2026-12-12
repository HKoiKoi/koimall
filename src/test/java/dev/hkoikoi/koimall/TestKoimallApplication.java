package dev.hkoikoi.koimall;

import org.springframework.boot.SpringApplication;

public class TestKoimallApplication {

	static void main(String[] args) {
		SpringApplication.from(KoimallApplication::main).with(TestcontainersConfiguration.class).run(args);
	}
}
