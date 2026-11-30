package com.northstar.bank.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component 
public class WelcomeLogger implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(WelcomeLogger.class);
    
    private final String bankName;
    
    public WelcomeLogger(@Value("${northstar.bank.display-name}") String bankName) {
        this.bankName = bankName;
    }
    
    @Override 
    public void run(String... args) {
        log.info("Welcome to {}!", bankName);
    }
}
