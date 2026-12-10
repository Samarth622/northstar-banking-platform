package com.northstar.bank.shared.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

import java.net.URI;

@RestControllerAdvice 
public class ApiExceptionHandler {
    
    @ExceptionHandler(ResourceNotAvailableException.class)
    public ProblemDetail handleResourceNotAvailable(ResourceNotAvailableException exception,
                                                    HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", "RESOURCE_NOT_AVAILABLE");
        return problem;
    }

}
