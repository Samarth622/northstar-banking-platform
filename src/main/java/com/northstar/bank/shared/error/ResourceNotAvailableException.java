package com.northstar.bank.shared.error;

public class ResourceNotAvailableException extends RuntimeException {
    
    public ResourceNotAvailableException(String safeDetails) {
        super(safeDetails);
    }

}
