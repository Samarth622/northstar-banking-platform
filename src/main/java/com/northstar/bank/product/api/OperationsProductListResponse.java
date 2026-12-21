package com.northstar.bank.product.api;

import java.util.List;

public record OperationsProductListResponse(
    List<OperationsProductResponse> items
) {
    
    public OperationsProductListResponse {
        items = List.copyOf(items);
    }

}
