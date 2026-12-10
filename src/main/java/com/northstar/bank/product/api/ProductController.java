package com.northstar.bank.product.api;

import com.northstar.bank.product.application.ProductCatalogService;
import com.northstar.bank.shared.error.ResourceNotAvailableException;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController 
@RequestMapping("/api/v1/products")
public class ProductController {
    
    private final ProductCatalogService catalogService;
    
    public ProductController(ProductCatalogService catalogService) {
        this.catalogService = catalogService;
    }
    
    @GetMapping 
    public ProductListResponse listProducts(){
        List<ProductResponse> items = catalogService.listActiveProducts()
            .stream()
            .map(ProductResponse::from)
            .toList();
            
        return new ProductListResponse(items);
    }
    
    @GetMapping("/{productCode}")
    public ProductResponse getProduct(@PathVariable  String productCode){
        return catalogService.findActiveProduct(productCode)
            .map(ProductResponse::from)
            .orElseThrow(() -> new ResourceNotAvailableException("The requested product is not available"));
    }

}
