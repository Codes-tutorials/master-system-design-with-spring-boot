package com.example.activity.analytics;

import com.example.activity.model.ActivityEvent;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.stream.Collectors;

@Service
public class ActivityAnalyticsService {

    private final ConcurrentHashMap<String, LongAdder> userEventCounts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LongAdder> pageViewCounts = new ConcurrentHashMap<>();

    public void record(ActivityEvent event) {
        if (event == null) {
            return;
        }
        if (event.getUserId() != null && !event.getUserId().isEmpty()) {
            userEventCounts.computeIfAbsent(event.getUserId(), k -> new LongAdder()).increment();
        }
        if (event.getPage() != null && !event.getPage().isEmpty()) {
            pageViewCounts.computeIfAbsent(event.getPage(), k -> new LongAdder()).increment();
        }
    }

    public long getUserEventCount(String userId) {
        LongAdder adder = userEventCounts.get(userId);
        return adder != null ? adder.sum() : 0L;
    }

    public long getPageViewCount(String page) {
        LongAdder adder = pageViewCounts.get(page);
        return adder != null ? adder.sum() : 0L;
    }

    public Map<String, Long> getAllUserEventCounts() {
        return Collections.unmodifiableMap(
                userEventCounts.entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().sum()))
        );
    }

    public Map<String, Long> getAllPageViewCounts() {
        return Collections.unmodifiableMap(
                pageViewCounts.entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().sum()))
        );
    }
}

