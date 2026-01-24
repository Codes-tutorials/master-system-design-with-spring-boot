package com.example.consistency.service.strategy;

import com.example.consistency.dto.OrderRequest;
import com.example.consistency.dto.OrderResponse;
import com.example.consistency.event.OrderCreatedEvent;
import com.example.consistency.model.ConsistencyMode;
import com.example.consistency.model.Order;
import com.example.consistency.model.OrderStatus;
import com.example.consistency.model.Product;
import com.example.consistency.repository.OrderRepository;
import com.example.consistency.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventualConsistencyStrategy implements OrderProcessingStrategy {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    @Value("${app.kafka.topics.order-created}")
    private String orderCreatedTopic;

    @Override
    @Transactional
    public OrderResponse processOrder(OrderRequest request) {
        long startTime = System.currentTimeMillis();

        log.info("[EVENTUAL-STRATEGY] Starting order creation for product {} with quantity {}",
                request.getProductId(), request.getQuantity());

        // 1. Find product
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + request.getProductId()));

        // 2. Create PENDING order
        Order order = Order.builder()
                .productId(product.getId())
                .quantity(request.getQuantity())
                .totalPrice(product.getPrice().multiply(java.math.BigDecimal.valueOf(request.getQuantity())))
                .status(OrderStatus.PENDING)
                .consistencyMode(ConsistencyMode.EVENTUAL)
                .processingTimeMs(System.currentTimeMillis() - startTime)
                .statusMessage("Order accepted - processing asynchronously")
                .build();

        order = orderRepository.save(order);

        // 3. Publish event
        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .orderId(order.getId())
                .productId(order.getProductId())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .createdAt(Instant.now())
                .build();

        kafkaTemplate.send(orderCreatedTopic, String.valueOf(order.getId()), event);

        return buildResponse(order, product,
                "EVENTUAL CONSISTENCY (STRATEGY): Request returned IMMEDIATELY. " +
                        "Inventory updated ASYNCHRONOUSLY via Kafka. Check status later.");
    }

    private OrderResponse buildResponse(Order order, Product product, String explanation) {
        return OrderResponse.builder()
                .orderId(order.getId())
                .productId(order.getProductId())
                .productName(product.getName())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus())
                .consistencyMode(order.getConsistencyMode())
                .createdAt(order.getCreatedAt())
                .processingTimeMs(order.getProcessingTimeMs())
                .message(order.getStatusMessage())
                .consistencyExplanation(explanation)
                .build();
    }
}
