package com.example.utility.service;

import com.example.utility.model.Product;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Service to generate sample product data.
 */
@Service
public class ProductDataService {

    private static final String[] CATEGORIES = { "Electronics", "Clothing", "Books", "Sports", "Home", "Toys" };
    private static final String[] ADJECTIVES = { "Premium", "Basic", "Deluxe", "Pro", "Ultra", "Mini", "Max" };
    private static final String[] NOUNS = { "Widget", "Gadget", "Item", "Device", "Product", "Thing", "Tool" };

    private final Random random = new Random();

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

    public Product createProduct(long id) {
        String adjective = ADJECTIVES[random.nextInt(ADJECTIVES.length)];
        String noun = NOUNS[random.nextInt(NOUNS.length)];
        String category = CATEGORIES[random.nextInt(CATEGORIES.length)];

        return Product.builder()
                .id(id)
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
