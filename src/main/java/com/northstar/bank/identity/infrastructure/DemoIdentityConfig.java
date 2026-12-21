package com.northstar.bank.identity.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import com.northstar.bank.identity.api.Authorities;

@Configuration(proxyBeanMethods = false)
public class DemoIdentityConfig {
    
    static final String CUSTOMER_USERNAME = "asha.customer";
    static final String STAFF_USERNAME = "ravi.operations";
    
    @Bean
    PasswordEncoder passwordEncoder(){
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
    
    @Bean
    UserDetailsService userDetailsService(DemoUserProperties properties, PasswordEncoder passwordEncoder) {
        UserDetails customer = User.withUsername(CUSTOMER_USERNAME)
                .password(passwordEncoder.encode(properties.customerPassword()))
                .authorities(Authorities.ROLE_CUSTOMER, Authorities.CUSTOMER_PROFILE_READ_SELF)
                .build();
                
        UserDetails staff = User.withUsername(STAFF_USERNAME)
                .password(passwordEncoder.encode(properties.staffPassword()))
                .authorities(Authorities.ROLE_OPERATIONS_MAKER, Authorities.PRODUCT_CATALOGUE_READ_ALL)
                .build();
                
        return new InMemoryUserDetailsManager(customer, staff);
    }
    
}
