package com.crystal_global.longevity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class LongevityApplication {

	public static void main(String[] args) {
		SpringApplication.run(LongevityApplication.class, args);
	}

}
