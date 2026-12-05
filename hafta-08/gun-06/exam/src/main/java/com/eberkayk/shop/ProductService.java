package com.eberkayk.shop;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {
    private final ProductRepository repo;

    public ProductService(ProductRepository repo) {
        this.repo = repo;
    }

    public List<Product> findAll(Integer minStock) {
        if (minStock == null) {
            return repo.findAll();
        } else {
            return repo.findAll().stream().filter(n-> n.stock() >= minStock).toList();
        }
    }

    public Product findById(int id) {
        return repo.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    public Product create(String name, int stock) {
        if (repo.existByName(name)) {
            throw new DuplicateProductException(name);
        }
        return repo.create(name, stock);
    }
}
