package com.northstar.bank.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component 
public class DatabaseConnectionCheck implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnectionCheck.class);
    
    private final JdbcClient jdbcClient;
    
    public DatabaseConnectionCheck(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }
    
    @Override 
    public void run(String... args) {
        String version = jdbcClient.sql("SELECT version()")
            .query(String.class)
            .single();
            
        String timezone = jdbcClient.sql("SHOW timezone")
            .query(String.class)
            .single();
        log.info("Database connected | {} | timezone: {}", version, timezone);
    }
}
