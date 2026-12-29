package com.eberkayk.orderapi;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    private final ProductRepository repo;

    public ProductService(ProductRepository repo) {
        this.repo = repo;
    }

    public List<Product> findAll() {
        return repo.findAll();
    }

    public Product findById(int id) {
        Optional<Product> product = repo.findById(id);
        if (product.isEmpty()) {
            throw new ProductNotFoundException(id);
        }
        return product.get();
    }

    public Product create(String name, BigDecimal price, Integer stock) {
        return repo.save(new Product(name, price, stock));
    }

    public Product addStock(int productId, Integer amount) {
        Optional<Product> product = repo.findById(productId);
        if (product.isEmpty()) {
            throw new ProductNotFoundException(productId);
        }
        product.get().setStock(product.get().getStock() + amount);
        repo.save(product.get());
        return product.get();
    }

}
