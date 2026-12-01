package com.rentaride;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
public class RentARideApplication {

	public static void main(String[] args) {
		// Same zone as rentaride.timezone, so LocalDateTime.now() in entities matches the business clock.
		String zone = System.getenv().getOrDefault("APP_TIMEZONE", "Asia/Kolkata");
		TimeZone.setDefault(TimeZone.getTimeZone(zone));
		SpringApplication.run(RentARideApplication.class, args);
	}
}
