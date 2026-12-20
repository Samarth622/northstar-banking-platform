package com.northstar.bank.identity.api;

import java.util.List;

import com.northstar.bank.identity.application.SessionSummary;

public record SessionResponse(String username, List<String> authorities) {
    
    public SessionResponse {
        authorities = List.copyOf(authorities);
    }
    
    public static SessionResponse from(SessionSummary summary) {
        return new SessionResponse(summary.name(), summary.authorities());
    }

}
