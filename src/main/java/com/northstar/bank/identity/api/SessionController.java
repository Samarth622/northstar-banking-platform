package com.northstar.bank.identity.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.northstar.bank.identity.application.CurrentSessionService;

@RestController
@RequestMapping("/api/v1/auth")
public class SessionController {
    
    private final CurrentSessionService currentSessionService;
    
    public SessionController(CurrentSessionService currentSessionService) {
        this.currentSessionService = currentSessionService;
    }
    
    @GetMapping("/session")
    public SessionResponse currentSession() {
        return SessionResponse.from(currentSessionService.currentSession());
    }

}
