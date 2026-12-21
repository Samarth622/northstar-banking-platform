package com.northstar.bank.product.infrastructure;

import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

public interface AccountProductRepository extends Repository<AccountProductEntity, Long> {
    
    List<AccountProductEntity> findByActiveTrueOrderByProductCodeAsc();
    
    Optional<AccountProductEntity> findByProductCodeAndActiveTrue(String productCode);
    
    List<AccountProductEntity> findAllByOrderByProductCodeAsc();

}
