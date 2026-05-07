package com.ecommerce.inventory.service;

import com.ecommerce.inventory.dto.CreateOrderRequest;
import com.ecommerce.inventory.entity.OrderEntity;
import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.repository.OrderRepository;
import com.ecommerce.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderProcessingService {

    private static final String SUCCESS_STATUS = "SUCCESS";
    private static final String INSUFFICIENT_STOCK_MESSAGE = "Insufficient stock available.";

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public OrderProcessingService(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    public List<Product> getProducts() {
        return productRepository.findAll();
    }

    @Transactional
    public OrderEntity createOrder(CreateOrderRequest request) {
        Product product = productRepository.findByIdForUpdate(request.getProductId())
                .orElseThrow(() -> new InsufficientStockException(INSUFFICIENT_STOCK_MESSAGE));

        if (product.getStockQuantity() < request.getQuantity()) {
            throw new InsufficientStockException(INSUFFICIENT_STOCK_MESSAGE);
        }

        int updatedStock = product.getStockQuantity() - request.getQuantity();
        product.setStockQuantity(updatedStock);

        double totalPrice = product.getPrice() * request.getQuantity();
        OrderEntity order = new OrderEntity(product.getId(), request.getQuantity(), totalPrice, SUCCESS_STATUS);

        productRepository.save(product);
        return orderRepository.save(order);
    }
}
