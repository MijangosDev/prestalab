package com.prestalab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PrestalabApplication {

	public static void main(String[] args) {
		SpringApplication.run(PrestalabApplication.class, args);
	}

}
