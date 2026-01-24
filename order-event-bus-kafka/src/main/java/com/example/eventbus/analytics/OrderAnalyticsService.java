package com.example.eventbus.analytics;

import com.example.eventbus.event.OrderEvent;
import com.example.eventbus.event.OrderEventType;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.stream.Collectors;

@Service
public class OrderAnalyticsService {

    private final ConcurrentHashMap<String, LongAdder> userOrderCounts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<OrderEventType, LongAdder> eventTypeCounts = new ConcurrentHashMap<>();

    public void record(OrderEvent event) {
        if (event == null) {
            return;
        }
        if (event.getUserId() != null && !event.getUserId().isEmpty()) {
            userOrderCounts.computeIfAbsent(event.getUserId(), k -> new LongAdder()).increment();
        }
        if (event.getType() != null) {
            eventTypeCounts.computeIfAbsent(event.getType(), k -> new LongAdder()).increment();
        }
    }

    public long getUserOrderCount(String userId) {
        LongAdder adder = userOrderCounts.get(userId);
        return adder != null ? adder.sum() : 0L;
    }

    public Map<String, Long> getAllUserOrderCounts() {
        return Collections.unmodifiableMap(
                userOrderCounts.entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().sum()))
        );
    }

    public Map<String, Long> getEventTypeCounts() {
        return Collections.unmodifiableMap(
                eventTypeCounts.entrySet().stream()
                        .collect(Collectors.toMap(e -> e.getKey().name(), e -> e.getValue().sum()))
        );
    }
}

