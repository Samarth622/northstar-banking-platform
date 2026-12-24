package com.northstar.bank.identity.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.northstar.bank.identity.application.CurrentSessionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {
    
    private final CurrentSessionService currentSessionService;
    private final JsonMapper jsonMapper;
    
    public LoginSuccessHandler(CurrentSessionService currentSessionService, JsonMapper jsonMapper){
        this.currentSessionService = currentSessionService;
        this.jsonMapper = jsonMapper;
    }
    
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                HttpServletResponse response, Authentication authentication) throws IOException {
        SessionResponse body = SessionResponse.from(currentSessionService.currentSession());
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        jsonMapper.writeValue(response.getOutputStream(), body);            
    }

}
