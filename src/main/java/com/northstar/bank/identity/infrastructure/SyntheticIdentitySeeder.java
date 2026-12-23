package com.northstar.bank.identity.infrastructure;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "northstar.identity.seed.enabled", havingValue = "true")
public class SyntheticIdentitySeeder implements ApplicationRunner {
    
    private static final Logger log = LoggerFactory.getLogger(SyntheticIdentitySeeder.class);
    private static final int MIN_PASSWORD_LENGTH = 12;
    
    private final IdentityUserRepository identityUserRepository;
    private final IdentityRoleRepository identityRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String customerPassword;
    private final String staffPassword;
    
    public SyntheticIdentitySeeder(IdentityUserRepository identityUserRepository,
        IdentityRoleRepository identityRoleRepository, PasswordEncoder passwordEncoder,
        IdentitySeedProperties properties) {
            this.identityUserRepository = identityUserRepository;
            this.identityRoleRepository = identityRoleRepository;
            this.passwordEncoder = passwordEncoder;
            this.customerPassword = requirePassword(properties.customerPassword(), "northstar.identity.seed.customer-password");
            this.staffPassword = requirePassword(properties.staffPassword(), "northstar.identity.seed.staff-password");
        }
        
    @Override
    @Transactional
    public void run(ApplicationArguments args){
        ensureIdentity("asha.customer", customerPassword, "CUSTOMER");
        ensureIdentity("ravi.operations", staffPassword, "OPERATIONS_MAKER");
    }
    
    private void ensureIdentity(String username, String rawPassword, String roleCode) {
        identityUserRepository.findByUsername(username).ifPresentOrElse(
            identity -> {
                if(!passwordEncoder.matches(rawPassword, identity.getPasswordHash())) {
                    identity.changePasswordHash(passwordEncoder.encode(rawPassword));
                    log.info("Updated the password hash of synthetic identity {}", username);
                }
            },
            () -> {
                IdentityRoleEntity role = identityRoleRepository.findById(roleCode)
                    .orElseThrow(() -> new IllegalStateException(
                        "Role " + roleCode + " does not exist: has Flyway V5 been applied?"
                    ));
                identityUserRepository.save(IdentityUserEntity.create(username, passwordEncoder.encode(rawPassword), Set.of(role)));
                log.info("Seeded synthetic identity {}", username);
            }
        );
    }
    
    private static String requirePassword(String value, String property){
        if(value == null || value.isBlank() || value.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(property + " must be set to at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        return value;
    }

}
