package com.northstar.bank.identity.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("northstar.identity.seed")
public record IdentitySeedProperties(boolean enabled, String customerPassword, String staffPassword) {

    @Override
    public String toString(){
        return "IdentitySeedProperties[enabled=" + enabled + ", customerPassword=<redacted>, staffPassword=<redacted>]";
    }
    
}
