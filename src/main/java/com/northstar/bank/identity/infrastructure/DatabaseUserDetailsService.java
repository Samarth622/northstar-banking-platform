package com.northstar.bank.identity.infrastructure;

import java.util.Set;
import java.util.TreeSet;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    
    private static final String ROLE_PREFIX = "ROLE_";
    
    private final IdentityUserRepository identityUserRepository;
    
    public DatabaseUserDetailsService(IdentityUserRepository identityUserRepository){
        this.identityUserRepository = identityUserRepository;
    }
    
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username){
        IdentityUserEntity identity = identityUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown username"));
                
        return User.withUsername(identity.getUsername())
                    .password(identity.getPasswordHash())
                    .disabled(!identity.isEnabled())
                    .accountLocked(identity.isLocked())
                    .authorities(authoritiesOf(identity).toArray(String[]::new))
                    .build();
    }
    
    private static Set<String> authoritiesOf(IdentityUserEntity identity){
        Set<String> authorities = new TreeSet<>();
        for(IdentityRoleEntity role : identity.getRoles()){
            authorities.add(ROLE_PREFIX + role.getCode());
            authorities.addAll(role.getCapabilities());
        }
        return authorities;
    }

}
