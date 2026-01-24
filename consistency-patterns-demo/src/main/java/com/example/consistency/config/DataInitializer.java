package com.example.consistency.config;

import com.example.consistency.model.Inventory;
import com.example.consistency.model.Product;
import com.example.consistency.repository.InventoryRepository;
import com.example.consistency.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Initializes sample data on application startup.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    public void run(String... args) {
        log.info("Initializing sample data...");

        // Create products
        List<Product> products = List.of(
                Product.builder()
                        .name("Laptop")
                        .sku("LAPTOP-001")
                        .price(new BigDecimal("999.99"))
                        .description("High-performance laptop")
                        .build(),
                Product.builder()
                        .name("Smartphone")
                        .sku("PHONE-001")
                        .price(new BigDecimal("699.99"))
                        .description("Latest smartphone")
                        .build(),
                Product.builder()
                        .name("Headphones")
                        .sku("AUDIO-001")
                        .price(new BigDecimal("199.99"))
                        .description("Wireless headphones")
                        .build());

        products = productRepository.saveAll(products);

        // Create inventory for each product
        for (Product product : products) {
            Inventory inventory = Inventory.builder()
                    .productId(product.getId())
                    .quantity(100) // Start with 100 units each
                    .reservedQuantity(0)
                    .build();
            inventoryRepository.save(inventory);
        }

        log.info("Sample data initialized: {} products with inventory", products.size());

        // Display products
        products.forEach(p -> log.info("  - {} (ID: {}) - ${}", p.getName(), p.getId(), p.getPrice()));
    }
}
