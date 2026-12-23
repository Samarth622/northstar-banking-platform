package com.northstar.bank.identity.infrastructure;

import java.util.HashSet;
import java.util.Set;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "identity_roles")
public class IdentityRoleEntity {

    @Id
    @Column(name = "code", nullable = false, length = 40)
    private String code;
    
    @Column(name = "description", nullable = false, length = 200)
    private String description;
    
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "identity_role_capabilities", joinColumns = @JoinColumn(name = "role_code"))
    @Column(name = "capability", nullable = false, length = 100)
    private Set<String> capabilities = new HashSet<>();
    
    protected IdentityRoleEntity() {}
    
    public String getCode(){
        return code;
    }
    
    public String grtDescription() {
        return description;
    }
    
    public Set<String> getCapabilities() {
        return capabilities;
    }
    
}
