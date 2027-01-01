package com.eberkayk.orderapi;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @PostMapping("/products")
    ResponseEntity<Product> postProduct(@Valid @RequestBody CreateProductRequest req) {
        Product product = service.create(req.name(), req.price(), req.stock());
        return ResponseEntity.created(URI.create("/products/" + product.getId())).body(product);
    }

    @GetMapping("/products/{id}")
    Product getProductWithId(@PathVariable int id) {
        return service.findById(id);
    }

    @GetMapping("/products")
    List<Product> getProducts() {
        return service.findAll();
    }

    @PutMapping("/products/{id}/stock")
    Product updateStock(@PathVariable int id, @Valid @RequestBody UpdateStockRequest req) {
        return service.addStock(id, req.amount());
    }

    @PutMapping("/products/{id}/price")
    Product changePrice(@PathVariable int id, @Valid @RequestBody ChangePriceRequest req) {
        return service.changePrice(id, req.price());
    }

    @PutMapping("/products/{id}/name")
    Product renameProduct(@PathVariable int id, @Valid @RequestBody RenameRequest req) {
        return service.rename(id, req.name());
    }

    @DeleteMapping("/products/{id}")
    ResponseEntity<Void> deleteProduct(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
