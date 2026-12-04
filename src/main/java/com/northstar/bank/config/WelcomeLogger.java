package com.northstar.bank.config;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component 
public class WelcomeLogger implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(WelcomeLogger.class);
    
    private final NorthstarProperties properties;
    private final Clock clock;
    
    public WelcomeLogger(NorthstarProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }
    
    @Override 
    public void run(String... args) {
        log.info("Welcome to {} | currency={} | maxPerTransaction={} | startedAt={}",
            properties.bank().displayName(),
            properties.money().currency(),
            properties.transfer().maxPerTransaction(),
            Instant.now(clock));
    }
}
