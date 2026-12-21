package com.northstar.bank.shared.error;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import jakarta.servlet.http.HttpServletRequest;

public final class ApiProblems {
    
    public static final String RESOURCE_NOT_AVAILABLE = "RESOURCE_NOT_AVAILABLE";
    public static final String AUTHENTICATION_REQUIRED = "AUTHENTICATION_REQUIRED";
    public static final String ACCESS_DENIED = "ACCESS_DENIED";
    
    private static final String AUTHENTICATION_REQUIRED_DETAIL = "Authentication is required to access this resource.";
    private static final String ACCESS_DENIED_DETAIL = "You do not have permission to perform this action.";
    
    private ApiProblems() {
    } 
    
    public static ProblemDetail resourceNotAvailable(String safeDetail, HttpServletRequest request){
        return create(HttpStatus.NOT_FOUND, safeDetail, RESOURCE_NOT_AVAILABLE, request);
    } 
    
    public static ProblemDetail authenticationRequired(HttpServletRequest request){
        return create(HttpStatus.UNAUTHORIZED, AUTHENTICATION_REQUIRED_DETAIL, AUTHENTICATION_REQUIRED, request);
    }
    
    public static ProblemDetail accessDenied(HttpServletRequest request){
        return create(HttpStatus.FORBIDDEN, ACCESS_DENIED_DETAIL, ACCESS_DENIED, request);
    }
    
    private static ProblemDetail create(HttpStatus status, String detail, String code, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", code);
        return problem;
    }

}
