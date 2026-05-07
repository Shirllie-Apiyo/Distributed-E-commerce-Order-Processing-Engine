package com.ecommerce.inventory.controller;

import com.ecommerce.inventory.dto.CreateOrderRequest;
import com.ecommerce.inventory.dto.ErrorResponse;
import com.ecommerce.inventory.entity.OrderEntity;
import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.service.InsufficientStockException;
import com.ecommerce.inventory.service.OrderProcessingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class InventoryController {

    private final OrderProcessingService orderProcessingService;

    public InventoryController(OrderProcessingService orderProcessingService) {
        this.orderProcessingService = orderProcessingService;
    }

    @GetMapping("/products")
    public List<Product> getProducts() {
        return orderProcessingService.getProducts();
    }

    @PostMapping("/orders")
    public ResponseEntity<OrderEntity> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderEntity createdOrder = orderProcessingService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdOrder);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(InsufficientStockException exception) {
        return ResponseEntity.badRequest().body(new ErrorResponse(exception.getMessage()));
    }
}
