package com.northstar.bank.identity.api;

public final class Authorities {
    
    public static final String ROLE_CUSTOMER = "ROLE_CUSTOMER";
    public static final String ROLE_OPERATIONS_MAKER = "ROLE_OPERATIONS_MAKER";
    
    public static final String CUSTOMER_PROFILE_READ_SELF = "customer:profile:read:self";
    public static final String PRODUCT_CATALOGUE_READ_ALL = "product:catalogue:read:all";
    public static final String PLATFORM_HEALTH_READ_DETAILS = "platform:health:read:details";
    
    private Authorities(){
        
    }

}
