package com.northstar.bank.identity.application;

import java.util.List;

public record SessionSummary(String name, List<String> authorities) {
    
    public SessionSummary {
        authorities = List.copyOf(authorities);
    }

}
