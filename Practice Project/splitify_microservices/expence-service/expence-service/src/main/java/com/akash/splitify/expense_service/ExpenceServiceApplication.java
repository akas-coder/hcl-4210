package com.akash.splitify.expense_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class ExpenceServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ExpenceServiceApplication.class, args);
		System.out.println("expence-service started");
	}

}
