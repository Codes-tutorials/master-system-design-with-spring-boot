package com.example.flashsale;

import com.example.flashsale.service.FlashSaleService;
import com.example.flashsale.model.Product;
import com.example.flashsale.repository.ProductRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import redis.embedded.RedisServer;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class FlashSaleApplicationTests {

    @TestConfiguration
    static class RedisTestConfig {
        private RedisServer redisServer;

        @PostConstruct
        public void startRedis() throws Exception {
            // Start on port 6380 as defined in application.yml
            redisServer = new RedisServer(6380);
            redisServer.start();
        }

        @PreDestroy
        public void stopRedis() {
            if (redisServer != null) {
                try {
                    redisServer.stop();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    @Autowired
    private FlashSaleService flashSaleService;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void testConcurrency() throws InterruptedException {
        // 1. Setup Data
        Product p = new Product();
        p.setName("Test Phone");
        p.setPrice(BigDecimal.valueOf(100));
        p.setStockCount(10); // Only 10 items
        p.setVersion(0);
        Product saved = productRepository.save(p);

        flashSaleService.loadProductStock(saved.getId());

        // 2. Simulate 100 concurrent requests
        int threadCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger();

        for (int i = 0; i < threadCount; i++) {
            long userId = i;
            executor.submit(() -> {
                try {
                    String result = flashSaleService.buyProduct(userId, saved.getId());
                    if ("Order Processing".equals(result)) {
                        successCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        
        // 3. Verify
        System.out.println("Successful Orders Initiated: " + successCount.get());
        
        // Should exactly match stock count (10)
        assertEquals(10, successCount.get());
        
        // Verify DB consistency (async consumer might take time, so we wait a bit)
        Thread.sleep(2000);
        
        Product finalProduct = productRepository.findById(saved.getId()).orElseThrow();
        // DB Stock should be 0
        assertEquals(0, finalProduct.getStockCount());
    }
}
