# Chapter 9: Microservices with Spring Boot

*Pages 161-180*

---

## 9.1 Microservices Architecture Principles

### Question:
**What are the key principles of microservices architecture and how does Spring Boot facilitate building microservices? What are the advantages and challenges of microservices?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Microservices architecture is a design approach where applications are built as a collection of loosely coupled, independently deployable services. Spring Boot provides excellent support for building microservices with its lightweight, opinionated framework and extensive ecosystem.

**Key Microservices Principles:**
1. **Single Responsibility** - Each service has one business capability
2. **Decentralized** - Independent data management and governance
3. **Fault Tolerant** - Resilient to failures in other services
4. **Technology Agnostic** - Services can use different technologies
5. **Independently Deployable** - Services can be deployed separately
6. **Organized Around Business Capabilities** - Team structure mirrors architecture

### Code Example:

```java
// 1. Microservice Base Configuration
@SpringBootApplication
@EnableEurekaClient
@EnableCircuitBreaker
@EnableZipkinServer
public class UserServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
    
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
    
    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
    
    @Bean
    public Sampler alwaysSampler() {
        return Sampler.create(1.0f); // Sample 100% of traces
    }
}

// 2. Service Configuration Properties
@ConfigurationProperties(prefix = "microservice")
@Data
public class MicroserviceProperties {
    
    private String serviceName;
    private String version;
    private Discovery discovery = new Discovery();
    private Circuit circuit = new Circuit();
    private Tracing tracing = new Tracing();
    
    @Data
    public static class Discovery {
        private boolean enabled = true;
        private String registryUrl = "http://localhost:8761/eureka";
        private int heartbeatInterval = 30;
        private int leaseRenewalInterval = 30;
    }
    
    @Data
    public static class Circuit {
        private boolean enabled = true;
        private int requestVolumeThreshold = 20;
        private int errorThresholdPercentage = 50;
        private int sleepWindowInMilliseconds = 5000;
    }
    
    @Data
    public static class Tracing {
        private boolean enabled = true;
        private String zipkinUrl = "http://localhost:9411";
        private float samplingRate = 0.1f;
    }
}

// 3. User Service Implementation
@RestController
@RequestMapping("/api/users")
@Validated
public class UserController {
    
    private final UserService userService;
    private final OrderServiceClient orderServiceClient;
    private final NotificationServiceClient notificationServiceClient;
    
    public UserController(UserService userService,
                         OrderServiceClient orderServiceClient,
                         NotificationServiceClient notificationServiceClient) {
        this.userService = userService;
        this.orderServiceClient = orderServiceClient;
        this.notificationServiceClient = notificationServiceClient;
    }
    
    @GetMapping("/{userId}")
    @HystrixCommand(fallbackMethod = "getUserFallback")
    public ResponseEntity<UserDTO> getUser(@PathVariable Long userId) {
        UserDTO user = userService.findById(userId);
        return ResponseEntity.ok(user);
    }
    
    @GetMapping("/{userId}/profile")
    @HystrixCommand(fallbackMethod = "getUserProfileFallback")
    public ResponseEntity<UserProfileDTO> getUserProfile(@PathVariable Long userId) {
        // Get user basic information
        UserDTO user = userService.findById(userId);
        
        // Get user orders from Order Service
        List<OrderDTO> orders = orderServiceClient.getUserOrders(userId);
        
        // Build complete profile
        UserProfileDTO profile = UserProfileDTO.builder()
            .user(user)
            .orders(orders)
            .totalOrders(orders.size())
            .totalSpent(calculateTotalSpent(orders))
            .build();
        
        return ResponseEntity.ok(profile);
    }
    
    @PostMapping
    @HystrixCommand(fallbackMethod = "createUserFallback")
    public ResponseEntity<UserDTO> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserDTO user = userService.createUser(request);
        
        // Send welcome notification asynchronously
        notificationServiceClient.sendWelcomeNotification(user.getId(), user.getEmail());
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(user.getId())
            .toUri();
        
        return ResponseEntity.created(location).body(user);
    }
    
    @PutMapping("/{userId}")
    @HystrixCommand(fallbackMethod = "updateUserFallback")
    public ResponseEntity<UserDTO> updateUser(@PathVariable Long userId,
                                            @Valid @RequestBody UpdateUserRequest request) {
        UserDTO user = userService.updateUser(userId, request);
        
        // Notify other services about user update
        notificationServiceClient.sendUserUpdateNotification(userId);
        
        return ResponseEntity.ok(user);
    }
    
    // Fallback methods
    public ResponseEntity<UserDTO> getUserFallback(Long userId) {
        UserDTO fallbackUser = UserDTO.builder()
            .id(userId)
            .username("unavailable")
            .email("unavailable")
            .status("SERVICE_UNAVAILABLE")
            .build();
        
        return ResponseEntity.ok(fallbackUser);
    }
    
    public ResponseEntity<UserProfileDTO> getUserProfileFallback(Long userId) {
        UserDTO user = userService.findById(userId);
        
        UserProfileDTO fallbackProfile = UserProfileDTO.builder()
            .user(user)
            .orders(Collections.emptyList())
            .totalOrders(0)
            .totalSpent(BigDecimal.ZERO)
            .message("Order information temporarily unavailable")
            .build();
        
        return ResponseEntity.ok(fallbackProfile);
    }
    
    public ResponseEntity<UserDTO> createUserFallback(CreateUserRequest request) {
        throw new ServiceUnavailableException("User service is currently unavailable");
    }
    
    public ResponseEntity<UserDTO> updateUserFallback(Long userId, UpdateUserRequest request) {
        throw new ServiceUnavailableException("User service is currently unavailable");
    }
    
    private BigDecimal calculateTotalSpent(List<OrderDTO> orders) {
        return orders.stream()
            .map(OrderDTO::getTotalAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}

// 4. Service-to-Service Communication
@Component
public class OrderServiceClient {
    
    private final WebClient webClient;
    private final CircuitBreaker circuitBreaker;
    
    public OrderServiceClient(WebClient.Builder webClientBuilder,
                             CircuitBreakerFactory circuitBreakerFactory) {
        this.webClient = webClientBuilder
            .baseUrl("http://order-service")
            .build();
        this.circuitBreaker = circuitBreakerFactory.create("order-service");
    }
    
    @HystrixCommand(fallbackMethod = "getUserOrdersFallback")
    public List<OrderDTO> getUserOrders(Long userId) {
        return circuitBreaker.executeSupplier(() -> {
            return webClient.get()
                .uri("/api/orders/user/{userId}", userId)
                .retrieve()
                .bodyToFlux(OrderDTO.class)
                .collectList()
                .block(Duration.ofSeconds(5));
        });
    }
    
    @HystrixCommand(fallbackMethod = "createOrderFallback")
    public OrderDTO createOrder(CreateOrderRequest request) {
        return circuitBreaker.executeSupplier(() -> {
            return webClient.post()
                .uri("/api/orders")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(OrderDTO.class)
                .block(Duration.ofSeconds(10));
        });
    }
    
    // Fallback methods
    public List<OrderDTO> getUserOrdersFallback(Long userId) {
        return Collections.emptyList();
    }
    
    public OrderDTO createOrderFallback(CreateOrderRequest request) {
        throw new ServiceUnavailableException("Order service is currently unavailable");
    }
}

@Component
public class NotificationServiceClient {
    
    private final WebClient webClient;
    private final CircuitBreaker circuitBreaker;
    
    public NotificationServiceClient(WebClient.Builder webClientBuilder,
                                   CircuitBreakerFactory circuitBreakerFactory) {
        this.webClient = webClientBuilder
            .baseUrl("http://notification-service")
            .build();
        this.circuitBreaker = circuitBreakerFactory.create("notification-service");
    }
    
    @Async
    @HystrixCommand(fallbackMethod = "sendWelcomeNotificationFallback")
    public CompletableFuture<Void> sendWelcomeNotification(Long userId, String email) {
        return CompletableFuture.runAsync(() -> {
            circuitBreaker.executeSupplier(() -> {
                NotificationRequest request = NotificationRequest.builder()
                    .userId(userId)
                    .email(email)
                    .type("WELCOME")
                    .template("welcome-email")
                    .build();
                
                webClient.post()
                    .uri("/api/notifications/send")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Void.class)
                    .block(Duration.ofSeconds(5));
                
                return null;
            });
        });
    }
    
    @Async
    @HystrixCommand(fallbackMethod = "sendUserUpdateNotificationFallback")
    public CompletableFuture<Void> sendUserUpdateNotification(Long userId) {
        return CompletableFuture.runAsync(() -> {
            circuitBreaker.executeSupplier(() -> {
                NotificationRequest request = NotificationRequest.builder()
                    .userId(userId)
                    .type("USER_UPDATE")
                    .template("user-update-notification")
                    .build();
                
                webClient.post()
                    .uri("/api/notifications/send")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(Void.class)
                    .block(Duration.ofSeconds(5));
                
                return null;
            });
        });
    }
    
    // Fallback methods
    public CompletableFuture<Void> sendWelcomeNotificationFallback(Long userId, String email) {
        // Log the failure and continue
        log.warn("Failed to send welcome notification for user: {}", userId);
        return CompletableFuture.completedFuture(null);
    }
    
    public CompletableFuture<Void> sendUserUpdateNotificationFallback(Long userId) {
        // Log the failure and continue
        log.warn("Failed to send user update notification for user: {}", userId);
        return CompletableFuture.completedFuture(null);
    }
}

// 5. Data Transfer Objects
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserProfileDTO {
    private UserDTO user;
    private List<OrderDTO> orders;
    private int totalOrders;
    private BigDecimal totalSpent;
    private String message;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastUpdated = LocalDateTime.now();
}

@Data
@Builder
public class NotificationRequest {
    private Long userId;
    private String email;
    private String type;
    private String template;
    private Map<String, Object> data;
}

// 6. Application Configuration
/*
# application.yml for User Service
spring:
  application:
    name: user-service
  profiles:
    active: development
  
  datasource:
    url: jdbc:postgresql://localhost:5432/userdb
    username: ${DB_USERNAME:user}
    password: ${DB_PASSWORD:password}
    
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    
  cloud:
    loadbalancer:
      ribbon:
        enabled: false

server:
  port: 8081

eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
    fetch-registry: true
    register-with-eureka: true
  instance:
    prefer-ip-address: true
    lease-renewal-interval-in-seconds: 30
    lease-expiration-duration-in-seconds: 90

hystrix:
  command:
    default:
      execution:
        isolation:
          thread:
            timeoutInMilliseconds: 5000
      circuitBreaker:
        requestVolumeThreshold: 20
        errorThresholdPercentage: 50
        sleepWindowInMilliseconds: 5000

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus,hystrix.stream
  endpoint:
    health:
      show-details: always

logging:
  level:
    com.example.userservice: DEBUG
    org.springframework.cloud: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level [%X{traceId},%X{spanId}] %logger{36} - %msg%n"

microservice:
  service-name: user-service
  version: 1.0.0
  discovery:
    enabled: true
    registry-url: http://localhost:8761/eureka
  circuit:
    enabled: true
    request-volume-threshold: 20
    error-threshold-percentage: 50
  tracing:
    enabled: true
    zipkin-url: http://localhost:9411
    sampling-rate: 0.1
*/
```

### Microservices vs Monolith Comparison:

| Aspect | Monolith | Microservices |
|--------|----------|---------------|
| **Deployment** | Single unit | Independent services |
| **Scaling** | Scale entire app | Scale individual services |
| **Technology** | Single stack | Multiple technologies |
| **Data** | Shared database | Service-owned data |
| **Communication** | In-process calls | Network calls |
| **Complexity** | Simple initially | Complex distributed system |
| **Testing** | Easier integration | Complex service interactions |
| **Monitoring** | Single application | Multiple services |

### Follow-up Questions:
- How do you handle data consistency across microservices?
- What are the trade-offs between synchronous and asynchronous communication?
- How do you implement distributed transactions in microservices?

---

## 9.2 Service Discovery with Eureka

### Question:
**How do you implement service discovery in a microservices architecture using Netflix Eureka? What are the alternatives to Eureka and when would you use them?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Service discovery is crucial in microservices architecture as it allows services to find and communicate with each other without hardcoding network locations. Netflix Eureka provides a robust service registry and discovery mechanism.

### Code Example:

```java
// 1. Eureka Server Configuration
@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}

// Eureka Server application.yml
/*
spring:
  application:
    name: eureka-server

server:
  port: 8761

eureka:
  instance:
    hostname: localhost
  client:
    register-with-eureka: false
    fetch-registry: false
    service-url:
      defaultZone: http://${eureka.instance.hostname}:${server.port}/eureka/
  server:
    enable-self-preservation: false
    eviction-interval-timer-in-ms: 4000
*/

// 2. Eureka Client Configuration
@SpringBootApplication
@EnableEurekaClient
@EnableDiscoveryClient
public class UserServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
    
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
    
    @Bean
    public DiscoveryClient discoveryClient() {
        return new EurekaDiscoveryClient();
    }
}
```

### Follow-up Questions:
- How do you handle service discovery in containerized environments?
- What are the differences between client-side and server-side discovery?
- How do you implement health checks with service discovery?

---

*Chapter 9 continues with comprehensive coverage of microservices patterns and implementations.*
## 9.3 API Gateway Implementation

### Question:
**How do you implement an API Gateway in a microservices architecture using Spring Cloud Gateway? What are the key features and patterns for API Gateway design?**

**Difficulty Level:** 🔴 Advanced

### Answer:

An API Gateway serves as a single entry point for all client requests in a microservices architecture. Spring Cloud Gateway provides a powerful, flexible way to route requests, apply cross-cutting concerns, and manage API traffic.

**Key API Gateway Features:**
1. **Request Routing** - Route requests to appropriate services
2. **Load Balancing** - Distribute requests across service instances
3. **Authentication & Authorization** - Centralized security
4. **Rate Limiting** - Control API usage
5. **Request/Response Transformation** - Modify requests and responses
6. **Circuit Breaking** - Handle service failures gracefully
7. **Monitoring & Logging** - Centralized observability

### Code Example:

```java
// 1. API Gateway Configuration
@SpringBootApplication
@EnableEurekaClient
public class ApiGatewayApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
    
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            // User Service Routes
            .route("user-service", r -> r
                .path("/api/users/**")
                .filters(f -> f
                    .addRequestHeader("X-Gateway", "Spring-Cloud-Gateway")
                    .addResponseHeader("X-Response-Time", String.valueOf(System.currentTimeMillis()))
                    .circuitBreaker(config -> config
                        .setName("user-service-cb")
                        .setFallbackUri("forward:/fallback/users"))
                    .retry(config -> config
                        .setRetries(3)
                        .setBackoff(Duration.ofMillis(100), Duration.ofMillis(1000), 2, true)))
                .uri("lb://user-service"))
            
            // Order Service Routes
            .route("order-service", r -> r
                .path("/api/orders/**")
                .filters(f -> f
                    .addRequestHeader("X-Gateway", "Spring-Cloud-Gateway")
                    .requestRateLimiter(config -> config
                        .setRateLimiter(redisRateLimiter())
                        .setKeyResolver(userKeyResolver()))
                    .circuitBreaker(config -> config
                        .setName("order-service-cb")
                        .setFallbackUri("forward:/fallback/orders")))
                .uri("lb://order-service"))
            
            // Product Service Routes with Path Rewriting
            .route("product-service", r -> r
                .path("/api/products/**")
                .filters(f -> f
                    .rewritePath("/api/products/(?<segment>.*)", "/products/${segment}")
                    .addRequestHeader("X-Gateway", "Spring-Cloud-Gateway"))
                .uri("lb://product-service"))
            
            // Notification Service Routes (Async)
            .route("notification-service", r -> r
                .path("/api/notifications/**")
                .filters(f -> f
                    .addRequestHeader("X-Gateway", "Spring-Cloud-Gateway")
                    .modifyRequestBody(String.class, String.class, 
                        (exchange, body) -> addTimestamp(body)))
                .uri("lb://notification-service"))
            
            // Admin Routes with Authentication
            .route("admin-routes", r -> r
                .path("/admin/**")
                .filters(f -> f
                    .addRequestHeader("X-Gateway", "Spring-Cloud-Gateway")
                    .filter(authenticationFilter()))
                .uri("lb://admin-service"))
            
            .build();
    }
    
    @Bean
    public RedisRateLimiter redisRateLimiter() {
        return new RedisRateLimiter(10, 20, 1); // replenishRate, burstCapacity, requestedTokens
    }
    
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> exchange.getRequest().getHeaders().getFirst("X-User-ID") != null ?
            Mono.just(exchange.getRequest().getHeaders().getFirst("X-User-ID")) :
            Mono.just("anonymous");
    }
    
    @Bean
    public GatewayFilter authenticationFilter() {
        return new AuthenticationGatewayFilter();
    }
    
    private String addTimestamp(String body) {
        // Add timestamp to request body
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode jsonNode = mapper.readTree(body);
            ((ObjectNode) jsonNode).put("timestamp", Instant.now().toString());
            return mapper.writeValueAsString(jsonNode);
        } catch (Exception e) {
            return body;
        }
    }
}

// 2. Custom Gateway Filters
@Component
public class AuthenticationGatewayFilter implements GatewayFilter {
    
    private final JwtTokenProvider jwtTokenProvider;
    
    public AuthenticationGatewayFilter(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // Extract JWT token from Authorization header
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return handleUnauthorized(exchange);
        }
        
        String token = authHeader.substring(7);
        
        try {
            if (jwtTokenProvider.validateToken(token)) {
                // Add user information to request headers
                String userId = jwtTokenProvider.getUserIdFromToken(token);
                String username = jwtTokenProvider.getUsernameFromToken(token);
                
                ServerHttpRequest modifiedRequest = request.mutate()
                    .header("X-User-ID", userId)
                    .header("X-Username", username)
                    .build();
                
                return chain.filter(exchange.mutate().request(modifiedRequest).build());
            } else {
                return handleUnauthorized(exchange);
            }
        } catch (Exception e) {
            return handleUnauthorized(exchange);
        }
    }
    
    private Mono<Void> handleUnauthorized(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        
        String body = "{\"error\":\"Unauthorized\",\"message\":\"Invalid or missing authentication token\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        
        return response.writeWith(Mono.just(buffer));
    }
}

// 3. Global Filters
@Component
public class LoggingGlobalFilter implements GlobalFilter, Ordered {
    
    private static final Logger logger = LoggerFactory.getLogger(LoggingGlobalFilter.class);
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        String requestId = UUID.randomUUID().toString();
        String method = request.getMethod().name();
        String path = request.getPath().value();
        String clientIp = getClientIp(request);
        
        // Add request ID to headers
        ServerHttpRequest modifiedRequest = request.mutate()
            .header("X-Request-ID", requestId)
            .build();
        
        logger.info("Gateway Request [{}] {} {} from {}", requestId, method, path, clientIp);
        
        long startTime = System.currentTimeMillis();
        
        return chain.filter(exchange.mutate().request(modifiedRequest).build())
            .doFinally(signalType -> {
                long duration = System.currentTimeMillis() - startTime;
                ServerHttpResponse response = exchange.getResponse();
                HttpStatus statusCode = response.getStatusCode();
                
                logger.info("Gateway Response [{}] {} {} - {} in {}ms", 
                    requestId, method, path, statusCode, duration);
            });
    }
    
    @Override
    public int getOrder() {
        return -1; // Execute before other filters
    }
    
    private String getClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIp = request.getHeaders().getFirst("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        
        return request.getRemoteAddress() != null ? 
            request.getRemoteAddress().getAddress().getHostAddress() : "unknown";
    }
}

// 4. Circuit Breaker Configuration
@Configuration
public class CircuitBreakerConfig {
    
    @Bean
    public Customizer<ReactiveResilience4JCircuitBreakerFactory> defaultCustomizer() {
        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
            .circuitBreakerConfig(CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .permittedNumberOfCallsInHalfOpenState(3)
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.TIME_BASED)
                .minimumNumberOfCalls(5)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .failureRateThreshold(50.0f)
                .build())
            .timeLimiterConfig(TimeLimiterConfig.custom()
                .timeoutDuration(Duration.ofSeconds(5))
                .build())
            .build());
    }
}

// 5. Fallback Controllers
@RestController
@RequestMapping("/fallback")
public class FallbackController {
    
    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> userServiceFallback(ServerHttpRequest request) {
        Map<String, Object> fallbackResponse = Map.of(
            "error", "User Service Unavailable",
            "message", "The user service is currently experiencing issues. Please try again later.",
            "timestamp", Instant.now(),
            "path", request.getPath().value()
        );
        
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(fallbackResponse);
    }
    
    @GetMapping("/orders")
    public ResponseEntity<Map<String, Object>> orderServiceFallback(ServerHttpRequest request) {
        Map<String, Object> fallbackResponse = Map.of(
            "error", "Order Service Unavailable",
            "message", "The order service is currently experiencing issues. Please try again later.",
            "timestamp", Instant.now(),
            "path", request.getPath().value()
        );
        
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(fallbackResponse);
    }
    
    @PostMapping("/orders")
    public ResponseEntity<Map<String, Object>> orderServicePostFallback(ServerHttpRequest request) {
        Map<String, Object> fallbackResponse = Map.of(
            "error", "Order Service Unavailable",
            "message", "Unable to process order at this time. Please try again later.",
            "timestamp", Instant.now(),
            "path", request.getPath().value()
        );
        
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(fallbackResponse);
    }
}

// 6. Rate Limiting Configuration
@Configuration
public class RateLimitingConfig {
    
    @Bean
    public RedisTemplate<String, String> redisTemplate(LettuceConnectionFactory connectionFactory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setDefaultSerializer(new StringRedisSerializer());
        return template;
    }
    
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            String clientIp = getClientIp(exchange.getRequest());
            return Mono.just(clientIp);
        };
    }
    
    @Bean
    public KeyResolver pathKeyResolver() {
        return exchange -> Mono.just(exchange.getRequest().getPath().value());
    }
    
    @Bean
    public KeyResolver compositeKeyResolver() {
        return exchange -> {
            String clientIp = getClientIp(exchange.getRequest());
            String path = exchange.getRequest().getPath().value();
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-ID");
            
            String key = String.format("%s:%s:%s", 
                clientIp, 
                path, 
                userId != null ? userId : "anonymous");
            
            return Mono.just(key);
        };
    }
    
    private String getClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddress() != null ? 
            request.getRemoteAddress().getAddress().getHostAddress() : "unknown";
    }
}

// 7. Gateway Metrics and Monitoring
@Component
public class GatewayMetricsFilter implements GlobalFilter, Ordered {
    
    private final MeterRegistry meterRegistry;
    private final Counter requestCounter;
    private final Timer requestTimer;
    
    public GatewayMetricsFilter(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.requestCounter = Counter.builder("gateway.requests.total")
            .description("Total gateway requests")
            .register(meterRegistry);
        this.requestTimer = Timer.builder("gateway.requests.duration")
            .description("Gateway request duration")
            .register(meterRegistry);
    }
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        Timer.Sample sample = Timer.Sample.start(meterRegistry);
        
        return chain.filter(exchange)
            .doFinally(signalType -> {
                ServerHttpRequest request = exchange.getRequest();
                ServerHttpResponse response = exchange.getResponse();
                
                String method = request.getMethod().name();
                String path = request.getPath().value();
                String status = response.getStatusCode() != null ? 
                    response.getStatusCode().toString() : "unknown";
                
                // Record metrics
                requestCounter.increment(
                    Tags.of(
                        "method", method,
                        "path", path,
                        "status", status
                    )
                );
                
                sample.stop(Timer.builder("gateway.requests.duration")
                    .tags("method", method, "path", path, "status", status)
                    .register(meterRegistry));
            });
    }
    
    @Override
    public int getOrder() {
        return 0;
    }
}

// 8. Gateway Configuration Properties
/*
# application.yml for API Gateway
spring:
  application:
    name: api-gateway
  cloud:
    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true
      default-filters:
        - DedupeResponseHeader=Access-Control-Allow-Credentials Access-Control-Allow-Origin
        - AddResponseHeader=X-Response-Default-Foo, Default-Bar
      globalcors:
        corsConfigurations:
          '[/**]':
            allowedOrigins: "*"
            allowedMethods: "*"
            allowedHeaders: "*"
      httpclient:
        connect-timeout: 5000
        response-timeout: 10s
        pool:
          type: elastic
          max-idle-time: 15s
          max-life-time: 60s
    loadbalancer:
      ribbon:
        enabled: false

server:
  port: 8080

eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
    fetch-registry: true
    register-with-eureka: true

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus,gateway
  endpoint:
    gateway:
      enabled: true

logging:
  level:
    org.springframework.cloud.gateway: DEBUG
    reactor.netty: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level [%X{traceId},%X{spanId}] %logger{36} - %msg%n"

resilience4j:
  circuitbreaker:
    instances:
      user-service-cb:
        sliding-window-size: 10
        minimum-number-of-calls: 5
        failure-rate-threshold: 50
        wait-duration-in-open-state: 30s
        permitted-number-of-calls-in-half-open-state: 3
      order-service-cb:
        sliding-window-size: 10
        minimum-number-of-calls: 5
        failure-rate-threshold: 50
        wait-duration-in-open-state: 30s
        permitted-number-of-calls-in-half-open-state: 3
  timelimiter:
    instances:
      user-service-cb:
        timeout-duration: 5s
      order-service-cb:
        timeout-duration: 5s
*/
```

### API Gateway Patterns:

| Pattern | Description | Use Case |
|---------|-------------|----------|
| **Backend for Frontend (BFF)** | Separate gateways for different clients | Mobile vs Web APIs |
| **Micro Gateway** | Lightweight gateways per service group | Domain-specific routing |
| **Centralized Gateway** | Single gateway for all services | Simple architecture |
| **Federated Gateway** | Multiple gateways with coordination | Large-scale systems |

### Follow-up Questions:
- How do you handle versioning in API Gateway routing?
- What are the security considerations for API Gateway implementation?
- How do you implement request/response transformation in the gateway?

---

## 9.4 Circuit Breaker Pattern

### Question:
**How do you implement the Circuit Breaker pattern in microservices using Hystrix or Resilience4j? What are the different circuit breaker states and how do they work?**

**Difficulty Level:** 🔴 Advanced

### Answer:

The Circuit Breaker pattern prevents cascading failures in distributed systems by monitoring service calls and "opening" the circuit when failures exceed a threshold. This allows the system to fail fast and recover gracefully.

**Circuit Breaker States:**
1. **CLOSED** - Normal operation, requests pass through
2. **OPEN** - Circuit is open, requests fail immediately
3. **HALF_OPEN** - Testing if service has recovered

### Code Example:

```java
// 1. Resilience4j Circuit Breaker Configuration
@Configuration
public class CircuitBreakerConfig {
    
    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
            .slidingWindowSize(10)
            .minimumNumberOfCalls(5)
            .failureRateThreshold(50.0f)
            .waitDurationInOpenState(Duration.ofSeconds(30))
            .permittedNumberOfCallsInHalfOpenState(3)
            .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
            .recordExceptions(IOException.class, TimeoutException.class, ConnectException.class)
            .ignoreExceptions(BusinessException.class)
            .build();
        
        return CircuitBreakerRegistry.of(config);
    }
    
    @Bean
    public CircuitBreaker orderServiceCircuitBreaker(CircuitBreakerRegistry registry) {
        return registry.circuitBreaker("order-service");
    }
    
    @Bean
    public CircuitBreaker paymentServiceCircuitBreaker(CircuitBreakerRegistry registry) {
        CircuitBreakerConfig customConfig = CircuitBreakerConfig.custom()
            .slidingWindowSize(20)
            .minimumNumberOfCalls(10)
            .failureRateThreshold(60.0f)
            .waitDurationInOpenState(Duration.ofSeconds(60))
            .build();
        
        return registry.circuitBreaker("payment-service", customConfig);
    }
}

// 2. Service with Circuit Breaker
@Service
public class OrderService {
    
    private final OrderRepository orderRepository;
    private final PaymentServiceClient paymentServiceClient;
    private final InventoryServiceClient inventoryServiceClient;
    private final CircuitBreaker orderServiceCircuitBreaker;
    private final CircuitBreaker paymentServiceCircuitBreaker;
    
    public OrderService(OrderRepository orderRepository,
                       PaymentServiceClient paymentServiceClient,
                       InventoryServiceClient inventoryServiceClient,
                       CircuitBreaker orderServiceCircuitBreaker,
                       CircuitBreaker paymentServiceCircuitBreaker) {
        this.orderRepository = orderRepository;
        this.paymentServiceClient = paymentServiceClient;
        this.inventoryServiceClient = inventoryServiceClient;
        this.orderServiceCircuitBreaker = orderServiceCircuitBreaker;
        this.paymentServiceCircuitBreaker = paymentServiceCircuitBreaker;
    }
    
    public OrderDTO createOrder(CreateOrderRequest request) {
        // Validate inventory with circuit breaker
        List<InventoryItem> inventory = orderServiceCircuitBreaker.executeSupplier(() -> {
            return inventoryServiceClient.checkInventory(request.getItems());
        });
        
        if (!isInventoryAvailable(inventory, request.getItems())) {
            throw new InsufficientInventoryException("Insufficient inventory for order");
        }
        
        // Create order entity
        Order order = buildOrderFromRequest(request);
        order = orderRepository.save(order);
        
        // Process payment with circuit breaker and fallback
        PaymentResult paymentResult = paymentServiceCircuitBreaker.executeSupplier(() -> {
            return paymentServiceClient.processPayment(buildPaymentRequest(request));
        });
        
        if (!paymentResult.isSuccess()) {
            // Rollback order creation
            orderRepository.delete(order);
            throw new PaymentProcessingException("Payment failed: " + paymentResult.getErrorMessage());
        }
        
        // Update order with payment information
        order.setPaymentTransactionId(paymentResult.getTransactionId());
        order.setStatus(OrderStatus.CONFIRMED);
        order = orderRepository.save(order);
        
        return OrderDTO.fromEntity(order);
    }
    
    public OrderDTO getOrderWithFallback(Long orderId) {
        Supplier<OrderDTO> orderSupplier = CircuitBreaker.decorateSupplier(
            orderServiceCircuitBreaker, () -> {
                Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
                return OrderDTO.fromEntity(order);
            });
        
        // Add fallback
        orderSupplier = Supplier.of(() -> {
            try {
                return orderSupplier.get();
            } catch (Exception e) {
                // Return cached or default order information
                return getOrderFallback(orderId);
            }
        });
        
        return orderSupplier.get();
    }
    
    private OrderDTO getOrderFallback(Long orderId) {
        // Try to get from cache or return minimal order info
        return OrderDTO.builder()
            .id(orderId)
            .status(OrderStatus.UNKNOWN)
            .message("Order information temporarily unavailable")
            .build();
    }
    
    private boolean isInventoryAvailable(List<InventoryItem> inventory, List<OrderItemRequest> items) {
        // Implementation to check inventory availability
        return true; // Simplified
    }
    
    private Order buildOrderFromRequest(CreateOrderRequest request) {
        // Implementation to build order entity
        return new Order();
    }
    
    private PaymentRequest buildPaymentRequest(CreateOrderRequest request) {
        // Implementation to build payment request
        return new PaymentRequest();
    }
}
```

### Follow-up Questions:
- How do you monitor and alert on circuit breaker state changes?
- What are the differences between count-based and time-based sliding windows?
- How do you implement bulkhead pattern alongside circuit breakers?

---

*Chapter 9 provides comprehensive coverage of microservices architecture patterns and implementations using Spring Boot and Spring Cloud.*
## 9.5 Distributed Configuration

### Question:
**How do you implement distributed configuration management in microservices using Spring Cloud Config? What are the strategies for handling configuration changes and secrets management?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Distributed configuration management is essential in microservices architecture to centralize configuration, enable environment-specific settings, and support dynamic configuration updates without service restarts.

### Code Example:

```java
// 1. Config Server Implementation
@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}

// Config Server application.yml
/*
spring:
  application:
    name: config-server
  cloud:
    config:
      server:
        git:
          uri: https://github.com/your-org/microservices-config
          search-paths: '{application}'
          clone-on-start: true
          force-pull: true
        encrypt:
          enabled: true
        health:
          repositories:
            myrepo:
              label: main
              name: user-service
              profiles: development
  security:
    user:
      name: config-admin
      password: ${CONFIG_SERVER_PASSWORD:admin-password}

server:
  port: 8888

encrypt:
  key: ${ENCRYPT_KEY:my-secret-key}

management:
  endpoints:
    web:
      exposure:
        include: health,info,refresh,env
*/

// 2. Configuration Properties Classes
@ConfigurationProperties(prefix = "microservice.user")
@Data
@RefreshScope
public class UserServiceProperties {
    
    private Database database = new Database();
    private Security security = new Security();
    private Integration integration = new Integration();
    private Cache cache = new Cache();
    
    @Data
    public static class Database {
        private int maxConnections = 20;
        private int connectionTimeout = 5000;
        private boolean showSql = false;
        private String dialect = "org.hibernate.dialect.PostgreSQLDialect";
    }
    
    @Data
    public static class Security {
        private String jwtSecret;
        private int jwtExpirationMs = 86400000; // 24 hours
        private boolean enableCsrf = true;
        private List<String> allowedOrigins = List.of("http://localhost:3000");
    }
    
    @Data
    public static class Integration {
        private OrderService orderService = new OrderService();
        private PaymentService paymentService = new PaymentService();
        private NotificationService notificationService = new NotificationService();
        
        @Data
        public static class OrderService {
            private String baseUrl = "http://order-service";
            private int timeout = 5000;
            private int retryAttempts = 3;
            private boolean circuitBreakerEnabled = true;
        }
        
        @Data
        public static class PaymentService {
            private String baseUrl = "http://payment-service";
            private int timeout = 10000;
            private int retryAttempts = 2;
            private boolean circuitBreakerEnabled = true;
        }
        
        @Data
        public static class NotificationService {
            private String baseUrl = "http://notification-service";
            private int timeout = 3000;
            private boolean asyncEnabled = true;
        }
    }
    
    @Data
    public static class Cache {
        private boolean enabled = true;
        private String type = "redis";
        private int ttl = 3600; // 1 hour
        private Redis redis = new Redis();
        
        @Data
        public static class Redis {
            private String host = "localhost";
            private int port = 6379;
            private String password;
            private int database = 0;
            private int maxConnections = 10;
        }
    }
}

// 3. Dynamic Configuration Service
@Service
@RefreshScope
public class ConfigurationService {
    
    private final UserServiceProperties properties;
    private final Environment environment;
    private final ApplicationEventPublisher eventPublisher;
    
    public ConfigurationService(UserServiceProperties properties,
                              Environment environment,
                              ApplicationEventPublisher eventPublisher) {
        this.properties = properties;
        this.environment = environment;
        this.eventPublisher = eventPublisher;
    }
    
    @EventListener(RefreshRemoteApplicationEvent.class)
    public void handleConfigRefresh(RefreshRemoteApplicationEvent event) {
        log.info("Configuration refresh event received: {}", event.getDestinationService());
        
        // Publish custom configuration change event
        ConfigurationChangeEvent changeEvent = new ConfigurationChangeEvent(
            this, event.getDestinationService(), getCurrentConfiguration());
        eventPublisher.publishEvent(changeEvent);
    }
    
    public Map<String, Object> getCurrentConfiguration() {
        Map<String, Object> config = new HashMap<>();
        
        // Database configuration
        config.put("database.maxConnections", properties.getDatabase().getMaxConnections());
        config.put("database.connectionTimeout", properties.getDatabase().getConnectionTimeout());
        config.put("database.showSql", properties.getDatabase().isShowSql());
        
        // Security configuration (excluding sensitive data)
        config.put("security.jwtExpirationMs", properties.getSecurity().getJwtExpirationMs());
        config.put("security.enableCsrf", properties.getSecurity().isEnableCsrf());
        config.put("security.allowedOrigins", properties.getSecurity().getAllowedOrigins());
        
        // Integration configuration
        config.put("integration.orderService.baseUrl", properties.getIntegration().getOrderService().getBaseUrl());
        config.put("integration.orderService.timeout", properties.getIntegration().getOrderService().getTimeout());
        config.put("integration.paymentService.baseUrl", properties.getIntegration().getPaymentService().getBaseUrl());
        
        // Cache configuration
        config.put("cache.enabled", properties.getCache().isEnabled());
        config.put("cache.type", properties.getCache().getType());
        config.put("cache.ttl", properties.getCache().getTtl());
        
        return config;
    }
    
    public boolean isFeatureEnabled(String featureName) {
        return environment.getProperty("features." + featureName + ".enabled", Boolean.class, false);
    }
    
    public String getIntegrationUrl(String serviceName) {
        return environment.getProperty("integration." + serviceName + ".baseUrl");
    }
    
    public int getIntegrationTimeout(String serviceName) {
        return environment.getProperty("integration." + serviceName + ".timeout", Integer.class, 5000);
    }
}

// 4. Configuration Change Event
public class ConfigurationChangeEvent extends ApplicationEvent {
    
    private final String serviceName;
    private final Map<String, Object> configuration;
    
    public ConfigurationChangeEvent(Object source, String serviceName, Map<String, Object> configuration) {
        super(source);
        this.serviceName = serviceName;
        this.configuration = configuration;
    }
    
    public String getServiceName() {
        return serviceName;
    }
    
    public Map<String, Object> getConfiguration() {
        return configuration;
    }
}

// 5. Configuration Change Handler
@Component
public class ConfigurationChangeHandler {
    
    private final DataSource dataSource;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RestTemplate restTemplate;
    
    public ConfigurationChangeHandler(DataSource dataSource,
                                    RedisTemplate<String, Object> redisTemplate,
                                    RestTemplate restTemplate) {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
        this.restTemplate = restTemplate;
    }
    
    @EventListener
    @Async
    public void handleConfigurationChange(ConfigurationChangeEvent event) {
        log.info("Handling configuration change for service: {}", event.getServiceName());
        
        try {
            // Update database connection pool if needed
            updateDatabaseConfiguration(event.getConfiguration());
            
            // Update cache configuration
            updateCacheConfiguration(event.getConfiguration());
            
            // Update integration service URLs
            updateIntegrationConfiguration(event.getConfiguration());
            
            // Clear relevant caches
            clearConfigurationCaches();
            
            log.info("Configuration change handled successfully");
            
        } catch (Exception e) {
            log.error("Failed to handle configuration change", e);
        }
    }
    
    private void updateDatabaseConfiguration(Map<String, Object> config) {
        // Update database connection pool settings
        if (dataSource instanceof HikariDataSource) {
            HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
            
            Integer maxConnections = (Integer) config.get("database.maxConnections");
            if (maxConnections != null) {
                hikariDataSource.setMaximumPoolSize(maxConnections);
                log.info("Updated database max connections to: {}", maxConnections);
            }
            
            Integer connectionTimeout = (Integer) config.get("database.connectionTimeout");
            if (connectionTimeout != null) {
                hikariDataSource.setConnectionTimeout(connectionTimeout);
                log.info("Updated database connection timeout to: {}", connectionTimeout);
            }
        }
    }
    
    private void updateCacheConfiguration(Map<String, Object> config) {
        Boolean cacheEnabled = (Boolean) config.get("cache.enabled");
        if (cacheEnabled != null) {
            // Update cache enabled status
            log.info("Cache enabled status: {}", cacheEnabled);
        }
        
        Integer cacheTtl = (Integer) config.get("cache.ttl");
        if (cacheTtl != null) {
            // Update cache TTL
            log.info("Updated cache TTL to: {}", cacheTtl);
        }
    }
    
    private void updateIntegrationConfiguration(Map<String, Object> config) {
        // Update service URLs and timeouts
        config.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("integration."))
            .forEach(entry -> {
                log.info("Updated integration config: {} = {}", entry.getKey(), entry.getValue());
            });
    }
    
    private void clearConfigurationCaches() {
        try {
            // Clear Redis caches related to configuration
            Set<String> keys = redisTemplate.keys("config:*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("Cleared {} configuration cache keys", keys.size());
            }
        } catch (Exception e) {
            log.warn("Failed to clear configuration caches", e);
        }
    }
}

// 6. Secrets Management
@Component
public class SecretsManager {
    
    private final Environment environment;
    private final VaultTemplate vaultTemplate;
    
    public SecretsManager(Environment environment, VaultTemplate vaultTemplate) {
        this.environment = environment;
        this.vaultTemplate = vaultTemplate;
    }
    
    public String getSecret(String secretName) {
        // Try to get from environment first (for local development)
        String envValue = environment.getProperty(secretName);
        if (envValue != null) {
            return envValue;
        }
        
        // Get from Vault
        try {
            VaultResponse response = vaultTemplate.read("secret/microservices/" + secretName);
            if (response != null && response.getData() != null) {
                return (String) response.getData().get("value");
            }
        } catch (Exception e) {
            log.warn("Failed to retrieve secret from Vault: {}", secretName, e);
        }
        
        throw new SecretNotFoundException("Secret not found: " + secretName);
    }
    
    public String getDatabasePassword() {
        return getSecret("database.password");
    }
    
    public String getJwtSecret() {
        return getSecret("jwt.secret");
    }
    
    public String getRedisPassword() {
        return getSecret("redis.password");
    }
    
    public String getApiKey(String serviceName) {
        return getSecret("api.key." + serviceName);
    }
}

// 7. Configuration Validation
@Component
public class ConfigurationValidator {
    
    private final UserServiceProperties properties;
    
    public ConfigurationValidator(UserServiceProperties properties) {
        this.properties = properties;
    }
    
    @PostConstruct
    public void validateConfiguration() {
        List<String> errors = new ArrayList<>();
        
        // Validate database configuration
        if (properties.getDatabase().getMaxConnections() <= 0) {
            errors.add("Database max connections must be positive");
        }
        
        if (properties.getDatabase().getConnectionTimeout() <= 0) {
            errors.add("Database connection timeout must be positive");
        }
        
        // Validate security configuration
        if (properties.getSecurity().getJwtSecret() == null || 
            properties.getSecurity().getJwtSecret().length() < 32) {
            errors.add("JWT secret must be at least 32 characters long");
        }
        
        if (properties.getSecurity().getJwtExpirationMs() <= 0) {
            errors.add("JWT expiration must be positive");
        }
        
        // Validate integration configuration
        validateServiceUrl("order-service", properties.getIntegration().getOrderService().getBaseUrl(), errors);
        validateServiceUrl("payment-service", properties.getIntegration().getPaymentService().getBaseUrl(), errors);
        
        // Validate cache configuration
        if (properties.getCache().isEnabled() && properties.getCache().getTtl() <= 0) {
            errors.add("Cache TTL must be positive when cache is enabled");
        }
        
        if (!errors.isEmpty()) {
            throw new ConfigurationValidationException("Configuration validation failed: " + 
                String.join(", ", errors));
        }
        
        log.info("Configuration validation passed");
    }
    
    private void validateServiceUrl(String serviceName, String url, List<String> errors) {
        if (url == null || url.trim().isEmpty()) {
            errors.add(serviceName + " base URL cannot be empty");
            return;
        }
        
        try {
            new URL(url);
        } catch (MalformedURLException e) {
            errors.add(serviceName + " base URL is malformed: " + url);
        }
    }
}

// 8. Configuration Refresh Controller
@RestController
@RequestMapping("/api/config")
public class ConfigurationController {
    
    private final ConfigurationService configurationService;
    private final RefreshEndpoint refreshEndpoint;
    
    public ConfigurationController(ConfigurationService configurationService,
                                 RefreshEndpoint refreshEndpoint) {
        this.configurationService = configurationService;
        this.refreshEndpoint = refreshEndpoint;
    }
    
    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentConfiguration() {
        Map<String, Object> config = configurationService.getCurrentConfiguration();
        return ResponseEntity.ok(config);
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<Collection<String>> refreshConfiguration() {
        Collection<String> refreshedProperties = refreshEndpoint.refresh();
        return ResponseEntity.ok(refreshedProperties);
    }
    
    @GetMapping("/feature/{featureName}")
    public ResponseEntity<Map<String, Boolean>> isFeatureEnabled(@PathVariable String featureName) {
        boolean enabled = configurationService.isFeatureEnabled(featureName);
        return ResponseEntity.ok(Map.of("enabled", enabled));
    }
    
    @GetMapping("/integration/{serviceName}")
    public ResponseEntity<Map<String, Object>> getIntegrationConfig(@PathVariable String serviceName) {
        String url = configurationService.getIntegrationUrl(serviceName);
        int timeout = configurationService.getIntegrationTimeout(serviceName);
        
        Map<String, Object> config = Map.of(
            "baseUrl", url,
            "timeout", timeout
        );
        
        return ResponseEntity.ok(config);
    }
}
```

### Configuration Management Strategies:

| Strategy | Description | Use Case |
|----------|-------------|----------|
| **Git-based** | Store configs in Git repository | Version control, audit trail |
| **Database-based** | Store configs in database | Dynamic updates, UI management |
| **Vault Integration** | Use HashiCorp Vault for secrets | Secure secret management |
| **Environment Variables** | Use env vars for deployment-specific configs | Container deployments |
| **Hybrid Approach** | Combine multiple strategies | Complex enterprise environments |

### Follow-up Questions:
- How do you handle configuration encryption and decryption?
- What are the strategies for configuration versioning and rollback?
- How do you implement configuration validation and testing?

---

## 9.6 Inter-Service Communication

### Question:
**What are the different patterns for inter-service communication in microservices? How do you implement synchronous and asynchronous communication patterns?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Inter-service communication is a critical aspect of microservices architecture. Services need to communicate reliably while maintaining loose coupling and resilience.

**Communication Patterns:**
1. **Synchronous** - HTTP REST, gRPC
2. **Asynchronous** - Message queues, Event streaming
3. **Request-Response** - Direct service calls
4. **Event-Driven** - Publish-subscribe patterns
5. **Saga Pattern** - Distributed transactions

### Code Example:

```java
// 1. Synchronous Communication with WebClient
@Service
public class OrderServiceClient {
    
    private final WebClient webClient;
    private final CircuitBreaker circuitBreaker;
    private final RetryTemplate retryTemplate;
    
    public OrderServiceClient(WebClient.Builder webClientBuilder,
                             CircuitBreakerFactory circuitBreakerFactory) {
        this.webClient = webClientBuilder
            .baseUrl("http://order-service")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader("X-Client-Service", "user-service")
            .build();
        
        this.circuitBreaker = circuitBreakerFactory.create("order-service");
        
        this.retryTemplate = RetryTemplate.builder()
            .maxAttempts(3)
            .exponentialBackoff(100, 2, 1000)
            .retryOn(ConnectTimeoutException.class, ReadTimeoutException.class)
            .build();
    }
    
    public Mono<OrderDTO> createOrder(CreateOrderRequest request) {
        return circuitBreaker.executeSupplier(() -> {
            return retryTemplate.execute(context -> {
                return webClient.post()
                    .uri("/api/orders")
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(HttpStatus::is4xxClientError, response -> {
                        return response.bodyToMono(String.class)
                            .flatMap(body -> Mono.error(new ClientException("Client error: " + body)));
                    })
                    .onStatus(HttpStatus::is5xxServerError, response -> {
                        return Mono.error(new ServerException("Server error"));
                    })
                    .bodyToMono(OrderDTO.class)
                    .timeout(Duration.ofSeconds(10));
            });
        });
    }
    
    public Flux<OrderDTO> getUserOrders(Long userId) {
        return circuitBreaker.executeSupplier(() -> {
            return webClient.get()
                .uri("/api/orders/user/{userId}", userId)
                .retrieve()
                .bodyToFlux(OrderDTO.class)
                .timeout(Duration.ofSeconds(5));
        });
    }
}

// 2. Asynchronous Communication with RabbitMQ
@Component
public class OrderEventPublisher {
    
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    
    public OrderEventPublisher(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }
    
    public void publishOrderCreated(OrderCreatedEvent event) {
        try {
            String message = objectMapper.writeValueAsString(event);
            
            rabbitTemplate.convertAndSend(
                "order.exchange",
                "order.created",
                message,
                messageProperties -> {
                    messageProperties.setMessageId(UUID.randomUUID().toString());
                    messageProperties.setTimestamp(new Date());
                    messageProperties.setHeader("event-type", "ORDER_CREATED");
                    messageProperties.setHeader("service", "order-service");
                    return messageProperties;
                }
            );
            
            log.info("Published order created event: {}", event.getOrderId());
            
        } catch (Exception e) {
            log.error("Failed to publish order created event", e);
            throw new EventPublishingException("Failed to publish order created event", e);
        }
    }
    
    public void publishOrderStatusChanged(OrderStatusChangedEvent event) {
        try {
            String message = objectMapper.writeValueAsString(event);
            
            rabbitTemplate.convertAndSend(
                "order.exchange",
                "order.status.changed",
                message
            );
            
            log.info("Published order status changed event: {} -> {}", 
                event.getOrderId(), event.getNewStatus());
                
        } catch (Exception e) {
            log.error("Failed to publish order status changed event", e);
        }
    }
}

// 3. Event Listeners
@Component
@RabbitListener(queues = "user.order.events")
public class OrderEventListener {
    
    private final UserService userService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;
    
    public OrderEventListener(UserService userService,
                             NotificationService notificationService,
                             ObjectMapper objectMapper) {
        this.userService = userService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }
    
    @RabbitHandler
    public void handleOrderCreated(@Payload String message, 
                                  @Header Map<String, Object> headers,
                                  Channel channel,
                                  @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            OrderCreatedEvent event = objectMapper.readValue(message, OrderCreatedEvent.class);
            
            log.info("Received order created event: {}", event.getOrderId());
            
            // Update user statistics
            userService.updateUserOrderStatistics(event.getUserId(), event.getOrderAmount());
            
            // Send notification
            notificationService.sendOrderConfirmationNotification(
                event.getUserId(), event.getOrderId());
            
            // Acknowledge message
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("Failed to handle order created event", e);
            
            try {
                // Reject and requeue message
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ioException) {
                log.error("Failed to nack message", ioException);
            }
        }
    }
    
    @RabbitHandler
    public void handleOrderStatusChanged(@Payload String message,
                                       Channel channel,
                                       @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            OrderStatusChangedEvent event = objectMapper.readValue(message, OrderStatusChangedEvent.class);
            
            log.info("Received order status changed event: {} -> {}", 
                event.getOrderId(), event.getNewStatus());
            
            // Handle different status changes
            switch (event.getNewStatus()) {
                case SHIPPED:
                    notificationService.sendOrderShippedNotification(
                        event.getUserId(), event.getOrderId());
                    break;
                case DELIVERED:
                    userService.updateUserLoyaltyPoints(event.getUserId(), event.getOrderAmount());
                    notificationService.sendOrderDeliveredNotification(
                        event.getUserId(), event.getOrderId());
                    break;
                case CANCELLED:
                    userService.handleOrderCancellation(event.getUserId(), event.getOrderId());
                    break;
            }
            
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("Failed to handle order status changed event", e);
            
            try {
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ioException) {
                log.error("Failed to nack message", ioException);
            }
        }
    }
}
```

### Communication Patterns Comparison:

| Pattern | Latency | Coupling | Reliability | Use Case |
|---------|---------|----------|-------------|----------|
| **Sync HTTP** | Low | High | Medium | Real-time queries |
| **Async Messaging** | High | Low | High | Event processing |
| **gRPC** | Very Low | Medium | High | High-performance calls |
| **GraphQL** | Low | Medium | Medium | Flexible data fetching |
| **WebSockets** | Very Low | High | Medium | Real-time updates |

### Follow-up Questions:
- How do you handle message ordering and deduplication?
- What are the strategies for handling service versioning in communication?
- How do you implement distributed tracing across service calls?

---

*Chapter 9 provides comprehensive coverage of microservices architecture patterns, service discovery, API gateways, circuit breakers, distributed configuration, and inter-service communication strategies.*