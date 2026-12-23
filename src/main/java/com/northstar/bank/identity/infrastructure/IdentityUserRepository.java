package com.northstar.bank.identity.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

public interface IdentityUserRepository extends Repository<IdentityUserEntity, Long> {
    
    @EntityGraph(attributePaths = {"roles", "roles.capabilities"})
    Optional<IdentityUserEntity> findByUsername(String username);
    
    IdentityUserEntity save(IdentityUserEntity identity);

}
