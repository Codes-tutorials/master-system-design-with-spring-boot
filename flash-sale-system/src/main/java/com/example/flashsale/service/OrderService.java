package com.example.flashsale.service;

import com.example.flashsale.model.Product;
import com.example.flashsale.model.StockOrder;
import com.example.flashsale.repository.OrderRepository;
import com.example.flashsale.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public OrderService(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public void processOrder(StockOrder order) {
        try {
            // Simulate Payment (20% chance of failure)
            if (order.getUserId() % 5 == 0) {
                throw new RuntimeException("Payment Failed for user: " + order.getUserId());
            }

            // 1. Decrement DB Stock (Optimistic Locking)
            Product product = productRepository.findById(order.getProductId()).orElse(null);
            if (product == null) {
                log.error("Product not found for order: {}", order);
                return;
            }

            if (product.getStockCount() > 0) {
                product.setStockCount(product.getStockCount() - 1);
                productRepository.save(product);
                
                // 2. Create Order
                orderRepository.save(order);
                log.info("Order created successfully for user: {}, product: {}", order.getUserId(), order.getProductId());
            } else {
                log.warn("DB Stock empty for product: {}", product.getId());
                // In a real system, we might trigger a compensation transaction to increment Redis back
            }
        } catch (Exception e) {
            log.error("Failed to process order for user: " + order.getUserId(), e);
            throw e; // Throw to trigger transaction rollback
        }
    }
}
