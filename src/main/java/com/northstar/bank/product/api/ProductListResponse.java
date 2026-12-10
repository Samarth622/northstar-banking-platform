package com.northstar.bank.product.api;

import java.util.List;

public record ProductListResponse(List<ProductResponse> items) {
    
    public ProductListResponse {
        items = List.copyOf(items); 
    }

}
