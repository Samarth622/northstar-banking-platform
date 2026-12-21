package com.northstar.bank.product.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.northstar.bank.product.application.ProductCatalogService;

@RestController
@RequestMapping("/api/v1/operations/products")
public class ProductOperationsController {

    private final ProductCatalogService productCatalogService;
    
    public ProductOperationsController(ProductCatalogService productCatalogService) {
        this.productCatalogService = productCatalogService;
    }
    
    @GetMapping
    public OperationsProductListResponse listAllProducts() {
        return new OperationsProductListResponse(productCatalogService.listAllProducts().stream()
                .map(OperationsProductResponse::from)
                .toList());
    }
    
}
