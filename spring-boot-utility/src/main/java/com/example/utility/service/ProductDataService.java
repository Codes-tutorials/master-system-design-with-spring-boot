package com.example.utility.service;

import com.example.utility.model.Product;
import com.example.utility.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Service to generate sample product data.
 */
@Service
public class ProductDataService {

    private static final Logger log = LoggerFactory.getLogger(ProductDataService.class);

    private final ProductRepository productRepository;

    private static final String[] CATEGORIES = { "Electronics", "Clothing", "Books", "Sports", "Home", "Toys" };
    private static final String[] ADJECTIVES = { "Premium", "Basic", "Deluxe", "Pro", "Ultra", "Mini", "Max" };
    private static final String[] NOUNS = { "Widget", "Gadget", "Item", "Device", "Product", "Thing", "Tool" };

    private final Random random = new Random();

    public ProductDataService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Generate a list of products.
     * 
     * @param count Number of products to generate
     * @return List of generated products
     */
    public List<Product> generateProducts(int count) {
        List<Product> products = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            products.add(createProduct(i));
        }
        return products;
    }

    /**
     * Generate products as a stream (for large datasets).
     */
    public IntStream generateProductStream(int count) {
        return IntStream.rangeClosed(1, count);
    }
    
    @Transactional(readOnly = true)
    public Stream<Product> streamProductsFromDb() {
        return productRepository.streamAllBy();
    }

    @Transactional(readOnly = true)
    public void streamProductsToOutput(java.io.OutputStream outputStream, com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        try (Stream<Product> stream = productRepository.streamAllBy();
             java.io.Writer writer = new java.io.OutputStreamWriter(outputStream, java.nio.charset.StandardCharsets.UTF_8)) {
            
            stream.forEach(product -> {
                try {
                    writer.write(objectMapper.writeValueAsString(product));
                    writer.write("\n");
                    // Flush periodically to avoid holding too much in memory buffers, but not every line for performance
                    // However, for NDJSON, real-time feel is good. Let's flush every 100 items.
                    // But standard NDJSON reader reads line by line.
                    writer.flush(); 
                } catch (java.io.IOException e) {
                    throw new RuntimeException("Error writing to output stream", e);
                }
            });
            writer.flush();
        } catch (java.io.IOException e) {
            throw new RuntimeException("Error closing writer", e);
        }
    }

    @Transactional
    public void seedDatabase(int count) {
        if (productRepository.count() >= count) {
            log.info("Database already seeded with {} products", productRepository.count());
            return;
        }
        
        log.info("Seeding database with {} products...", count);
        List<Product> batch = new ArrayList<>(1000);
        for (int i = 1; i <= count; i++) {
            batch.add(createProduct(i));
            if (i % 1000 == 0) {
                productRepository.saveAll(batch);
                batch.clear();
                log.debug("Saved {} products", i);
            }
        }
        if (!batch.isEmpty()) {
            productRepository.saveAll(batch);
        }
        log.info("Seeding completed.");
    }

    public Product createProduct(long id) {
        String adjective = ADJECTIVES[random.nextInt(ADJECTIVES.length)];
        String noun = NOUNS[random.nextInt(NOUNS.length)];
        String category = CATEGORIES[random.nextInt(CATEGORIES.length)];

        return Product.builder()
                // .id(id) // Let DB generate ID
                .name(adjective + " " + noun + " " + id)
                .category(category)
                .price(BigDecimal.valueOf(10 + random.nextDouble() * 990).setScale(2, java.math.RoundingMode.HALF_UP))
                .quantity(random.nextInt(100) + 1)
                .description("This is a " + adjective.toLowerCase() + " " + noun.toLowerCase() + " in the "
                        + category.toLowerCase() + " category.")
                .createdAt(LocalDateTime.now().minusDays(random.nextInt(365)))
                .build();
    }
}
