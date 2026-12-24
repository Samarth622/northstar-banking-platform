package com.northstar.bank.identity.api;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.northstar.bank.shared.error.ApiProblems;
import com.northstar.bank.shared.error.ProblemDetailResponseWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {
    
    private final ProblemDetailResponseWriter writer;
    
    public LoginFailureHandler(ProblemDetailResponseWriter writer) {
        this.writer = writer;
    }
    
    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse reponse,
            AuthenticationException exception) throws IOException {
        writer.write(reponse, ApiProblems.loginFailed(request));            
    }

}
