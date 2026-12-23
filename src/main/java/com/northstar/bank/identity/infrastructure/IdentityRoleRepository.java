package com.northstar.bank.identity.infrastructure;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface IdentityRoleRepository extends Repository<IdentityRoleEntity, String> {
    
    Optional<IdentityRoleEntity> findById(String code);

}
