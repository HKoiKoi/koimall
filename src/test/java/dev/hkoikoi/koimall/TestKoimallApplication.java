package dev.hkoikoi.koimall;

import org.springframework.boot.SpringApplication;

public class TestKoimallApplication {

	public static void main(String[] args) {
		SpringApplication.from(KoimallApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
