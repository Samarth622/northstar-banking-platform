package com.northstar.bank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan 
public class NorthstarBankingPlatformApplication {

	public static void main(String[] args) {
		SpringApplication.run(NorthstarBankingPlatformApplication.class, args);
	}

}
