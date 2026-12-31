package com.eberkayk.orderapi;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {
    private final OrderRepository repo;
    private final ProductRepository productRepo;

    public OrderService(OrderRepository repo, ProductRepository productRepo) {
        this.repo = repo;
        this.productRepo = productRepo;
    }

    @Transactional
    @CacheEvict(cacheNames = "products", key = "#productId")
    public Order create(int productId, int quantity) {
        Optional<Product> product = productRepo.findWithLockById(productId);
        if (product.isEmpty()) {
            throw new ProductNotFoundException(productId);
        }
        if (product.get().getStock() < quantity) {
            throw new InsufficientStockException(productId);
        }
        BigDecimal totalPrice = product.get().getPrice().multiply(BigDecimal.valueOf(quantity));
        LocalDateTime now = LocalDateTime.now();

        product.get().setStock(product.get().getStock() - quantity);
        productRepo.save(product.get());

        return repo.save(new Order(product.get(), quantity, totalPrice, now));
    }

    public Order findById(int id) {
        Optional<Order> order = repo.findById(id);
        if (order.isEmpty()) {
            throw new OrderNotFoundException(id);
        }
        return order.get();
    }

    public List<Order> findAll() {
        return repo.findAll();
    }
}
