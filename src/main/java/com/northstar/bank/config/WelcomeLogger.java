package com.northstar.bank.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component 
public class WelcomeLogger implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(WelcomeLogger.class);
    
    private final NorthstarProperties properties;
    
    public WelcomeLogger(NorthstarProperties properties) {
        this.properties = properties;
    }
    
    @Override 
    public void run(String... args) {
        log.info("Welcome to {} | currency={} | maxPerTransaction={}",
            properties.bank().displayName(),
            properties.money().currency(),
            properties.transfer().maxPerTransaction());
    }
}
