package com.northstar.bank.config;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.northstar.bank.shared.error.ApiProblems;
import com.northstar.bank.shared.error.ProblemDetailResponseWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class ProblemDetailsAuthenticationEntryPoint implements AuthenticationEntryPoint {
    
    private final ProblemDetailResponseWriter writer;
    
    public ProblemDetailsAuthenticationEntryPoint(ProblemDetailResponseWriter writer){
        this.writer = writer;
    }
    
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
        AuthenticationException authException) throws IOException {
            writer.write(response, ApiProblems.authenticationRequired(request));
        }
    
}
