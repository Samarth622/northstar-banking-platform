package com.northstar.bank.shared.error;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice 
public class ApiExceptionHandler {
    
    @ExceptionHandler(ResourceNotAvailableException.class)
    public ProblemDetail handleResourceNotAvailable(ResourceNotAvailableException exception,
                                                    HttpServletRequest request) {
        return ApiProblems.resourceNotAvailable(exception.getMessage(), request);
    }

}
