package com.muller.uber_like_gps_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class UberGpsSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(UberGpsSystemApplication.class, args);
	}

}
