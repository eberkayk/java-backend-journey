package com.eberkayk.orderapi;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    private final ProductRepository repo;
    private final OrderRepository orderRepo;

    public ProductService(ProductRepository repo, OrderRepository orderRepo) {
        this.repo = repo;
        this.orderRepo = orderRepo;
    }

    public List<Product> findAll() {
        return repo.findAll();
    }

    @Cacheable("products")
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

    @Transactional
    @CacheEvict(cacheNames = "products", key = "#productId")
    public Product addStock(int productId, Integer amount) {
        Optional<Product> product = repo.findWithLockById(productId);
        if (product.isEmpty()) {
            throw new ProductNotFoundException(productId);
        }
        product.get().setStock(product.get().getStock() + amount);
        repo.save(product.get());
        return product.get();
    }

    @Transactional
    @CacheEvict(cacheNames = "products", key = "#productId")
    public Product changePrice(int productId, BigDecimal price) {
        Optional<Product> product = repo.findWithLockById(productId);
        if (product.isEmpty()) {
            throw new ProductNotFoundException(productId);
        }
        product.get().setPrice(price);
        repo.save(product.get());
        return product.get();
    }

    @Transactional
    @CacheEvict(cacheNames = "products", key = "#productId")
    public Product rename(int productId, String name) {
        Optional<Product> product = repo.findWithLockById(productId);
        if (product.isEmpty()) {
            throw new ProductNotFoundException(productId);
        }

        product.get().setName(name);
        repo.save(product.get());
        return product.get();
    }

    @Transactional
    @CacheEvict(cacheNames = "products", key = "#productId")
    public void delete(int productId) {
        Optional<Product> product = repo.findWithLockById(productId);
        if (product.isEmpty()) {
            throw new ProductNotFoundException(productId);
        }
        if (orderRepo.existsByProductId(productId)) {
            throw new ProductHasOrdersException(productId);
        }
        repo.deleteById(productId);
    }

}
