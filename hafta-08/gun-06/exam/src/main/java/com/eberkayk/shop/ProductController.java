package com.eberkayk.shop;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping("/products")
    List<Product> getProducts(@RequestParam(required = false) Integer minStock) {
        return service.findAll(minStock);
    }

    @GetMapping("/products/{id}")
    Product getProductWithId(@PathVariable int id) {
        return service.findById(id);
    }

    @PostMapping("/products")
    ResponseEntity<Product> createProduct(@Valid @RequestBody CreateProductRequest req) {
        Product product = service.create(req.name(), req.stock());
        return ResponseEntity.created(URI.create("/products/" + product.id())).body(product);
    }
}
