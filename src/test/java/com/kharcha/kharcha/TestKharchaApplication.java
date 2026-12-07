package com.kharcha.kharcha;

import org.springframework.boot.SpringApplication;

public class TestKharchaApplication {

	public static void main(String[] args) {
		SpringApplication.from(KharchaApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
