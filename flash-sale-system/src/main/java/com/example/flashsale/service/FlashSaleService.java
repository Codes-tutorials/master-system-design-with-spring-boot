package com.example.flashsale.service;

import com.example.flashsale.model.Product;
import com.example.flashsale.model.StockOrder;
import com.example.flashsale.repository.ProductRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

@Service
public class FlashSaleService {

    private static final Logger log = LoggerFactory.getLogger(FlashSaleService.class);

    private final RedisTemplate<String, Object> redisTemplate;
    private final ProductRepository productRepository;
    private final DefaultRedisScript<Long> stockScript;
    private final OrderService orderService;

    // Simulate Message Queue
    private final BlockingQueue<StockOrder> orderQueue = new LinkedBlockingQueue<>(10000);
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public FlashSaleService(RedisTemplate<String, Object> redisTemplate, 
                            ProductRepository productRepository, 
                            DefaultRedisScript<Long> stockScript, 
                            OrderService orderService) {
        this.redisTemplate = redisTemplate;
        this.productRepository = productRepository;
        this.stockScript = stockScript;
        this.orderService = orderService;
    }

    @PostConstruct
    public void init() {
        // Start Async Consumer
        executorService.submit(this::processOrders);
    }

    // Initialize Stock in Redis from DB
    public void loadProductStock(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        redisTemplate.opsForValue().set("product_stock_" + productId, product.getStockCount().toString());
    }

    public String buyProduct(Long userId, Long productId) {
        // 1. Redis Atomic Decrement
        List<String> keys = Collections.singletonList("product_stock_" + productId);
        Long result = redisTemplate.execute(stockScript, keys);

        if (result == null || result == -1) {
            return "Stock not initialized";
        }
        if (result == 0) {
            return "Out of Stock";
        }

        // 2. Push to Queue (Async Processing)
        StockOrder order = new StockOrder();
        order.setUserId(userId);
        order.setProductId(productId);
        order.setCreateTime(LocalDateTime.now());
        
        boolean offer = orderQueue.offer(order);
        if (!offer) {
            // Queue full - rollback redis (optional, complex in distributed system)
            revertStock(productId); // Revert immediately if queue is full
            return "System Busy";
        }

        return "Order Processing";
    }

    public void revertStock(Long productId) {
        String key = "product_stock_" + productId;
        try {
            redisTemplate.opsForValue().increment(key);
            log.info("Stock reverted for product: {}", productId);
        } catch (Exception e) {
            log.error("Failed to revert stock for product: " + productId, e);
        }
    }

    // Async Consumer
    private void processOrders() {
        while (true) {
            try {
                StockOrder order = orderQueue.take();
                orderService.processOrder(order);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error processing order", e);
            }
        }
    }
}
