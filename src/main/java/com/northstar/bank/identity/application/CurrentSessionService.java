package com.northstar.bank.identity.application;

import java.util.List;
import java.util.Objects;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentSessionService {
    
    private final AuthenticationTrustResolver trustResolver = new AuthenticationTrustResolverImpl();
    
    @PreAuthorize("isAuthenticated()")
    public SessionSummary currentSession(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if(!trustResolver.isAuthenticated(authentication)){
            throw new AuthenticationCredentialsNotFoundException("No authenticated identity in the security context");
        }
        
        List<String> authorities = authentication.getAuthorities().stream()
                .filter(authority -> !(authority instanceof FactorGrantedAuthority))
                .map(GrantedAuthority::getAuthority)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
                
        return new SessionSummary(authentication.getName(), authorities);
    }

}
