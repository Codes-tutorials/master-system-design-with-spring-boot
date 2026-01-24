package com.example.flashsale.controller;

import com.example.flashsale.model.Product;
import com.example.flashsale.repository.ProductRepository;
import com.example.flashsale.service.FlashSaleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/flashsale")
public class FlashSaleController {

    private final FlashSaleService flashSaleService;
    private final ProductRepository productRepository;

    public FlashSaleController(FlashSaleService flashSaleService, ProductRepository productRepository) {
        this.flashSaleService = flashSaleService;
        this.productRepository = productRepository;
    }

    @PostMapping("/init")
    public ResponseEntity<String> initData() {
        // Create a dummy product
        Product p = new Product();
        p.setName("iPhone 15");
        p.setPrice(BigDecimal.valueOf(999.99));
        p.setStockCount(100); // 100 items
        p.setVersion(0);
        Product saved = productRepository.save(p);
        
        // Load into Redis
        flashSaleService.loadProductStock(saved.getId());
        
        return ResponseEntity.ok("Initialized Product ID: " + saved.getId() + " with stock 100");
    }

    @PostMapping("/buy/{productId}")
    public ResponseEntity<String> buy(@PathVariable Long productId, @RequestParam Long userId) {
        String result = flashSaleService.buyProduct(userId, productId);
        return ResponseEntity.ok(result);
    }
}
