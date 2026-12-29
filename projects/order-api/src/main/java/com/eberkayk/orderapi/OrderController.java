package com.eberkayk.orderapi;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping("/orders")
    ResponseEntity<Order> postOrder(@Valid @RequestBody CreateOrderRequest req) {
        Order order = service.create(req.productId(), req.quantity());
        return ResponseEntity.created(URI.create("/orders/" + order.getId())).body(order);
    }

    @GetMapping("/orders")
    List<Order> getOrders() {
        return service.findAll();
    }

    @GetMapping("/orders/{id}")
    Order getOrder(@PathVariable int id) {
        return service.findById(id);
    }
}
