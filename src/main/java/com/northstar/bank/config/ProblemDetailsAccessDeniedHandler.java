package com.northstar.bank.config;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.northstar.bank.shared.error.ApiProblems;
import com.northstar.bank.shared.error.ProblemDetailResponseWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class ProblemDetailsAccessDeniedHandler implements AccessDeniedHandler {

    private final ProblemDetailResponseWriter writer;
    
    public ProblemDetailsAccessDeniedHandler(ProblemDetailResponseWriter writer) {
        this.writer = writer;
    }
    
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                AccessDeniedException accessDeniedException) throws IOException {
        writer.write(response, ApiProblems.accessDenied(request));
    }
}
