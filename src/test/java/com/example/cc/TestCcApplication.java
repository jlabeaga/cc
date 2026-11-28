package com.example.cc;

import org.springframework.boot.SpringApplication;

public class TestCcApplication {

	public static void main(String[] args) {
		SpringApplication.from(CcApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
