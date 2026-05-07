package com.ecommerce.inventory;

import com.ecommerce.inventory.entity.OrderEntity;
import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.repository.OrderRepository;
import com.ecommerce.inventory.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        productRepository.save(new Product(1L, "Developer Laptop", 1200.00, 5));
    }

    @Test
    void createOrderSuccessDeductsStockAndCreatesOrder() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": 1,
                                  "quantity": 2
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.totalPrice").value(2400.0));

        Product product = productRepository.findById(1L).orElseThrow();
        assertThat(product.getStockQuantity()).isEqualTo(3);
        assertThat(orderRepository.count()).isEqualTo(1);

        OrderEntity order = orderRepository.findAll().get(0);
        assertThat(order.getProductId()).isEqualTo(1L);
        assertThat(order.getQuantity()).isEqualTo(2);
        assertThat(order.getTotalPrice()).isEqualTo(2400.0);
    }

    @Test
    void createOrderInsufficientStockReturnsBadRequestAndDoesNotPersistChanges() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": 1,
                                  "quantity": 10
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Insufficient stock available."));

        Product product = productRepository.findById(1L).orElseThrow();
        assertThat(product.getStockQuantity()).isEqualTo(5);
        assertThat(orderRepository.count()).isZero();
    }
}
