package com.eberkayk.shop;

import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class InMemoryProductRepository implements ProductRepository {
    private final Map<Integer, Product> products = new HashMap<>();
    int nextId = 1;

    @Override
    public List<Product> findAll() {
        return products.values().stream().sorted(Comparator.comparingInt(Product::id)).toList();
    }

    @Override
    public Optional<Product> findById(int id) {
        return products.values().stream().filter(n -> n.id() == id).findFirst();
    }

    @Override
    public Product create(String name, int stock) {
        Product product = new Product(nextId, name, stock);
        products.put(nextId, product);
        nextId++;
        return product;
    }

    @Override
    public boolean existByName(String name) {
        return products.values().stream().anyMatch(n -> Objects.equals(n.name(), name));
    }
}
