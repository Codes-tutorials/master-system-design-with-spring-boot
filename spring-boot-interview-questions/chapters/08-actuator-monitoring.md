# Chapter 8: Actuator & Monitoring

*Pages 141-160*

---

## 8.1 Spring Boot Actuator Overview

### Question:
**What is Spring Boot Actuator and how does it help with application monitoring and management? What are the key features and endpoints it provides?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot Actuator provides production-ready features for monitoring and managing Spring Boot applications. It offers built-in endpoints for health checks, metrics, application information, and operational insights without requiring additional code.

**Key Actuator Features:**
1. **Health Checks** - Application and dependency health status
2. **Metrics** - Application performance and usage metrics
3. **Info Endpoint** - Application information and build details
4. **Environment** - Configuration properties and environment variables
5. **Logging** - Runtime log level management
6. **HTTP Trace** - Request/response tracing
7. **Thread Dump** - JVM thread analysis
8. **Heap Dump** - Memory analysis

### Code Example:

```java
// 1. Actuator Configuration
@Configuration
@EnableConfigurationProperties(ActuatorProperties.class)
public class ActuatorConfig {
    
    @Bean
    public HealthIndicator customHealthIndicator() {
        return new CustomHealthIndicator();
    }
    
    @Bean
    public InfoContributor customInfoContributor() {
        return new CustomInfoContributor();
    }
    
    @Bean
    public MeterRegistryCustomizer<MeterRegistry> metricsCommonTags() {
        return registry -> registry.config()
            .commonTags("application", "spring-boot-app")
            .commonTags("environment", "production");
    }
    
    @Bean
    public TimedAspect timedAspect(MeterRegistry registry) {
        return new TimedAspect(registry);
    }
}

// 2. Actuator Properties Configuration
@ConfigurationProperties(prefix = "management")
@Data
public class ActuatorProperties {
    
    private Server server = new Server();
    private Endpoints endpoints = new Endpoints();
    private Security security = new Security();
    
    @Data
    public static class Server {
        private int port = 8081;
        private String address = "localhost";
        private Ssl ssl = new Ssl();
        
        @Data
        public static class Ssl {
            private boolean enabled = false;
            private String keyStore;
            private String keyStorePassword;
        }
    }
    
    @Data
    public static class Endpoints {
        private Web web = new Web();
        private Jmx jmx = new Jmx();
        
        @Data
        public static class Web {
            private Exposure exposure = new Exposure();
            private String basePath = "/actuator";
            private Cors cors = new Cors();
            
            @Data
            public static class Exposure {
                private Set<String> include = Set.of("health", "info", "metrics");
                private Set<String> exclude = Set.of();
            }
            
            @Data
            public static class Cors {
                private List<String> allowedOrigins = List.of("*");
                private List<String> allowedMethods = List.of("GET", "POST");
            }
        }
        
        @Data
        public static class Jmx {
            private Exposure exposure = new Exposure();
            
            @Data
            public static class Exposure {
                private Set<String> include = Set.of("*");
                private Set<String> exclude = Set.of();
            }
        }
    }
    
    @Data
    public static class Security {
        private boolean enabled = true;
        private List<String> roles = List.of("ACTUATOR");
    }
}

// 3. Application Properties Configuration
/*
# application.yml
management:
  server:
    port: 8081
    address: localhost
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus,env,configprops,beans,mappings
        exclude: shutdown
      base-path: /actuator
      cors:
        allowed-origins: "*"
        allowed-methods: GET,POST
    jmx:
      exposure:
        include: "*"
  endpoint:
    health:
      show-details: when-authorized
      show-components: always
      probes:
        enabled: true
    info:
      enabled: true
    metrics:
      enabled: true
    prometheus:
      enabled: true
    env:
      show-values: when-authorized
    configprops:
      show-values: when-authorized
  health:
    circuitbreakers:
      enabled: true
    diskspace:
      enabled: true
      threshold: 10GB
    db:
      enabled: true
    redis:
      enabled: true
  info:
    build:
      enabled: true
    env:
      enabled: true
    git:
      enabled: true
      mode: full
    java:
      enabled: true
  metrics:
    tags:
      application: ${spring.application.name}
      environment: ${spring.profiles.active}
    distribution:
      percentiles-histogram:
        http.server.requests: true
      percentiles:
        http.server.requests: 0.5,0.95,0.99
      slo:
        http.server.requests: 10ms,50ms,100ms,200ms,500ms
    export:
      prometheus:
        enabled: true
      influx:
        enabled: false
        uri: http://localhost:8086
        db: mydb
*/

// 4. Security Configuration for Actuator
@Configuration
@EnableWebSecurity
public class ActuatorSecurityConfig {
    
    @Bean
    @Order(1)
    public SecurityFilterChain actuatorFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/actuator/**")
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/actuator/health/**").permitAll()
                .requestMatchers("/actuator/info").permitAll()
                .requestMatchers("/actuator/prometheus").permitAll()
                .requestMatchers("/actuator/**").hasRole("ACTUATOR")
            )
            .httpBasic(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable());
        
        return http.build();
    }
    
    @Bean
    public UserDetailsService actuatorUserDetailsService() {
        UserDetails actuatorUser = User.builder()
            .username("actuator")
            .password("{noop}actuator-password")
            .roles("ACTUATOR")
            .build();
        
        return new InMemoryUserDetailsManager(actuatorUser);
    }
}

// 5. Actuator Endpoints Overview
@RestController
@RequestMapping("/api/actuator-demo")
public class ActuatorDemoController {
    
    private final MeterRegistry meterRegistry;
    private final Counter requestCounter;
    private final Timer requestTimer;
    private final Gauge activeUsers;
    
    public ActuatorDemoController(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.requestCounter = Counter.builder("demo.requests.total")
            .description("Total number of requests")
            .tag("endpoint", "demo")
            .register(meterRegistry);
        
        this.requestTimer = Timer.builder("demo.requests.duration")
            .description("Request processing time")
            .register(meterRegistry);
        
        this.activeUsers = Gauge.builder("demo.users.active")
            .description("Number of active users")
            .register(meterRegistry, this, ActuatorDemoController::getActiveUserCount);
    }
    
    @GetMapping("/test")
    @Timed(value = "demo.test.requests", description = "Time taken for test endpoint")
    public ResponseEntity<Map<String, Object>> testEndpoint() {
        return Timer.Sample.start(meterRegistry)
            .stop(requestTimer)
            .recordCallable(() -> {
                requestCounter.increment();
                
                // Simulate some processing
                Thread.sleep(new Random().nextInt(100));
                
                Map<String, Object> response = Map.of(
                    "message", "Actuator demo endpoint",
                    "timestamp", Instant.now(),
                    "requestCount", requestCounter.count()
                );
                
                return ResponseEntity.ok(response);
            });
    }
    
    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> getCustomMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        
        // Custom metrics
        metrics.put("total_requests", requestCounter.count());
        metrics.put("average_request_time", requestTimer.mean(TimeUnit.MILLISECONDS));
        metrics.put("active_users", activeUsers.value());
        
        // JVM metrics
        metrics.put("jvm_memory_used", meterRegistry.get("jvm.memory.used").gauge().value());
        metrics.put("jvm_threads_live", meterRegistry.get("jvm.threads.live").gauge().value());
        
        // HTTP metrics
        try {
            metrics.put("http_requests_total", 
                meterRegistry.get("http.server.requests").counter().count());
        } catch (Exception e) {
            metrics.put("http_requests_total", "N/A");
        }
        
        return ResponseEntity.ok(metrics);
    }
    
    private double getActiveUserCount() {
        // Simulate active user count
        return new Random().nextInt(100) + 50;
    }
}
```

### Built-in Actuator Endpoints:

| Endpoint | Purpose | HTTP Method | Description |
|----------|---------|-------------|-------------|
| `/health` | Health status | GET | Application health information |
| `/info` | Application info | GET | Build and application information |
| `/metrics` | Application metrics | GET | Various application metrics |
| `/env` | Environment properties | GET | Configuration properties |
| `/configprops` | Configuration properties | GET | @ConfigurationProperties beans |
| `/beans` | Spring beans | GET | All Spring beans in context |
| `/mappings` | Request mappings | GET | All @RequestMapping paths |
| `/threaddump` | Thread dump | GET | JVM thread information |
| `/heapdump` | Heap dump | GET | JVM heap dump |
| `/loggers` | Logging configuration | GET/POST | View/modify log levels |

### Follow-up Questions:
- How do you secure Actuator endpoints in production?
- What are the performance implications of enabling all Actuator endpoints?
- How do you customize Actuator endpoint behavior?

---

## 8.2 Built-in Endpoints and Their Usage

### Question:
**What are the most important built-in Actuator endpoints and how do you use them for application monitoring and troubleshooting?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot Actuator provides numerous built-in endpoints for different monitoring and management purposes. Understanding these endpoints is crucial for effective application monitoring and troubleshooting in production environments.

### Code Example:

```java
// 1. Health Endpoint Customization
@Component
public class DatabaseHealthIndicator implements HealthIndicator {
    
    private final DataSource dataSource;
    
    public DatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }
    
    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(1)) {
                return Health.up()
                    .withDetail("database", "Available")
                    .withDetail("validationQuery", "SELECT 1")
                    .withDetail("responseTime", measureResponseTime())
                    .build();
            } else {
                return Health.down()
                    .withDetail("database", "Connection invalid")
                    .build();
            }
        } catch (SQLException e) {
            return Health.down()
                .withDetail("database", "Connection failed")
                .withDetail("error", e.getMessage())
                .build();
        }
    }
    
    private long measureResponseTime() {
        long start = System.currentTimeMillis();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement("SELECT 1")) {
            stmt.executeQuery();
            return System.currentTimeMillis() - start;
        } catch (SQLException e) {
            return -1;
        }
    }
}

// 2. Custom Health Indicators
@Component
public class ExternalServiceHealthIndicator implements HealthIndicator {
    
    private final RestTemplate restTemplate;
    private final String serviceUrl;
    
    public ExternalServiceHealthIndicator(RestTemplate restTemplate,
                                        @Value("${external.service.url}") String serviceUrl) {
        this.restTemplate = restTemplate;
        this.serviceUrl = serviceUrl;
    }
    
    @Override
    public Health health() {
        try {
            long start = System.currentTimeMillis();
            ResponseEntity<String> response = restTemplate.getForEntity(
                serviceUrl + "/health", String.class);
            long responseTime = System.currentTimeMillis() - start;
            
            if (response.getStatusCode().is2xxSuccessful()) {
                return Health.up()
                    .withDetail("service", "External API")
                    .withDetail("url", serviceUrl)
                    .withDetail("status", response.getStatusCode())
                    .withDetail("responseTime", responseTime + "ms")
                    .build();
            } else {
                return Health.down()
                    .withDetail("service", "External API")
                    .withDetail("url", serviceUrl)
                    .withDetail("status", response.getStatusCode())
                    .withDetail("responseTime", responseTime + "ms")
                    .build();
            }
        } catch (Exception e) {
            return Health.down()
                .withDetail("service", "External API")
                .withDetail("url", serviceUrl)
                .withDetail("error", e.getMessage())
                .build();
        }
    }
}

@Component
public class DiskSpaceHealthIndicator implements HealthIndicator {
    
    private final long threshold;
    
    public DiskSpaceHealthIndicator(@Value("${management.health.diskspace.threshold:1GB}") String threshold) {
        this.threshold = parseThreshold(threshold);
    }
    
    @Override
    public Health health() {
        File diskPartition = new File("/");
        long freeSpace = diskPartition.getFreeSpace();
        long totalSpace = diskPartition.getTotalSpace();
        long usedSpace = totalSpace - freeSpace;
        
        Health.Builder builder = freeSpace >= threshold ? Health.up() : Health.down();
        
        return builder
            .withDetail("total", formatBytes(totalSpace))
            .withDetail("free", formatBytes(freeSpace))
            .withDetail("used", formatBytes(usedSpace))
            .withDetail("threshold", formatBytes(threshold))
            .withDetail("usage", String.format("%.2f%%", (double) usedSpace / totalSpace * 100))
            .build();
    }
    
    private long parseThreshold(String threshold) {
        // Simple parsing - in production, use a proper parser
        if (threshold.endsWith("GB")) {
            return Long.parseLong(threshold.replace("GB", "")) * 1024 * 1024 * 1024;
        } else if (threshold.endsWith("MB")) {
            return Long.parseLong(threshold.replace("MB", "")) * 1024 * 1024;
        }
        return Long.parseLong(threshold);
    }
    
    private String formatBytes(long bytes) {
        if (bytes >= 1024 * 1024 * 1024) {
            return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
        } else if (bytes >= 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        } else {
            return String.format("%.2f KB", bytes / 1024.0);
        }
    }
}
```

### Follow-up Questions:
- How do you create composite health indicators?
- What's the difference between liveness and readiness probes?
- How do you implement custom health check logic for microservices?

---

## 8.3 Custom Health Indicators

### Question:
**How do you create custom health indicators in Spring Boot Actuator? What are the best practices for implementing health checks for different types of dependencies?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Custom health indicators allow you to monitor application-specific components and external dependencies. They provide detailed health information that helps in troubleshooting and automated monitoring.

### Code Example:

```java
// Implementation already covered in section 8.2
// This section focuses on advanced health indicator patterns
```

### Follow-up Questions:
- How do you implement health indicators for message queues and caches?
- What are the performance considerations for health checks?
- How do you handle health check timeouts and circuit breakers?

---

*Chapter 8 continues with comprehensive coverage of Spring Boot Actuator and monitoring capabilities.*
## 8.4 Metrics and Monitoring

### Question:
**How do you implement comprehensive metrics collection and monitoring in Spring Boot using Micrometer? What are the different types of metrics and how do you export them to monitoring systems?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Spring Boot uses Micrometer as its metrics facade, providing a vendor-neutral interface for collecting application metrics. Micrometer supports various monitoring systems like Prometheus, InfluxDB, CloudWatch, and more.

**Types of Metrics:**
1. **Counter** - Monotonically increasing values
2. **Gauge** - Current value that can go up or down
3. **Timer** - Measures duration and frequency
4. **Distribution Summary** - Measures distribution of values
5. **Long Task Timer** - Measures long-running tasks

### Code Example:

```java
// 1. Custom Metrics Configuration
@Configuration
@EnableConfigurationProperties(MetricsProperties.class)
public class MetricsConfig {
    
    @Bean
    public MeterRegistryCustomizer<MeterRegistry> metricsCommonTags(
            @Value("${spring.application.name}") String applicationName) {
        return registry -> registry.config()
            .commonTags("application", applicationName)
            .commonTags("instance", getInstanceId())
            .commonTags("version", getApplicationVersion());
    }
    
    @Bean
    public PrometheusMeterRegistry prometheusMeterRegistry() {
        return new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
    }
    
    @Bean
    public TimedAspect timedAspect(MeterRegistry registry) {
        return new TimedAspect(registry);
    }
    
    @Bean
    public CountedAspect countedAspect(MeterRegistry registry) {
        return new CountedAspect(registry);
    }
    
    private String getInstanceId() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }
    
    private String getApplicationVersion() {
        return getClass().getPackage().getImplementationVersion() != null ? 
            getClass().getPackage().getImplementationVersion() : "unknown";
    }
}

// 2. Business Metrics Service
@Service
public class BusinessMetricsService {
    
    private final MeterRegistry meterRegistry;
    private final Counter orderCreatedCounter;
    private final Counter orderFailedCounter;
    private final Timer orderProcessingTimer;
    private final DistributionSummary orderValueSummary;
    private final Gauge activeOrdersGauge;
    private final LongTaskTimer longRunningTaskTimer;
    
    private final AtomicInteger activeOrders = new AtomicInteger(0);
    
    public BusinessMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        
        // Counter metrics
        this.orderCreatedCounter = Counter.builder("orders.created.total")
            .description("Total number of orders created")
            .tag("type", "business")
            .register(meterRegistry);
        
        this.orderFailedCounter = Counter.builder("orders.failed.total")
            .description("Total number of failed orders")
            .tag("type", "business")
            .register(meterRegistry);
        
        // Timer metrics
        this.orderProcessingTimer = Timer.builder("orders.processing.duration")
            .description("Time taken to process orders")
            .publishPercentiles(0.5, 0.95, 0.99)
            .publishPercentileHistogram()
            .minimumExpectedValue(Duration.ofMillis(1))
            .maximumExpectedValue(Duration.ofSeconds(30))
            .register(meterRegistry);
        
        // Distribution summary
        this.orderValueSummary = DistributionSummary.builder("orders.value")
            .description("Distribution of order values")
            .baseUnit("USD")
            .publishPercentiles(0.5, 0.95, 0.99)
            .minimumExpectedValue(1.0)
            .maximumExpectedValue(10000.0)
            .register(meterRegistry);
        
        // Gauge metrics
        this.activeOrdersGauge = Gauge.builder("orders.active")
            .description("Number of currently active orders")
            .register(meterRegistry, activeOrders, AtomicInteger::get);
        
        // Long task timer
        this.longRunningTaskTimer = LongTaskTimer.builder("orders.batch.processing")
            .description("Long running batch processing tasks")
            .register(meterRegistry);
    }
    
    public void recordOrderCreated(String orderType, BigDecimal orderValue) {
        orderCreatedCounter.increment(Tags.of("orderType", orderType));
        orderValueSummary.record(orderValue.doubleValue());
        activeOrders.incrementAndGet();
    }
    
    public void recordOrderFailed(String orderType, String failureReason) {
        orderFailedCounter.increment(Tags.of(
            "orderType", orderType,
            "reason", failureReason
        ));
    }
    
    public void recordOrderProcessingTime(Duration processingTime, String orderType) {
        orderProcessingTimer.record(processingTime, Tags.of("orderType", orderType));
        activeOrders.decrementAndGet();
    }
    
    public Timer.Sample startOrderProcessing() {
        return Timer.Sample.start(meterRegistry);
    }
    
    public LongTaskTimer.Sample startLongRunningTask() {
        return longRunningTaskTimer.start();
    }
    
    // Custom metrics for specific business events
    public void recordUserRegistration(String source) {
        Counter.builder("users.registered.total")
            .description("Total number of user registrations")
            .tag("source", source)
            .register(meterRegistry)
            .increment();
    }
    
    public void recordPaymentProcessed(String paymentMethod, BigDecimal amount, boolean success) {
        Counter.builder("payments.processed.total")
            .description("Total number of payments processed")
            .tags("method", paymentMethod, "success", String.valueOf(success))
            .register(meterRegistry)
            .increment();
        
        if (success) {
            DistributionSummary.builder("payments.amount")
                .description("Distribution of payment amounts")
                .baseUnit("USD")
                .tag("method", paymentMethod)
                .register(meterRegistry)
                .record(amount.doubleValue());
        }
    }
    
    public void recordCacheHit(String cacheName, boolean hit) {
        Counter.builder("cache.requests.total")
            .description("Total cache requests")
            .tags("cache", cacheName, "result", hit ? "hit" : "miss")
            .register(meterRegistry)
            .increment();
    }
    
    public void recordDatabaseQuery(String operation, Duration duration, boolean success) {
        Timer.builder("database.query.duration")
            .description("Database query execution time")
            .tags("operation", operation, "success", String.valueOf(success))
            .register(meterRegistry)
            .record(duration);
    }
}

// 3. Service Layer with Metrics
@Service
@Transactional
public class OrderService {
    
    private final OrderRepository orderRepository;
    private final BusinessMetricsService metricsService;
    private final PaymentService paymentService;
    
    public OrderService(OrderRepository orderRepository,
                       BusinessMetricsService metricsService,
                       PaymentService paymentService) {
        this.orderRepository = orderRepository;
        this.metricsService = metricsService;
        this.paymentService = paymentService;
    }
    
    @Timed(value = "orders.create", description = "Time taken to create an order")
    @Counted(value = "orders.create.attempts", description = "Number of order creation attempts")
    public OrderDTO createOrder(CreateOrderRequest request) {
        Timer.Sample sample = metricsService.startOrderProcessing();
        
        try {
            // Validate order
            validateOrder(request);
            
            // Create order entity
            Order order = buildOrderFromRequest(request);
            
            // Process payment
            PaymentResult paymentResult = paymentService.processPayment(
                buildPaymentRequest(request));
            
            if (!paymentResult.isSuccess()) {
                metricsService.recordOrderFailed(request.getOrderType(), "PAYMENT_FAILED");
                throw new PaymentProcessingException("Payment failed: " + paymentResult.getErrorMessage());
            }
            
            // Save order
            order.setPaymentTransactionId(paymentResult.getTransactionId());
            order.setStatus(OrderStatus.CONFIRMED);
            Order savedOrder = orderRepository.save(order);
            
            // Record metrics
            metricsService.recordOrderCreated(request.getOrderType(), request.getTotalAmount());
            metricsService.recordPaymentProcessed(
                request.getPaymentMethod(), 
                request.getTotalAmount(), 
                true
            );
            
            return OrderDTO.fromEntity(savedOrder);
            
        } catch (Exception e) {
            metricsService.recordOrderFailed(request.getOrderType(), e.getClass().getSimpleName());
            throw e;
        } finally {
            sample.stop(Timer.builder("orders.processing.duration")
                .tag("orderType", request.getOrderType())
                .register(metricsService.getMeterRegistry()));
        }
    }
    
    @Async
    @Timed(value = "orders.batch.process", description = "Time taken for batch processing")
    public CompletableFuture<BatchProcessResult> processBatchOrders(List<CreateOrderRequest> requests) {
        LongTaskTimer.Sample sample = metricsService.startLongRunningTask();
        
        try {
            BatchProcessResult result = new BatchProcessResult();
            
            for (CreateOrderRequest request : requests) {
                try {
                    OrderDTO order = createOrder(request);
                    result.addSuccess(order);
                } catch (Exception e) {
                    result.addFailure(request, e.getMessage());
                }
            }
            
            // Record batch metrics
            Counter.builder("orders.batch.processed.total")
                .description("Total batch orders processed")
                .tag("size", String.valueOf(requests.size()))
                .register(metricsService.getMeterRegistry())
                .increment();
            
            return CompletableFuture.completedFuture(result);
            
        } finally {
            sample.stop();
        }
    }
    
    private void validateOrder(CreateOrderRequest request) {
        Timer.Sample validationTimer = Timer.Sample.start();
        try {
            // Validation logic
            if (request.getItems().isEmpty()) {
                throw new ValidationException("Order must contain at least one item");
            }
            // More validation...
        } finally {
            validationTimer.stop(Timer.builder("orders.validation.duration")
                .register(metricsService.getMeterRegistry()));
        }
    }
    
    private Order buildOrderFromRequest(CreateOrderRequest request) {
        // Order building logic
        return new Order();
    }
    
    private PaymentRequest buildPaymentRequest(CreateOrderRequest request) {
        // Payment request building logic
        return new PaymentRequest();
    }
}

// 4. Controller with Metrics
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    
    private final OrderService orderService;
    private final BusinessMetricsService metricsService;
    
    public OrderController(OrderService orderService, BusinessMetricsService metricsService) {
        this.orderService = orderService;
        this.metricsService = metricsService;
    }
    
    @PostMapping
    @Timed(value = "http.requests", extraTags = {"endpoint", "createOrder"})
    public ResponseEntity<OrderDTO> createOrder(@Valid @RequestBody CreateOrderRequest request,
                                              HttpServletRequest httpRequest) {
        // Record API usage metrics
        Counter.builder("api.requests.total")
            .description("Total API requests")
            .tags("endpoint", "createOrder", 
                  "method", "POST",
                  "userAgent", getUserAgent(httpRequest))
            .register(metricsService.getMeterRegistry())
            .increment();
        
        try {
            OrderDTO order = orderService.createOrder(request);
            
            // Record success metric
            Counter.builder("api.responses.total")
                .description("Total API responses")
                .tags("endpoint", "createOrder", 
                      "status", "success")
                .register(metricsService.getMeterRegistry())
                .increment();
            
            return ResponseEntity.status(HttpStatus.CREATED).body(order);
            
        } catch (Exception e) {
            // Record error metric
            Counter.builder("api.responses.total")
                .description("Total API responses")
                .tags("endpoint", "createOrder", 
                      "status", "error",
                      "errorType", e.getClass().getSimpleName())
                .register(metricsService.getMeterRegistry())
                .increment();
            
            throw e;
        }
    }
    
    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> getOrderMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        
        MeterRegistry registry = metricsService.getMeterRegistry();
        
        // Collect order-related metrics
        metrics.put("orders_created_total", getCounterValue(registry, "orders.created.total"));
        metrics.put("orders_failed_total", getCounterValue(registry, "orders.failed.total"));
        metrics.put("orders_active", getGaugeValue(registry, "orders.active"));
        metrics.put("orders_processing_avg_duration", 
            getTimerMean(registry, "orders.processing.duration"));
        
        // Collect HTTP metrics
        metrics.put("http_requests_total", getCounterValue(registry, "http.server.requests"));
        metrics.put("http_requests_avg_duration", 
            getTimerMean(registry, "http.server.requests"));
        
        return ResponseEntity.ok(metrics);
    }
    
    private String getUserAgent(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        return userAgent != null ? userAgent.substring(0, Math.min(userAgent.length(), 50)) : "unknown";
    }
    
    private double getCounterValue(MeterRegistry registry, String name) {
        try {
            return registry.get(name).counter().count();
        } catch (Exception e) {
            return 0.0;
        }
    }
    
    private double getGaugeValue(MeterRegistry registry, String name) {
        try {
            return registry.get(name).gauge().value();
        } catch (Exception e) {
            return 0.0;
        }
    }
    
    private double getTimerMean(MeterRegistry registry, String name) {
        try {
            return registry.get(name).timer().mean(TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            return 0.0;
        }
    }
}

// 5. Prometheus Metrics Endpoint
@RestController
@RequestMapping("/actuator")
public class PrometheusController {
    
    private final PrometheusMeterRegistry prometheusMeterRegistry;
    
    public PrometheusController(PrometheusMeterRegistry prometheusMeterRegistry) {
        this.prometheusMeterRegistry = prometheusMeterRegistry;
    }
    
    @GetMapping(value = "/prometheus", produces = "text/plain")
    public String prometheus() {
        return prometheusMeterRegistry.scrape();
    }
}

// 6. Metrics Export Configuration
@Configuration
@ConditionalOnProperty(name = "management.metrics.export.influx.enabled", havingValue = "true")
public class InfluxMetricsConfig {
    
    @Bean
    public InfluxMeterRegistry influxMeterRegistry(InfluxConfig influxConfig) {
        return new InfluxMeterRegistry(influxConfig, Clock.SYSTEM);
    }
    
    @Bean
    public InfluxConfig influxConfig(@Value("${management.metrics.export.influx.uri}") String uri,
                                   @Value("${management.metrics.export.influx.db}") String database) {
        return new InfluxConfig() {
            @Override
            public String uri() {
                return uri;
            }
            
            @Override
            public String db() {
                return database;
            }
            
            @Override
            public String get(String key) {
                return null;
            }
        };
    }
}

// 7. Custom Meter Binder
@Component
public class CustomMeterBinder implements MeterBinder {
    
    private final ApplicationContext applicationContext;
    
    public CustomMeterBinder(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }
    
    @Override
    public void bindTo(MeterRegistry registry) {
        // JVM metrics
        new JvmMemoryMetrics().bindTo(registry);
        new JvmGcMetrics().bindTo(registry);
        new JvmThreadMetrics().bindTo(registry);
        new ProcessorMetrics().bindTo(registry);
        
        // Application-specific metrics
        Gauge.builder("application.beans.count")
            .description("Number of Spring beans")
            .register(registry, applicationContext, ctx -> ctx.getBeanDefinitionCount());
        
        // Database connection pool metrics (if using HikariCP)
        try {
            DataSource dataSource = applicationContext.getBean(DataSource.class);
            if (dataSource instanceof HikariDataSource) {
                new HikariCPMetrics((HikariDataSource) dataSource).bindTo(registry);
            }
        } catch (Exception e) {
            // DataSource not available or not HikariCP
        }
        
        // Cache metrics (if using Caffeine)
        try {
            CacheManager cacheManager = applicationContext.getBean(CacheManager.class);
            if (cacheManager instanceof CaffeineCacheManager) {
                CaffeineCacheManager caffeineCacheManager = (CaffeineCacheManager) cacheManager;
                caffeineCacheManager.getCacheNames().forEach(cacheName -> {
                    Cache cache = caffeineCacheManager.getCache(cacheName);
                    if (cache instanceof CaffeineCache) {
                        CaffeineCache caffeineCache = (CaffeineCache) cache;
                        CaffeineCacheMetrics.monitor(registry, caffeineCache.getNativeCache(), cacheName);
                    }
                });
            }
        } catch (Exception e) {
            // Cache manager not available
        }
    }
}
```

### Metrics Export Formats:

| Format | Use Case | Endpoint | Description |
|--------|----------|----------|-------------|
| **Prometheus** | Kubernetes, Grafana | `/actuator/prometheus` | Pull-based metrics |
| **InfluxDB** | Time-series analysis | Push to InfluxDB | High-performance time-series |
| **CloudWatch** | AWS monitoring | Push to CloudWatch | AWS native monitoring |
| **StatsD** | Real-time metrics | Push to StatsD | Network-based metrics |
| **JMX** | Java monitoring | JMX beans | JVM-based monitoring |

### Follow-up Questions:
- How do you implement custom metrics for business KPIs?
- What are the performance implications of extensive metrics collection?
- How do you set up alerting based on custom metrics?

---

## 8.5 Application Information Endpoints

### Question:
**How do you configure and customize the info endpoint in Spring Boot Actuator? What types of information should you expose and how do you secure sensitive information?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

The info endpoint provides arbitrary application information that can be useful for monitoring, debugging, and operational purposes. You can customize it to include build information, Git details, environment data, and custom application metadata.

### Code Example:

```java
// 1. Custom Info Contributors
@Component
public class CustomInfoContributor implements InfoContributor {
    
    private final Environment environment;
    private final ApplicationContext applicationContext;
    
    public CustomInfoContributor(Environment environment, ApplicationContext applicationContext) {
        this.environment = environment;
        this.applicationContext = applicationContext;
    }
    
    @Override
    public void contribute(Info.Builder builder) {
        // Application information
        builder.withDetail("application", Map.of(
            "name", environment.getProperty("spring.application.name", "unknown"),
            "version", getApplicationVersion(),
            "description", "Spring Boot Interview Questions Application",
            "startup-time", applicationContext.getStartupDate(),
            "uptime", getUptime()
        ));
        
        // Environment information
        builder.withDetail("environment", Map.of(
            "active-profiles", Arrays.asList(environment.getActiveProfiles()),
            "default-profiles", Arrays.asList(environment.getDefaultProfiles()),
            "java-version", System.getProperty("java.version"),
            "java-vendor", System.getProperty("java.vendor"),
            "os-name", System.getProperty("os.name"),
            "os-version", System.getProperty("os.version")
        ));
        
        // Runtime information
        Runtime runtime = Runtime.getRuntime();
        builder.withDetail("runtime", Map.of(
            "processors", runtime.availableProcessors(),
            "max-memory", formatBytes(runtime.maxMemory()),
            "total-memory", formatBytes(runtime.totalMemory()),
            "free-memory", formatBytes(runtime.freeMemory()),
            "used-memory", formatBytes(runtime.totalMemory() - runtime.freeMemory())
        ));
        
        // Database information (non-sensitive)
        try {
            DataSource dataSource = applicationContext.getBean(DataSource.class);
            if (dataSource instanceof HikariDataSource) {
                HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
                builder.withDetail("database", Map.of(
                    "type", "HikariCP",
                    "maximum-pool-size", hikariDataSource.getMaximumPoolSize(),
                    "active-connections", hikariDataSource.getHikariPoolMXBean().getActiveConnections(),
                    "idle-connections", hikariDataSource.getHikariPoolMXBean().getIdleConnections()
                ));
            }
        } catch (Exception e) {
            builder.withDetail("database", Map.of("status", "not-available"));
        }
        
        // Custom business metrics
        builder.withDetail("business", Map.of(
            "total-users", getUserCount(),
            "total-orders", getOrderCount(),
            "last-deployment", getLastDeploymentTime()
        ));
    }
    
    private String getApplicationVersion() {
        Package pkg = getClass().getPackage();
        return pkg.getImplementationVersion() != null ? 
            pkg.getImplementationVersion() : "development";
    }
    
    private String getUptime() {
        long uptimeMs = System.currentTimeMillis() - applicationContext.getStartupDate();
        long days = uptimeMs / (24 * 60 * 60 * 1000);
        long hours = (uptimeMs % (24 * 60 * 60 * 1000)) / (60 * 60 * 1000);
        long minutes = (uptimeMs % (60 * 60 * 1000)) / (60 * 1000);
        
        return String.format("%d days, %d hours, %d minutes", days, hours, minutes);
    }
    
    private String formatBytes(long bytes) {
        if (bytes >= 1024 * 1024 * 1024) {
            return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
        } else if (bytes >= 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        } else {
            return String.format("%.2f KB", bytes / 1024.0);
        }
    }
    
    private long getUserCount() {
        // Implementation to get user count from database
        return 0; // Placeholder
    }
    
    private long getOrderCount() {
        // Implementation to get order count from database
        return 0; // Placeholder
    }
    
    private String getLastDeploymentTime() {
        // Implementation to get last deployment time
        return "2024-01-01T10:00:00Z"; // Placeholder
    }
}

// 2. Build Information Contributor
@Component
public class BuildInfoContributor implements InfoContributor {
    
    @Override
    public void contribute(Info.Builder builder) {
        try {
            // Read build information from build-info.properties
            Properties buildProps = new Properties();
            buildProps.load(getClass().getResourceAsStream("/META-INF/build-info.properties"));
            
            Map<String, Object> buildInfo = new HashMap<>();
            buildProps.forEach((key, value) -> buildInfo.put(key.toString(), value));
            
            builder.withDetail("build", buildInfo);
            
        } catch (Exception e) {
            builder.withDetail("build", Map.of(
                "status", "build-info-not-available",
                "error", e.getMessage()
            ));
        }
    }
}

// 3. Git Information Contributor
@Component
public class GitInfoContributor implements InfoContributor {
    
    @Override
    public void contribute(Info.Builder builder) {
        try {
            // Read Git information from git.properties
            Properties gitProps = new Properties();
            gitProps.load(getClass().getResourceAsStream("/git.properties"));
            
            Map<String, Object> gitInfo = new HashMap<>();
            
            // Add essential Git information
            gitInfo.put("branch", gitProps.getProperty("git.branch"));
            gitInfo.put("commit-id", gitProps.getProperty("git.commit.id"));
            gitInfo.put("commit-id-abbrev", gitProps.getProperty("git.commit.id.abbrev"));
            gitInfo.put("commit-time", gitProps.getProperty("git.commit.time"));
            gitInfo.put("commit-message", gitProps.getProperty("git.commit.message.short"));
            gitInfo.put("commit-user", gitProps.getProperty("git.commit.user.name"));
            
            // Add build information
            gitInfo.put("build-time", gitProps.getProperty("git.build.time"));
            gitInfo.put("build-user", gitProps.getProperty("git.build.user.name"));
            gitInfo.put("build-version", gitProps.getProperty("git.build.version"));
            
            builder.withDetail("git", gitInfo);
            
        } catch (Exception e) {
            builder.withDetail("git", Map.of(
                "status", "git-info-not-available",
                "error", e.getMessage()
            ));
        }
    }
}

// 4. Feature Flags Information Contributor
@Component
public class FeatureFlagsInfoContributor implements InfoContributor {
    
    private final Environment environment;
    
    public FeatureFlagsInfoContributor(Environment environment) {
        this.environment = environment;
    }
    
    @Override
    public void contribute(Info.Builder builder) {
        Map<String, Object> features = new HashMap<>();
        
        // Read feature flags from configuration
        features.put("new-user-registration", 
            environment.getProperty("features.new-user-registration.enabled", Boolean.class, false));
        features.put("payment-processing", 
            environment.getProperty("features.payment-processing.enabled", Boolean.class, true));
        features.put("email-notifications", 
            environment.getProperty("features.email-notifications.enabled", Boolean.class, true));
        features.put("advanced-analytics", 
            environment.getProperty("features.advanced-analytics.enabled", Boolean.class, false));
        features.put("beta-features", 
            environment.getProperty("features.beta-features.enabled", Boolean.class, false));
        
        builder.withDetail("features", features);
    }
}

// 5. Dependencies Information Contributor
@Component
public class DependenciesInfoContributor implements InfoContributor {
    
    private final ApplicationContext applicationContext;
    
    public DependenciesInfoContributor(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }
    
    @Override
    public void contribute(Info.Builder builder) {
        Map<String, Object> dependencies = new HashMap<>();
        
        // Database dependency
        try {
            DataSource dataSource = applicationContext.getBean(DataSource.class);
            dependencies.put("database", Map.of(
                "status", "available",
                "type", dataSource.getClass().getSimpleName()
            ));
        } catch (Exception e) {
            dependencies.put("database", Map.of("status", "not-available"));
        }
        
        // Redis dependency
        try {
            RedisTemplate<?, ?> redisTemplate = applicationContext.getBean(RedisTemplate.class);
            dependencies.put("redis", Map.of(
                "status", "available",
                "type", "RedisTemplate"
            ));
        } catch (Exception e) {
            dependencies.put("redis", Map.of("status", "not-available"));
        }
        
        // Message queue dependency
        try {
            RabbitTemplate rabbitTemplate = applicationContext.getBean(RabbitTemplate.class);
            dependencies.put("rabbitmq", Map.of(
                "status", "available",
                "type", "RabbitTemplate"
            ));
        } catch (Exception e) {
            dependencies.put("rabbitmq", Map.of("status", "not-available"));
        }
        
        builder.withDetail("dependencies", dependencies);
    }
}

// 6. Security-Aware Info Contributor
@Component
public class SecurityAwareInfoContributor implements InfoContributor {
    
    private final Environment environment;
    
    public SecurityAwareInfoContributor(Environment environment) {
        this.environment = environment;
    }
    
    @Override
    public void contribute(Info.Builder builder) {
        // Only expose information based on active profiles
        Set<String> activeProfiles = Set.of(environment.getActiveProfiles());
        
        if (activeProfiles.contains("development") || activeProfiles.contains("test")) {
            // Expose detailed information in dev/test environments
            builder.withDetail("debug", Map.of(
                "detailed-logging", true,
                "debug-endpoints", true,
                "test-data-available", true
            ));
        } else {
            // Limited information in production
            builder.withDetail("debug", Map.of(
                "detailed-logging", false,
                "debug-endpoints", false,
                "test-data-available", false
            ));
        }
        
        // Security configuration (non-sensitive)
        builder.withDetail("security", Map.of(
            "authentication-enabled", true,
            "authorization-enabled", true,
            "ssl-enabled", environment.getProperty("server.ssl.enabled", Boolean.class, false),
            "csrf-protection", environment.getProperty("security.csrf.enabled", Boolean.class, true)
        ));
    }
}

// 7. Info Endpoint Controller
@RestController
@RequestMapping("/api/info")
public class InfoController {
    
    private final List<InfoContributor> infoContributors;
    
    public InfoController(List<InfoContributor> infoContributors) {
        this.infoContributors = infoContributors;
    }
    
    @GetMapping
    public ResponseEntity<Map<String, Object>> getApplicationInfo() {
        Info.Builder builder = new Info.Builder();
        
        // Collect information from all contributors
        infoContributors.forEach(contributor -> contributor.contribute(builder));
        
        Info info = builder.build();
        return ResponseEntity.ok(info.getDetails());
    }
    
    @GetMapping("/health-summary")
    public ResponseEntity<Map<String, Object>> getHealthSummary() {
        Map<String, Object> summary = new HashMap<>();
        
        // Basic health information
        summary.put("status", "UP");
        summary.put("timestamp", Instant.now());
        summary.put("version", getClass().getPackage().getImplementationVersion());
        
        // Component status
        Map<String, String> components = new HashMap<>();
        components.put("database", "UP");
        components.put("redis", "UP");
        components.put("external-api", "UP");
        summary.put("components", components);
        
        return ResponseEntity.ok(summary);
    }
}
```

### Information Security Best Practices:

| Information Type | Exposure Level | Security Consideration |
|------------------|----------------|------------------------|
| **Build Info** | Public | Safe to expose |
| **Git Commit** | Public | Safe to expose |
| **Environment** | Restricted | Filter sensitive properties |
| **Dependencies** | Restricted | Version info only |
| **Database** | Restricted | Connection pool stats only |
| **Secrets** | Never | Never expose passwords/keys |

### Follow-up Questions:
- How do you filter sensitive information from the info endpoint?
- What build information should be included for troubleshooting?
- How do you implement environment-specific info contributors?

---

*Chapter 8 provides comprehensive coverage of Spring Boot Actuator and monitoring capabilities, essential for production application management and observability.*