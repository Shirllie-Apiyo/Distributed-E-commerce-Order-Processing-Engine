package com.ecommerce.inventory.config;

import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initializeProducts(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() > 0) {
                return;
            }

            List<Product> products = List.of(
                    new Product(1L, "Developer Laptop", 1200.00, 5),
                    new Product(2L, "Mechanical Keyboard", 150.00, 15),
                    new Product(3L, "UltraWide Monitor", 450.00, 8)
            );

            productRepository.saveAll(products);
        };
    }
}
