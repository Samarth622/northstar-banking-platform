package com.northstar.bank.shared.error;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice 
public class ApiExceptionHandler {
    
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    
    @ExceptionHandler(ResourceNotAvailableException.class)
    public ProblemDetail handleResourceNotAvailable(ResourceNotAvailableException exception,
                                                    HttpServletRequest request) {
        return ApiProblems.resourceNotAvailable(exception.getMessage(), request);
    }
    
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) throws Exception {
        if(ex instanceof AuthenticationException || ex instanceof AccessDeniedException) {
            throw ex;
        }
        String errorId = UUID.randomUUID().toString();
        log.error("Unexpected error {} on {} {}", errorId, request.getMethod(), request.getRequestURI(), ex);
        return ApiProblems.internalError(errorId, request);
    }

}
