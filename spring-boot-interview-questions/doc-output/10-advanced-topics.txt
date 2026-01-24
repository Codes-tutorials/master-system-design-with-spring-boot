# Chapter 10: Advanced Topics & Production

*Pages 181-200*

---

## 10.1 Performance Optimization Techniques

### Question:
**What are the key performance optimization techniques for Spring Boot applications? How do you identify and resolve performance bottlenecks?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Performance optimization in Spring Boot involves multiple layers: JVM tuning, application-level optimizations, database performance, caching strategies, and infrastructure considerations. A systematic approach to performance optimization ensures scalable and efficient applications.

**Key Performance Areas:**
1. **JVM Optimization** - Memory management, garbage collection
2. **Application Layer** - Code optimization, async processing
3. **Database Layer** - Query optimization, connection pooling
4. **Caching** - Multi-level caching strategies
5. **Network** - Connection pooling, compression
6. **Infrastructure** - Load balancing, CDN usage

### Code Example:

```java
// 1. JVM and Application Configuration
@Configuration
@EnableConfigurationProperties(PerformanceProperties.class)
public class PerformanceConfig {
    
    @Bean
    public TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(50);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
    
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(Caffeine.newBuilder()
            .maximumSize(10000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .recordStats());
        return cacheManager;
    }
    
    @Bean
    public HikariDataSource dataSource(PerformanceProperties properties) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(properties.getDatabase().getUrl());
        config.setUsername(properties.getDatabase().getUsername());
        config.setPassword(properties.getDatabase().getPassword());
        
        // Connection pool optimization
        config.setMaximumPoolSize(properties.getDatabase().getMaxPoolSize());
        config.setMinimumIdle(properties.getDatabase().getMinIdle());
        config.setConnectionTimeout(properties.getDatabase().getConnectionTimeout());
        config.setIdleTimeout(properties.getDatabase().getIdleTimeout());
        config.setMaxLifetime(properties.getDatabase().getMaxLifetime());
        config.setLeakDetectionThreshold(properties.getDatabase().getLeakDetectionThreshold());
        
        // Performance settings
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("useLocalSessionState", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");
        config.addDataSourceProperty("cacheResultSetMetadata", "true");
        config.addDataSourceProperty("cacheServerConfiguration", "true");
        config.addDataSourceProperty("elideSetAutoCommits", "true");
        config.addDataSourceProperty("maintainTimeStats", "false");
        
        return new HikariDataSource(config);
    }
    
    @Bean
    public RedisTemplate<String, Object> redisTemplate(LettuceConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        
        // Use efficient serializers
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        
        template.setDefaultSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        
        return template;
    }
}

// 2. Performance Properties
@ConfigurationProperties(prefix = "performance")
@Data
public class PerformanceProperties {
    
    private Database database = new Database();
    private Cache cache = new Cache();
    private Async async = new Async();
    private Http http = new Http();
    
    @Data
    public static class Database {
        private String url;
        private String username;
        private String password;
        private int maxPoolSize = 20;
        private int minIdle = 5;
        private long connectionTimeout = 30000;
        private long idleTimeout = 600000;
        private long maxLifetime = 1800000;
        private long leakDetectionThreshold = 60000;
    }
    
    @Data
    public static class Cache {
        private boolean enabled = true;
        private long maxSize = 10000;
        private Duration expireAfterWrite = Duration.ofMinutes(30);
        private Duration expireAfterAccess = Duration.ofMinutes(10);
    }
    
    @Data
    public static class Async {
        private int corePoolSize = 10;
        private int maxPoolSize = 50;
        private int queueCapacity = 100;
        private int keepAliveSeconds = 60;
    }
    
    @Data
    public static class Http {
        private int maxConnections = 200;
        private int maxConnectionsPerRoute = 20;
        private int connectionTimeout = 5000;
        private int socketTimeout = 10000;
        private int connectionRequestTimeout = 3000;
    }
}

// 3. Performance Monitoring Service
@Service
public class PerformanceMonitoringService {
    
    private final MeterRegistry meterRegistry;
    private final Timer requestTimer;
    private final Counter slowRequestCounter;
    private final Gauge activeConnectionsGauge;
    
    public PerformanceMonitoringService(MeterRegistry meterRegistry, DataSource dataSource) {
        this.meterRegistry = meterRegistry;
        
        this.requestTimer = Timer.builder("application.request.duration")
            .description("Request processing time")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);
        
        this.slowRequestCounter = Counter.builder("application.request.slow")
            .description("Number of slow requests")
            .register(meterRegistry);
        
        if (dataSource instanceof HikariDataSource) {
            HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
            this.activeConnectionsGauge = Gauge.builder("database.connections.active")
                .description("Active database connections")
                .register(meterRegistry, hikariDataSource.getHikariPoolMXBean(), 
                    pool -> pool.getActiveConnections());
        } else {
            this.activeConnectionsGauge = null;
        }
    }
    
    public Timer.Sample startTimer() {
        return Timer.Sample.start(meterRegistry);
    }
    
    public void recordRequest(Timer.Sample sample, String endpoint, boolean success) {
        Duration duration = sample.stop(requestTimer.tag("endpoint", endpoint)
            .tag("success", String.valueOf(success)));
        
        // Record slow requests (> 1 second)
        if (duration.toMillis() > 1000) {
            slowRequestCounter.increment(Tags.of("endpoint", endpoint));
        }
    }
    
    public void recordDatabaseQuery(String operation, Duration duration, boolean success) {
        Timer.builder("database.query.duration")
            .description("Database query execution time")
            .tags("operation", operation, "success", String.valueOf(success))
            .register(meterRegistry)
            .record(duration);
    }
    
    public void recordCacheOperation(String operation, String cacheName, boolean hit) {
        Counter.builder("cache.operations")
            .description("Cache operations")
            .tags("operation", operation, "cache", cacheName, "result", hit ? "hit" : "miss")
            .register(meterRegistry)
            .increment();
    }
}

// 4. Optimized Service Layer
@Service
@Transactional(readOnly = true)
public class OptimizedUserService {
    
    private final UserRepository userRepository;
    private final PerformanceMonitoringService performanceMonitoring;
    private final CacheManager cacheManager;
    private final TaskExecutor taskExecutor;
    
    public OptimizedUserService(UserRepository userRepository,
                               PerformanceMonitoringService performanceMonitoring,
                               CacheManager cacheManager,
                               TaskExecutor taskExecutor) {
        this.userRepository = userRepository;
        this.performanceMonitoring = performanceMonitoring;
        this.cacheManager = cacheManager;
        this.taskExecutor = taskExecutor;
    }
    
    @Cacheable(value = "users", key = "#id")
    public UserDTO findById(Long id) {
        Timer.Sample sample = performanceMonitoring.startTimer();
        
        try {
            User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
            
            performanceMonitoring.recordCacheOperation("get", "users", false);
            return UserDTO.fromEntity(user);
            
        } finally {
            performanceMonitoring.recordRequest(sample, "findById", true);
        }
    }
    
    @Cacheable(value = "userProfiles", key = "#userId")
    public UserProfileDTO getUserProfile(Long userId) {
        Timer.Sample sample = performanceMonitoring.startTimer();
        
        try {
            // Use projection to fetch only required fields
            UserProfileProjection projection = userRepository.findUserProfileById(userId);
            if (projection == null) {
                throw new UserNotFoundException("User not found: " + userId);
            }
            
            // Async fetch additional data
            CompletableFuture<List<OrderSummaryDTO>> ordersFuture = 
                CompletableFuture.supplyAsync(() -> getRecentOrders(userId), taskExecutor);
            
            CompletableFuture<UserStatisticsDTO> statsFuture = 
                CompletableFuture.supplyAsync(() -> getUserStatistics(userId), taskExecutor);
            
            // Build profile with fetched data
            UserProfileDTO profile = UserProfileDTO.builder()
                .id(projection.getId())
                .username(projection.getUsername())
                .email(projection.getEmail())
                .firstName(projection.getFirstName())
                .lastName(projection.getLastName())
                .build();
            
            try {
                profile.setRecentOrders(ordersFuture.get(2, TimeUnit.SECONDS));
                profile.setStatistics(statsFuture.get(2, TimeUnit.SECONDS));
            } catch (TimeoutException e) {
                // Continue with partial data
                log.warn("Timeout fetching additional profile data for user: {}", userId);
            }
            
            return profile;
            
        } catch (Exception e) {
            performanceMonitoring.recordRequest(sample, "getUserProfile", false);
            throw e;
        } finally {
            performanceMonitoring.recordRequest(sample, "getUserProfile", true);
        }
    }
    
    public Page<UserDTO> findAllOptimized(Pageable pageable) {
        Timer.Sample sample = performanceMonitoring.startTimer();
        
        try {
            // Use batch fetching to reduce N+1 queries
            Page<User> users = userRepository.findAllWithRoles(pageable);
            
            List<UserDTO> userDTOs = users.getContent().stream()
                .map(UserDTO::fromEntity)
                .collect(Collectors.toList());
            
            return new PageImpl<>(userDTOs, pageable, users.getTotalElements());
            
        } finally {
            performanceMonitoring.recordRequest(sample, "findAllOptimized", true);
        }
    }
    
    @Transactional
    @CacheEvict(value = {"users", "userProfiles"}, key = "#user.id")
    public UserDTO updateUser(UserDTO user) {
        Timer.Sample sample = performanceMonitoring.startTimer();
        
        try {
            User existingUser = userRepository.findById(user.getId())
                .orElseThrow(() -> new UserNotFoundException("User not found: " + user.getId()));
            
            // Update only changed fields to minimize database writes
            boolean hasChanges = false;
            
            if (!Objects.equals(existingUser.getFirstName(), user.getFirstName())) {
                existingUser.setFirstName(user.getFirstName());
                hasChanges = true;
            }
            
            if (!Objects.equals(existingUser.getLastName(), user.getLastName())) {
                existingUser.setLastName(user.getLastName());
                hasChanges = true;
            }
            
            if (!Objects.equals(existingUser.getEmail(), user.getEmail())) {
                existingUser.setEmail(user.getEmail());
                hasChanges = true;
            }
            
            if (hasChanges) {
                existingUser.setUpdatedAt(LocalDateTime.now());
                User savedUser = userRepository.save(existingUser);
                return UserDTO.fromEntity(savedUser);
            } else {
                return UserDTO.fromEntity(existingUser);
            }
            
        } finally {
            performanceMonitoring.recordRequest(sample, "updateUser", true);
        }
    }
    
    @Async
    public CompletableFuture<Void> updateUserStatisticsAsync(Long userId) {
        try {
            // Perform expensive statistics calculation asynchronously
            UserStatisticsDTO statistics = calculateUserStatistics(userId);
            
            // Cache the results
            Cache cache = cacheManager.getCache("userStatistics");
            if (cache != null) {
                cache.put(userId, statistics);
            }
            
            return CompletableFuture.completedFuture(null);
            
        } catch (Exception e) {
            log.error("Failed to update user statistics for user: {}", userId, e);
            return CompletableFuture.failedFuture(e);
        }
    }
    
    private List<OrderSummaryDTO> getRecentOrders(Long userId) {
        // Implementation to fetch recent orders
        return Collections.emptyList(); // Placeholder
    }
    
    private UserStatisticsDTO getUserStatistics(Long userId) {
        // Implementation to fetch user statistics
        return new UserStatisticsDTO(); // Placeholder
    }
    
    private UserStatisticsDTO calculateUserStatistics(Long userId) {
        // Implementation to calculate user statistics
        return new UserStatisticsDTO(); // Placeholder
    }
}

// 5. Database Query Optimization
@Repository
public interface OptimizedUserRepository extends JpaRepository<User, Long> {
    
    // Use projections to fetch only required fields
    @Query("SELECT u.id as id, u.username as username, u.email as email, " +
           "u.firstName as firstName, u.lastName as lastName " +
           "FROM User u WHERE u.id = :id")
    UserProfileProjection findUserProfileById(@Param("id") Long id);
    
    // Batch fetch with JOIN FETCH to avoid N+1 queries
    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roles WHERE u.enabled = true")
    Page<User> findAllWithRoles(Pageable pageable);
    
    // Use native query for complex operations
    @Query(value = "SELECT u.* FROM users u " +
                   "WHERE u.created_at >= :startDate " +
                   "AND u.last_login >= :lastLoginDate " +
                   "ORDER BY u.last_login DESC",
           nativeQuery = true)
    List<User> findActiveUsersNative(@Param("startDate") LocalDateTime startDate,
                                   @Param("lastLoginDate") LocalDateTime lastLoginDate);
    
    // Batch operations for better performance
    @Modifying
    @Query("UPDATE User u SET u.lastLogin = :loginTime WHERE u.id IN :userIds")
    int updateLastLoginBatch(@Param("userIds") List<Long> userIds, 
                           @Param("loginTime") LocalDateTime loginTime);
    
    // Use EXISTS for better performance than COUNT
    @Query("SELECT CASE WHEN EXISTS (SELECT 1 FROM User u WHERE u.email = :email) " +
           "THEN true ELSE false END")
    boolean existsByEmailOptimized(@Param("email") String email);
}

// 6. HTTP Client Optimization
@Configuration
public class HttpClientConfig {
    
    @Bean
    public RestTemplate optimizedRestTemplate(PerformanceProperties properties) {
        HttpComponentsClientHttpRequestFactory factory = 
            new HttpComponentsClientHttpRequestFactory();
        
        // Connection pool configuration
        PoolingHttpClientConnectionManager connectionManager = 
            new PoolingHttpClientConnectionManager();
        connectionManager.setMaxTotal(properties.getHttp().getMaxConnections());
        connectionManager.setDefaultMaxPerRoute(properties.getHttp().getMaxConnectionsPerRoute());
        
        // HTTP client configuration
        CloseableHttpClient httpClient = HttpClients.custom()
            .setConnectionManager(connectionManager)
            .setDefaultRequestConfig(RequestConfig.custom()
                .setConnectTimeout(properties.getHttp().getConnectionTimeout())
                .setSocketTimeout(properties.getHttp().getSocketTimeout())
                .setConnectionRequestTimeout(properties.getHttp().getConnectionRequestTimeout())
                .build())
            .build();
        
        factory.setHttpClient(httpClient);
        
        RestTemplate restTemplate = new RestTemplate(factory);
        
        // Add interceptors for monitoring
        restTemplate.getInterceptors().add(new HttpClientInterceptor());
        
        return restTemplate;
    }
    
    @Bean
    public WebClient optimizedWebClient() {
        ConnectionProvider connectionProvider = ConnectionProvider.builder("custom")
            .maxConnections(200)
            .maxIdleTime(Duration.ofSeconds(20))
            .maxLifeTime(Duration.ofSeconds(60))
            .pendingAcquireTimeout(Duration.ofSeconds(5))
            .evictInBackground(Duration.ofSeconds(120))
            .build();
        
        HttpClient httpClient = HttpClient.create(connectionProvider)
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
            .responseTimeout(Duration.ofSeconds(10))
            .doOnConnected(conn -> 
                conn.addHandlerLast(new ReadTimeoutHandler(10))
                    .addHandlerLast(new WriteTimeoutHandler(10)));
        
        return WebClient.builder()
            .clientConnector(new ReactorClientHttpConnector(httpClient))
            .build();
    }
}

// 7. Performance Interceptor
public class HttpClientInterceptor implements ClientHttpRequestInterceptor {
    
    private final MeterRegistry meterRegistry;
    
    public HttpClientInterceptor() {
        this.meterRegistry = Metrics.globalRegistry;
    }
    
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                      ClientHttpRequestExecution execution) throws IOException {
        Timer.Sample sample = Timer.Sample.start(meterRegistry);
        
        try {
            ClientHttpResponse response = execution.execute(request, body);
            
            sample.stop(Timer.builder("http.client.requests")
                .tag("method", request.getMethod().name())
                .tag("uri", request.getURI().getHost())
                .tag("status", String.valueOf(response.getStatusCode().value()))
                .register(meterRegistry));
            
            return response;
        } catch (IOException e) {
            sample.stop(Timer.builder("http.client.requests")
                .tag("method", request.getMethod().name())
                .tag("uri", request.getURI().getHost())
                .tag("status", "error")
                .register(meterRegistry));
            throw e;
        }
    }
}
```

### Performance Optimization Checklist:

| Area | Optimization | Impact |
|------|-------------|--------|
| **JVM** | Heap sizing, GC tuning | High |
| **Database** | Connection pooling, query optimization | High |
| **Caching** | Multi-level caching strategy | High |
| **Async Processing** | Non-blocking operations | Medium |
| **HTTP Clients** | Connection pooling, timeouts | Medium |
| **Serialization** | Efficient serializers | Medium |
| **Monitoring** | Performance metrics collection | Low |

### Follow-up Questions:
- How do you identify memory leaks in Spring Boot applications?
- What are the best practices for database connection pool tuning?
- How do you implement effective caching strategies?

---

## 10.2 Memory Management and Tuning

### Question:
**How do you optimize memory usage and perform JVM tuning for Spring Boot applications? What are the common memory-related issues and their solutions?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Memory management in Spring Boot applications involves understanding JVM memory areas, garbage collection, and application-specific memory usage patterns. Proper tuning ensures optimal performance and prevents OutOfMemoryError issues.

### Code Example:

```java
// 1. Memory Monitoring Configuration
@Configuration
public class MemoryMonitoringConfig {
    
    @Bean
    public MemoryMXBean memoryMXBean() {
        return ManagementFactory.getMemoryMXBean();
    }
    
    @Bean
    public List<GarbageCollectorMXBean> garbageCollectorMXBeans() {
        return ManagementFactory.getGarbageCollectorMXBeans();
    }
    
    @Bean
    public MeterBinder jvmMemoryMetrics() {
        return new JvmMemoryMetrics();
    }
    
    @Bean
    public MeterBinder jvmGcMetrics() {
        return new JvmGcMetrics();
    }
}

// 2. Memory Monitoring Service
@Service
public class MemoryMonitoringService {
    
    private final MemoryMXBean memoryMXBean;
    private final List<GarbageCollectorMXBean> gcMXBeans;
    private final MeterRegistry meterRegistry;
    
    public MemoryMonitoringService(MemoryMXBean memoryMXBean,
                                  List<GarbageCollectorMXBean> gcMXBeans,
                                  MeterRegistry meterRegistry) {
        this.memoryMXBean = memoryMXBean;
        this.gcMXBeans = gcMXBeans;
        this.meterRegistry = meterRegistry;
        
        // Register custom gauges
        registerMemoryGauges();
    }
    
    private void registerMemoryGauges() {
        Gauge.builder("jvm.memory.heap.usage.ratio")
            .description("Heap memory usage ratio")
            .register(meterRegistry, this, MemoryMonitoringService::getHeapUsageRatio);
        
        Gauge.builder("jvm.memory.non-heap.usage.ratio")
            .description("Non-heap memory usage ratio")
            .register(meterRegistry, this, MemoryMonitoringService::getNonHeapUsageRatio);
    }
    
    public double getHeapUsageRatio() {
        MemoryUsage heapUsage = memoryMXBean.getHeapMemoryUsage();
        return (double) heapUsage.getUsed() / heapUsage.getMax();
    }
    
    public double getNonHeapUsageRatio() {
        MemoryUsage nonHeapUsage = memoryMXBean.getNonHeapMemoryUsage();
        return nonHeapUsage.getMax() > 0 ? 
            (double) nonHeapUsage.getUsed() / nonHeapUsage.getMax() : 0;
    }
    
    public MemoryReport getMemoryReport() {
        MemoryUsage heapUsage = memoryMXBean.getHeapMemoryUsage();
        MemoryUsage nonHeapUsage = memoryMXBean.getNonHeapMemoryUsage();
        
        List<GCInfo> gcInfos = gcMXBeans.stream()
            .map(gcBean -> GCInfo.builder()
                .name(gcBean.getName())
                .collectionCount(gcBean.getCollectionCount())
                .collectionTime(gcBean.getCollectionTime())
                .build())
            .collect(Collectors.toList());
        
        return MemoryReport.builder()
            .heapUsage(convertMemoryUsage(heapUsage))
            .nonHeapUsage(convertMemoryUsage(nonHeapUsage))
            .gcInfos(gcInfos)
            .timestamp(Instant.now())
            .build();
    }
    
    private MemoryUsageInfo convertMemoryUsage(MemoryUsage usage) {
        return MemoryUsageInfo.builder()
            .init(usage.getInit())
            .used(usage.getUsed())
            .committed(usage.getCommitted())
            .max(usage.getMax())
            .usageRatio(usage.getMax() > 0 ? (double) usage.getUsed() / usage.getMax() : 0)
            .build();
    }
    
    @EventListener
    public void handleMemoryWarning(MemoryWarningEvent event) {
        log.warn("Memory warning: {} - Usage: {}%", 
            event.getMemoryType(), event.getUsagePercentage());
        
        // Trigger garbage collection if usage is critical
        if (event.getUsagePercentage() > 90) {
            System.gc();
        }
    }
}
```

### JVM Tuning Parameters:

| Parameter | Purpose | Example |
|-----------|---------|---------|
| **-Xms** | Initial heap size | `-Xms512m` |
| **-Xmx** | Maximum heap size | `-Xmx2g` |
| **-XX:NewRatio** | Old/Young generation ratio | `-XX:NewRatio=3` |
| **-XX:+UseG1GC** | Use G1 garbage collector | `-XX:+UseG1GC` |
| **-XX:MaxGCPauseMillis** | Target GC pause time | `-XX:MaxGCPauseMillis=200` |

### Follow-up Questions:
- How do you choose the right garbage collector for your application?
- What are the signs of memory leaks and how do you detect them?
- How do you optimize Spring Boot applications for containers?

---

*Chapter 10 continues with comprehensive coverage of advanced Spring Boot topics and production deployment strategies.*
## 10.3 Caching Strategies

### Question:
**What are the different caching strategies available in Spring Boot and how do you implement a multi-level caching architecture? What are the best practices for cache management?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Caching is crucial for application performance, reducing database load and improving response times. Spring Boot supports multiple caching providers and strategies, from simple in-memory caches to distributed caching solutions.

**Caching Levels:**
1. **Browser Cache** - Client-side caching
2. **CDN Cache** - Content delivery network
3. **Application Cache** - In-memory caching (Caffeine, EhCache)
4. **Distributed Cache** - Redis, Hazelcast
5. **Database Cache** - Query result caching

### Code Example:

```java
// 1. Multi-Level Cache Configuration
@Configuration
@EnableCaching
public class CacheConfig {
    
    @Bean
    @Primary
    public CacheManager cacheManager(RedisConnectionFactory redisConnectionFactory) {
        // L1 Cache - Local Caffeine Cache
        CaffeineCacheManager caffeineCacheManager = new CaffeineCacheManager();
        caffeineCacheManager.setCaffeine(Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .recordStats());
        
        // L2 Cache - Redis Distributed Cache
        RedisCacheConfiguration redisCacheConfiguration = RedisCacheConfiguration
            .defaultCacheConfig()
            .entryTtl(Duration.ofHours(1))
            .serializeKeysWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer()));
        
        RedisCacheManager redisCacheManager = RedisCacheManager.builder(redisConnectionFactory)
            .cacheDefaults(redisCacheConfiguration)
            .build();
        
        // Composite Cache Manager for multi-level caching
        CompositeCacheManager compositeCacheManager = new CompositeCacheManager();
        compositeCacheManager.setCacheManagers(Arrays.asList(caffeineCacheManager, redisCacheManager));
        compositeCacheManager.setFallbackToNoOpCache(false);
        
        return compositeCacheManager;
    }
    
    @Bean
    public CacheManager l1CacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(Caffeine.newBuilder()
            .maximumSize(10000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .expireAfterAccess(Duration.ofMinutes(10))
            .recordStats()
            .removalListener((key, value, cause) -> 
                log.debug("Cache entry removed: key={}, cause={}", key, cause)));
        
        // Configure specific caches
        cacheManager.setCacheNames(Arrays.asList(
            "users", "products", "categories", "configurations"
        ));
        
        return cacheManager;
    }
    
    @Bean
    public CacheManager l2CacheManager(RedisConnectionFactory redisConnectionFactory) {
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        
        // User cache - 1 hour TTL
        cacheConfigurations.put("users", RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(1))
            .prefixCacheNameWith("app:cache:"));
        
        // Product cache - 30 minutes TTL
        cacheConfigurations.put("products", RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(30))
            .prefixCacheNameWith("app:cache:"));
        
        // Configuration cache - 24 hours TTL
        cacheConfigurations.put("configurations", RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(24))
            .prefixCacheNameWith("app:cache:"));
        
        return RedisCacheManager.builder(redisConnectionFactory)
            .withInitialCacheConfigurations(cacheConfigurations)
            .build();
    }
    
    @Bean
    public KeyGenerator customKeyGenerator() {
        return new CustomKeyGenerator();
    }
    
    @Bean
    public CacheErrorHandler cacheErrorHandler() {
        return new CustomCacheErrorHandler();
    }
}

// 2. Advanced Caching Service
@Service
public class CachingService {
    
    private final CacheManager cacheManager;
    private final RedisTemplate<String, Object> redisTemplate;
    private final MeterRegistry meterRegistry;
    
    public CachingService(CacheManager cacheManager,
                         RedisTemplate<String, Object> redisTemplate,
                         MeterRegistry meterRegistry) {
        this.cacheManager = cacheManager;
        this.redisTemplate = redisTemplate;
        this.meterRegistry = meterRegistry;
    }
    
    @Cacheable(value = "users", key = "#id", condition = "#id != null")
    public UserDTO getUser(Long id) {
        recordCacheMetrics("users", "get", false);
        
        // Simulate database call
        UserDTO user = fetchUserFromDatabase(id);
        
        log.debug("User fetched from database: {}", id);
        return user;
    }
    
    @Cacheable(value = "users", key = "#email", unless = "#result == null")
    public UserDTO getUserByEmail(String email) {
        recordCacheMetrics("users", "get", false);
        
        UserDTO user = fetchUserByEmailFromDatabase(email);
        
        log.debug("User fetched by email from database: {}", email);
        return user;
    }
    
    @CachePut(value = "users", key = "#user.id")
    public UserDTO updateUser(UserDTO user) {
        recordCacheMetrics("users", "put", true);
        
        UserDTO updatedUser = updateUserInDatabase(user);
        
        // Invalidate related caches
        evictRelatedCaches("users", user.getId());
        
        log.debug("User updated and cached: {}", user.getId());
        return updatedUser;
    }
    
    @CacheEvict(value = "users", key = "#id")
    public void deleteUser(Long id) {
        recordCacheMetrics("users", "evict", true);
        
        deleteUserFromDatabase(id);
        
        // Evict from all cache levels
        evictFromAllLevels("users", id);
        
        log.debug("User deleted and evicted from cache: {}", id);
    }
    
    @CacheEvict(value = "users", allEntries = true)
    public void clearUserCache() {
        recordCacheMetrics("users", "clear", true);
        log.debug("All user cache entries cleared");
    }
    
    // Cache-aside pattern implementation
    public ProductDTO getProductWithCacheAside(Long productId) {
        String cacheKey = "product:" + productId;
        
        // Try L1 cache first
        Cache l1Cache = cacheManager.getCache("products");
        if (l1Cache != null) {
            Cache.ValueWrapper wrapper = l1Cache.get(cacheKey);
            if (wrapper != null) {
                recordCacheMetrics("products", "get", true);
                return (ProductDTO) wrapper.get();
            }
        }
        
        // Try L2 cache (Redis)
        ProductDTO product = (ProductDTO) redisTemplate.opsForValue().get(cacheKey);
        if (product != null) {
            // Put back in L1 cache
            if (l1Cache != null) {
                l1Cache.put(cacheKey, product);
            }
            recordCacheMetrics("products", "get", true);
            return product;
        }
        
        // Fetch from database
        recordCacheMetrics("products", "get", false);
        product = fetchProductFromDatabase(productId);
        
        if (product != null) {
            // Cache in both levels
            if (l1Cache != null) {
                l1Cache.put(cacheKey, product);
            }
            redisTemplate.opsForValue().set(cacheKey, product, Duration.ofHours(1));
        }
        
        return product;
    }
    
    // Write-through cache pattern
    public ProductDTO updateProductWithWriteThrough(ProductDTO product) {
        // Update database first
        ProductDTO updatedProduct = updateProductInDatabase(product);
        
        // Update all cache levels
        String cacheKey = "product:" + product.getId();
        
        Cache l1Cache = cacheManager.getCache("products");
        if (l1Cache != null) {
            l1Cache.put(cacheKey, updatedProduct);
        }
        
        redisTemplate.opsForValue().set(cacheKey, updatedProduct, Duration.ofHours(1));
        
        recordCacheMetrics("products", "put", true);
        return updatedProduct;
    }
    
    // Write-behind cache pattern (async)
    @Async
    public CompletableFuture<Void> updateProductWithWriteBehind(ProductDTO product) {
        return CompletableFuture.runAsync(() -> {
            try {
                // Update cache immediately
                String cacheKey = "product:" + product.getId();
                
                Cache l1Cache = cacheManager.getCache("products");
                if (l1Cache != null) {
                    l1Cache.put(cacheKey, product);
                }
                
                redisTemplate.opsForValue().set(cacheKey, product, Duration.ofHours(1));
                
                // Update database asynchronously
                Thread.sleep(100); // Simulate delay
                updateProductInDatabase(product);
                
                recordCacheMetrics("products", "put", true);
                
            } catch (Exception e) {
                log.error("Failed to update product with write-behind pattern", e);
            }
        });
    }
    
    // Bulk cache operations
    public Map<Long, UserDTO> getUsersBulk(List<Long> userIds) {
        Map<Long, UserDTO> result = new HashMap<>();
        List<Long> uncachedIds = new ArrayList<>();
        
        // Check cache for each ID
        Cache cache = cacheManager.getCache("users");
        for (Long id : userIds) {
            if (cache != null) {
                Cache.ValueWrapper wrapper = cache.get(id);
                if (wrapper != null) {
                    result.put(id, (UserDTO) wrapper.get());
                    recordCacheMetrics("users", "get", true);
                } else {
                    uncachedIds.add(id);
                }
            } else {
                uncachedIds.add(id);
            }
        }
        
        // Fetch uncached items from database
        if (!uncachedIds.isEmpty()) {
            Map<Long, UserDTO> uncachedUsers = fetchUsersFromDatabase(uncachedIds);
            
            // Cache the fetched items
            if (cache != null) {
                uncachedUsers.forEach(cache::put);
            }
            
            result.putAll(uncachedUsers);
            recordCacheMetrics("users", "get", false);
        }
        
        return result;
    }
    
    private void evictRelatedCaches(String cacheName, Object key) {
        // Evict from related caches that might be affected
        if ("users".equals(cacheName)) {
            Cache userProfileCache = cacheManager.getCache("userProfiles");
            if (userProfileCache != null) {
                userProfileCache.evict(key);
            }
        }
    }
    
    private void evictFromAllLevels(String cacheName, Object key) {
        // Evict from L1 cache
        Cache l1Cache = cacheManager.getCache(cacheName);
        if (l1Cache != null) {
            l1Cache.evict(key);
        }
        
        // Evict from L2 cache (Redis)
        String redisKey = "app:cache:" + cacheName + "::" + key;
        redisTemplate.delete(redisKey);
    }
    
    private void recordCacheMetrics(String cacheName, String operation, boolean hit) {
        Counter.builder("cache.operations")
            .description("Cache operations")
            .tags("cache", cacheName, "operation", operation, "result", hit ? "hit" : "miss")
            .register(meterRegistry)
            .increment();
    }
    
    // Placeholder methods for database operations
    private UserDTO fetchUserFromDatabase(Long id) { return new UserDTO(); }
    private UserDTO fetchUserByEmailFromDatabase(String email) { return new UserDTO(); }
    private UserDTO updateUserInDatabase(UserDTO user) { return user; }
    private void deleteUserFromDatabase(Long id) { }
    private ProductDTO fetchProductFromDatabase(Long id) { return new ProductDTO(); }
    private ProductDTO updateProductInDatabase(ProductDTO product) { return product; }
    private Map<Long, UserDTO> fetchUsersFromDatabase(List<Long> ids) { return new HashMap<>(); }
}

// 3. Custom Key Generator
public class CustomKeyGenerator implements KeyGenerator {
    
    @Override
    public Object generate(Object target, Method method, Object... params) {
        StringBuilder keyBuilder = new StringBuilder();
        
        // Include class name
        keyBuilder.append(target.getClass().getSimpleName()).append(":");
        
        // Include method name
        keyBuilder.append(method.getName()).append(":");
        
        // Include parameters
        for (Object param : params) {
            if (param != null) {
                keyBuilder.append(param.toString()).append(":");
            } else {
                keyBuilder.append("null:");
            }
        }
        
        // Remove trailing colon
        if (keyBuilder.length() > 0) {
            keyBuilder.setLength(keyBuilder.length() - 1);
        }
        
        return keyBuilder.toString();
    }
}

// 4. Custom Cache Error Handler
public class CustomCacheErrorHandler implements CacheErrorHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(CustomCacheErrorHandler.class);
    
    @Override
    public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
        logger.warn("Cache get error for cache '{}' and key '{}': {}", 
            cache.getName(), key, exception.getMessage());
        
        // Optionally, record metrics
        Metrics.counter("cache.errors", 
            "cache", cache.getName(), 
            "operation", "get",
            "error", exception.getClass().getSimpleName())
            .increment();
    }
    
    @Override
    public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
        logger.warn("Cache put error for cache '{}' and key '{}': {}", 
            cache.getName(), key, exception.getMessage());
        
        Metrics.counter("cache.errors", 
            "cache", cache.getName(), 
            "operation", "put",
            "error", exception.getClass().getSimpleName())
            .increment();
    }
    
    @Override
    public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
        logger.warn("Cache evict error for cache '{}' and key '{}': {}", 
            cache.getName(), key, exception.getMessage());
        
        Metrics.counter("cache.errors", 
            "cache", cache.getName(), 
            "operation", "evict",
            "error", exception.getClass().getSimpleName())
            .increment();
    }
    
    @Override
    public void handleCacheClearError(RuntimeException exception, Cache cache) {
        logger.warn("Cache clear error for cache '{}': {}", 
            cache.getName(), exception.getMessage());
        
        Metrics.counter("cache.errors", 
            "cache", cache.getName(), 
            "operation", "clear",
            "error", exception.getClass().getSimpleName())
            .increment();
    }
}

// 5. Cache Statistics Service
@Service
public class CacheStatisticsService {
    
    private final CacheManager cacheManager;
    private final MeterRegistry meterRegistry;
    
    public CacheStatisticsService(CacheManager cacheManager, MeterRegistry meterRegistry) {
        this.cacheManager = cacheManager;
        this.meterRegistry = meterRegistry;
    }
    
    public Map<String, CacheStatistics> getAllCacheStatistics() {
        Map<String, CacheStatistics> statistics = new HashMap<>();
        
        cacheManager.getCacheNames().forEach(cacheName -> {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                statistics.put(cacheName, getCacheStatistics(cache));
            }
        });
        
        return statistics;
    }
    
    public CacheStatistics getCacheStatistics(Cache cache) {
        CacheStatistics.CacheStatisticsBuilder builder = CacheStatistics.builder()
            .name(cache.getName());
        
        // Get Caffeine cache statistics if available
        if (cache.getNativeCache() instanceof com.github.benmanes.caffeine.cache.Cache) {
            com.github.benmanes.caffeine.cache.Cache<?, ?> caffeineCache = 
                (com.github.benmanes.caffeine.cache.Cache<?, ?>) cache.getNativeCache();
            
            com.github.benmanes.caffeine.cache.stats.CacheStats stats = caffeineCache.stats();
            
            builder.hitCount(stats.hitCount())
                   .missCount(stats.missCount())
                   .hitRate(stats.hitRate())
                   .evictionCount(stats.evictionCount())
                   .averageLoadTime(stats.averageLoadPenalty());
        }
        
        return builder.build();
    }
    
    @Scheduled(fixedRate = 60000) // Every minute
    public void recordCacheMetrics() {
        cacheManager.getCacheNames().forEach(cacheName -> {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null && cache.getNativeCache() instanceof com.github.benmanes.caffeine.cache.Cache) {
                com.github.benmanes.caffeine.cache.Cache<?, ?> caffeineCache = 
                    (com.github.benmanes.caffeine.cache.Cache<?, ?>) cache.getNativeCache();
                
                com.github.benmanes.caffeine.cache.stats.CacheStats stats = caffeineCache.stats();
                
                Gauge.builder("cache.size")
                    .tag("cache", cacheName)
                    .register(meterRegistry, caffeineCache, c -> c.estimatedSize());
                
                Gauge.builder("cache.hit.rate")
                    .tag("cache", cacheName)
                    .register(meterRegistry, stats, CacheStats::hitRate);
                
                Counter.builder("cache.evictions.total")
                    .tag("cache", cacheName)
                    .register(meterRegistry)
                    .increment(stats.evictionCount());
            }
        });
    }
}

// 6. Cache Warming Service
@Service
public class CacheWarmingService {
    
    private final CachingService cachingService;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    
    public CacheWarmingService(CachingService cachingService,
                              UserRepository userRepository,
                              ProductRepository productRepository) {
        this.cachingService = cachingService;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }
    
    @EventListener(ApplicationReadyEvent.class)
    @Async
    public void warmupCaches() {
        log.info("Starting cache warmup process");
        
        try {
            // Warm up user cache with most active users
            warmupUserCache();
            
            // Warm up product cache with popular products
            warmupProductCache();
            
            log.info("Cache warmup completed successfully");
            
        } catch (Exception e) {
            log.error("Cache warmup failed", e);
        }
    }
    
    private void warmupUserCache() {
        List<Long> activeUserIds = userRepository.findMostActiveUserIds(100);
        
        activeUserIds.parallelStream().forEach(userId -> {
            try {
                cachingService.getUser(userId);
            } catch (Exception e) {
                log.warn("Failed to warm up cache for user: {}", userId, e);
            }
        });
        
        log.info("Warmed up user cache with {} entries", activeUserIds.size());
    }
    
    private void warmupProductCache() {
        List<Long> popularProductIds = productRepository.findMostPopularProductIds(200);
        
        popularProductIds.parallelStream().forEach(productId -> {
            try {
                cachingService.getProductWithCacheAside(productId);
            } catch (Exception e) {
                log.warn("Failed to warm up cache for product: {}", productId, e);
            }
        });
        
        log.info("Warmed up product cache with {} entries", popularProductIds.size());
    }
}
```

### Caching Patterns Comparison:

| Pattern | Consistency | Performance | Complexity | Use Case |
|---------|-------------|-------------|------------|----------|
| **Cache-Aside** | Eventual | High | Medium | Read-heavy workloads |
| **Write-Through** | Strong | Medium | Low | Balanced read/write |
| **Write-Behind** | Eventual | Very High | High | Write-heavy workloads |
| **Refresh-Ahead** | Eventual | High | High | Predictable access patterns |

### Follow-up Questions:
- How do you handle cache invalidation in a distributed system?
- What are the trade-offs between different cache eviction policies?
- How do you implement cache warming strategies?

---

## 10.4 Async Processing and Scheduling

### Question:
**How do you implement asynchronous processing and task scheduling in Spring Boot? What are the best practices for handling long-running tasks and background jobs?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Asynchronous processing and scheduling are essential for building responsive applications that can handle long-running tasks without blocking user requests. Spring Boot provides comprehensive support for async operations and scheduled tasks.

### Code Example:

```java
// 1. Async Configuration
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig implements AsyncConfigurer {
    
    @Override
    @Bean(name = "taskExecutor")
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(50);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
    
    @Bean(name = "scheduledTaskExecutor")
    public TaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(10);
        scheduler.setThreadNamePrefix("scheduled-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(60);
        scheduler.initialize();
        return scheduler;
    }
    
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return new CustomAsyncExceptionHandler();
    }
}

// 2. Async Service Implementation
@Service
public class AsyncProcessingService {
    
    private final NotificationService notificationService;
    private final ReportService reportService;
    private final MeterRegistry meterRegistry;
    
    public AsyncProcessingService(NotificationService notificationService,
                                 ReportService reportService,
                                 MeterRegistry meterRegistry) {
        this.notificationService = notificationService;
        this.reportService = reportService;
        this.meterRegistry = meterRegistry;
    }
    
    @Async("taskExecutor")
    public CompletableFuture<String> processOrderAsync(OrderProcessingRequest request) {
        Timer.Sample sample = Timer.Sample.start(meterRegistry);
        
        try {
            log.info("Starting async order processing for order: {}", request.getOrderId());
            
            // Simulate long-running process
            Thread.sleep(5000);
            
            // Process order steps
            validateOrder(request);
            processPayment(request);
            updateInventory(request);
            sendConfirmation(request);
            
            String result = "Order processed successfully: " + request.getOrderId();
            log.info("Completed async order processing for order: {}", request.getOrderId());
            
            return CompletableFuture.completedFuture(result);
            
        } catch (Exception e) {
            log.error("Failed to process order asynchronously: {}", request.getOrderId(), e);
            return CompletableFuture.failedFuture(e);
        } finally {
            sample.stop(Timer.builder("async.order.processing.duration")
                .tag("orderId", request.getOrderId().toString())
                .register(meterRegistry));
        }
    }
    
    @Async("taskExecutor")
    public CompletableFuture<Void> sendNotificationAsync(NotificationRequest request) {
        try {
            log.info("Sending async notification: {}", request.getType());
            
            notificationService.sendNotification(request);
            
            Counter.builder("async.notifications.sent")
                .tag("type", request.getType())
                .register(meterRegistry)
                .increment();
            
            return CompletableFuture.completedFuture(null);
            
        } catch (Exception e) {
            log.error("Failed to send notification asynchronously", e);
            
            Counter.builder("async.notifications.failed")
                .tag("type", request.getType())
                .register(meterRegistry)
                .increment();
            
            return CompletableFuture.failedFuture(e);
        }
    }
    
    @Async("taskExecutor")
    public CompletableFuture<ReportResult> generateReportAsync(ReportRequest request) {
        Timer.Sample sample = Timer.Sample.start(meterRegistry);
        
        try {
            log.info("Starting async report generation: {}", request.getReportType());
            
            ReportResult result = reportService.generateReport(request);
            
            log.info("Completed async report generation: {}", request.getReportType());
            return CompletableFuture.completedFuture(result);
            
        } catch (Exception e) {
            log.error("Failed to generate report asynchronously", e);
            return CompletableFuture.failedFuture(e);
        } finally {
            sample.stop(Timer.builder("async.report.generation.duration")
                .tag("reportType", request.getReportType())
                .register(meterRegistry));
        }
    }
    
    // Async method with timeout
    @Async("taskExecutor")
    public CompletableFuture<String> processWithTimeout(String data) {
        CompletableFuture<String> future = new CompletableFuture<>();
        
        CompletableFuture.runAsync(() -> {
            try {
                // Simulate processing
                Thread.sleep(10000);
                future.complete("Processed: " + data);
            } catch (InterruptedException e) {
                future.completeExceptionally(e);
            }
        });
        
        // Set timeout
        CompletableFuture<String> timeoutFuture = new CompletableFuture<>();
        CompletableFuture.delayedExecutor(5, TimeUnit.SECONDS).execute(() -> {
            if (!future.isDone()) {
                timeoutFuture.completeExceptionally(new TimeoutException("Processing timeout"));
            }
        });
        
        return CompletableFuture.anyOf(future, timeoutFuture)
            .thenApply(result -> (String) result);
    }
    
    // Batch async processing
    public CompletableFuture<List<String>> processBatchAsync(List<String> items) {
        List<CompletableFuture<String>> futures = items.stream()
            .map(item -> CompletableFuture.supplyAsync(() -> {
                try {
                    // Process individual item
                    Thread.sleep(1000);
                    return "Processed: " + item;
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }))
            .collect(Collectors.toList());
        
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
            .thenApply(v -> futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList()));
    }
    
    private void validateOrder(OrderProcessingRequest request) throws InterruptedException {
        Thread.sleep(1000);
        log.debug("Order validated: {}", request.getOrderId());
    }
    
    private void processPayment(OrderProcessingRequest request) throws InterruptedException {
        Thread.sleep(2000);
        log.debug("Payment processed: {}", request.getOrderId());
    }
    
    private void updateInventory(OrderProcessingRequest request) throws InterruptedException {
        Thread.sleep(1000);
        log.debug("Inventory updated: {}", request.getOrderId());
    }
    
    private void sendConfirmation(OrderProcessingRequest request) throws InterruptedException {
        Thread.sleep(1000);
        log.debug("Confirmation sent: {}", request.getOrderId());
    }
}

// 3. Scheduled Tasks Service
@Service
public class ScheduledTasksService {
    
    private final UserService userService;
    private final ReportService reportService;
    private final CacheManager cacheManager;
    private final MeterRegistry meterRegistry;
    
    public ScheduledTasksService(UserService userService,
                                ReportService reportService,
                                CacheManager cacheManager,
                                MeterRegistry meterRegistry) {
        this.userService = userService;
        this.reportService = reportService;
        this.cacheManager = cacheManager;
        this.meterRegistry = meterRegistry;
    }
    
    // Fixed rate scheduling
    @Scheduled(fixedRate = 300000) // Every 5 minutes
    public void cleanupExpiredSessions() {
        Timer.Sample sample = Timer.Sample.start(meterRegistry);
        
        try {
            log.info("Starting expired session cleanup");
            
            int cleanedSessions = userService.cleanupExpiredSessions();
            
            Counter.builder("scheduled.session.cleanup")
                .tag("result", "success")
                .register(meterRegistry)
                .increment(cleanedSessions);
            
            log.info("Cleaned up {} expired sessions", cleanedSessions);
            
        } catch (Exception e) {
            log.error("Failed to cleanup expired sessions", e);
            
            Counter.builder("scheduled.session.cleanup")
                .tag("result", "failure")
                .register(meterRegistry)
                .increment();
        } finally {
            sample.stop(Timer.builder("scheduled.session.cleanup.duration")
                .register(meterRegistry));
        }
    }
    
    // Cron expression scheduling
    @Scheduled(cron = "0 0 2 * * ?") // Daily at 2 AM
    public void generateDailyReports() {
        Timer.Sample sample = Timer.Sample.start(meterRegistry);
        
        try {
            log.info("Starting daily report generation");
            
            ReportRequest request = ReportRequest.builder()
                .reportType("DAILY_SUMMARY")
                .startDate(LocalDate.now().minusDays(1))
                .endDate(LocalDate.now())
                .build();
            
            ReportResult result = reportService.generateReport(request);
            
            Counter.builder("scheduled.daily.reports")
                .tag("result", "success")
                .register(meterRegistry)
                .increment();
            
            log.info("Daily report generated successfully: {}", result.getReportId());
            
        } catch (Exception e) {
            log.error("Failed to generate daily reports", e);
            
            Counter.builder("scheduled.daily.reports")
                .tag("result", "failure")
                .register(meterRegistry)
                .increment();
        } finally {
            sample.stop(Timer.builder("scheduled.daily.reports.duration")
                .register(meterRegistry));
        }
    }
    
    // Fixed delay scheduling
    @Scheduled(fixedDelay = 600000, initialDelay = 60000) // Every 10 minutes, start after 1 minute
    public void refreshCaches() {
        Timer.Sample sample = Timer.Sample.start(meterRegistry);
        
        try {
            log.info("Starting cache refresh");
            
            // Refresh specific caches
            refreshUserCache();
            refreshProductCache();
            refreshConfigurationCache();
            
            Counter.builder("scheduled.cache.refresh")
                .tag("result", "success")
                .register(meterRegistry)
                .increment();
            
            log.info("Cache refresh completed");
            
        } catch (Exception e) {
            log.error("Failed to refresh caches", e);
            
            Counter.builder("scheduled.cache.refresh")
                .tag("result", "failure")
                .register(meterRegistry)
                .increment();
        } finally {
            sample.stop(Timer.builder("scheduled.cache.refresh.duration")
                .register(meterRegistry));
        }
    }
    
    // Conditional scheduling
    @Scheduled(fixedRate = 60000) // Every minute
    @ConditionalOnProperty(name = "app.monitoring.enabled", havingValue = "true")
    public void monitorSystemHealth() {
        try {
            // Monitor system metrics
            Runtime runtime = Runtime.getRuntime();
            long totalMemory = runtime.totalMemory();
            long freeMemory = runtime.freeMemory();
            long usedMemory = totalMemory - freeMemory;
            
            double memoryUsagePercent = (double) usedMemory / totalMemory * 100;
            
            Gauge.builder("system.memory.usage.percent")
                .register(meterRegistry, () -> memoryUsagePercent);
            
            // Alert if memory usage is high
            if (memoryUsagePercent > 90) {
                log.warn("High memory usage detected: {}%", memoryUsagePercent);
                // Send alert notification
            }
            
        } catch (Exception e) {
            log.error("Failed to monitor system health", e);
        }
    }
    
    private void refreshUserCache() {
        Cache userCache = cacheManager.getCache("users");
        if (userCache != null) {
            // Refresh most accessed users
            List<Long> activeUserIds = userService.getMostActiveUserIds(100);
            activeUserIds.forEach(userId -> {
                try {
                    UserDTO user = userService.findById(userId);
                    userCache.put(userId, user);
                } catch (Exception e) {
                    log.warn("Failed to refresh cache for user: {}", userId, e);
                }
            });
        }
    }
    
    private void refreshProductCache() {
        // Similar implementation for product cache
        log.debug("Product cache refreshed");
    }
    
    private void refreshConfigurationCache() {
        // Similar implementation for configuration cache
        log.debug("Configuration cache refreshed");
    }
}
```

### Async Processing Patterns:

| Pattern | Use Case | Benefits | Considerations |
|---------|----------|----------|----------------|
| **Fire and Forget** | Notifications, logging | Simple, fast | No result feedback |
| **Future-based** | Long computations | Result handling | Memory usage |
| **Callback-based** | Event processing | Reactive | Complexity |
| **Stream Processing** | Real-time data | High throughput | Resource intensive |

### Follow-up Questions:
- How do you handle async method failures and retries?
- What are the best practices for thread pool configuration?
- How do you implement distributed task scheduling?

---

*Chapter 10 provides comprehensive coverage of advanced Spring Boot topics including performance optimization, memory management, caching strategies, and asynchronous processing for production-ready applications.*
## 10.5 Docker Containerization

### Question:
**How do you containerize Spring Boot applications using Docker? What are the best practices for creating efficient and secure Docker images?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Docker containerization enables consistent deployment across environments and simplifies application distribution. Spring Boot applications can be efficiently containerized using multi-stage builds and optimized base images.

### Code Example:

```dockerfile
# Multi-stage Dockerfile for Spring Boot
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /app
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
COPY src src

# Download dependencies (cached layer)
RUN ./mvnw dependency:go-offline -B

# Build application
RUN ./mvnw clean package -DskipTests

# Extract JAR layers
RUN java -Djarmode=layertools -jar target/*.jar extract

# Production stage
FROM eclipse-temurin:17-jre-alpine

# Create non-root user
RUN addgroup -g 1001 -S spring && \
    adduser -u 1001 -S spring -G spring

# Install security updates
RUN apk update && apk upgrade && \
    apk add --no-cache curl && \
    rm -rf /var/cache/apk/*

WORKDIR /app

# Copy layers from builder stage
COPY --from=builder --chown=spring:spring app/dependencies/ ./
COPY --from=builder --chown=spring:spring app/spring-boot-loader/ ./
COPY --from=builder --chown=spring:spring app/snapshot-dependencies/ ./
COPY --from=builder --chown=spring:spring app/application/ ./

# Switch to non-root user
USER spring:spring

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

# Expose port
EXPOSE 8080

# JVM optimization for containers
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

# Run application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.JarLauncher"]
```

### Docker Best Practices:

| Practice | Description | Benefit |
|----------|-------------|---------|
| **Multi-stage builds** | Separate build and runtime stages | Smaller images |
| **Layer caching** | Optimize layer ordering | Faster builds |
| **Non-root user** | Run as non-privileged user | Security |
| **Health checks** | Container health monitoring | Reliability |
| **Resource limits** | Set memory/CPU limits | Stability |

### Follow-up Questions:
- How do you optimize Docker image size for Spring Boot applications?
- What are the security considerations for containerized applications?
- How do you handle configuration in containerized environments?

---

## 10.6 Cloud Deployment Strategies

### Question:
**What are the different cloud deployment strategies for Spring Boot applications? How do you implement blue-green deployments and canary releases?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Cloud deployment strategies ensure reliable application updates with minimal downtime. Modern deployment patterns like blue-green and canary releases provide safe ways to roll out changes.

**Deployment Strategies:**
1. **Rolling Deployment** - Gradual instance replacement
2. **Blue-Green Deployment** - Two identical environments
3. **Canary Release** - Gradual traffic shifting
4. **A/B Testing** - Feature comparison
5. **Immutable Deployment** - Replace entire infrastructure

### Code Example:

```yaml
# Kubernetes Blue-Green Deployment
apiVersion: apps/v1
kind: Deployment
metadata:
  name: spring-boot-app-blue
  labels:
    app: spring-boot-app
    version: blue
spec:
  replicas: 3
  selector:
    matchLabels:
      app: spring-boot-app
      version: blue
  template:
    metadata:
      labels:
        app: spring-boot-app
        version: blue
    spec:
      containers:
      - name: spring-boot-app
        image: myapp:v1.0.0
        ports:
        - containerPort: 8080
        env:
        - name: SPRING_PROFILES_ACTIVE
          value: "production"
        resources:
          requests:
            memory: "512Mi"
            cpu: "500m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
        livenessProbe:
          httpGet:
            path: /actuator/health
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /actuator/health/readiness
            port: 8080
          initialDelaySeconds: 5
          periodSeconds: 5

---
apiVersion: v1
kind: Service
metadata:
  name: spring-boot-app-service
spec:
  selector:
    app: spring-boot-app
    version: blue  # Switch to green for deployment
  ports:
  - port: 80
    targetPort: 8080
  type: LoadBalancer
```

### Follow-up Questions:
- How do you implement database migrations in blue-green deployments?
- What are the monitoring requirements for canary releases?
- How do you handle rollback scenarios in cloud deployments?

---

## 10.7 Troubleshooting Production Issues

### Question:
**How do you troubleshoot common production issues in Spring Boot applications? What tools and techniques do you use for debugging and performance analysis?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Production troubleshooting requires systematic approaches, proper tooling, and comprehensive monitoring. Understanding common issues and their solutions is crucial for maintaining application reliability.

**Common Production Issues:**
1. **Memory Leaks** - OutOfMemoryError, heap dumps
2. **Performance Degradation** - Slow responses, high CPU
3. **Database Issues** - Connection pool exhaustion, slow queries
4. **Network Problems** - Timeouts, connection failures
5. **Configuration Issues** - Wrong property values, missing configs

### Code Example:

```java
// Production Troubleshooting Tools
@RestController
@RequestMapping("/api/troubleshooting")
public class TroubleshootingController {
    
    private final ApplicationContext applicationContext;
    private final Environment environment;
    private final MeterRegistry meterRegistry;
    
    @GetMapping("/health-detailed")
    public ResponseEntity<Map<String, Object>> getDetailedHealth() {
        Map<String, Object> health = new HashMap<>();
        
        // JVM Information
        Runtime runtime = Runtime.getRuntime();
        health.put("jvm", Map.of(
            "maxMemory", runtime.maxMemory(),
            "totalMemory", runtime.totalMemory(),
            "freeMemory", runtime.freeMemory(),
            "processors", runtime.availableProcessors()
        ));
        
        // Thread Information
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        health.put("threads", Map.of(
            "count", threadBean.getThreadCount(),
            "peakCount", threadBean.getPeakThreadCount(),
            "daemonCount", threadBean.getDaemonThreadCount()
        ));
        
        // Database Connection Pool
        try {
            DataSource dataSource = applicationContext.getBean(DataSource.class);
            if (dataSource instanceof HikariDataSource) {
                HikariDataSource hikari = (HikariDataSource) dataSource;
                health.put("database", Map.of(
                    "activeConnections", hikari.getHikariPoolMXBean().getActiveConnections(),
                    "idleConnections", hikari.getHikariPoolMXBean().getIdleConnections(),
                    "totalConnections", hikari.getHikariPoolMXBean().getTotalConnections(),
                    "threadsAwaitingConnection", hikari.getHikariPoolMXBean().getThreadsAwaitingConnection()
                ));
            }
        } catch (Exception e) {
            health.put("database", Map.of("error", e.getMessage()));
        }
        
        return ResponseEntity.ok(health);
    }
    
    @GetMapping("/thread-dump")
    public ResponseEntity<String> getThreadDump() {
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        ThreadInfo[] threadInfos = threadBean.dumpAllThreads(true, true);
        
        StringBuilder dump = new StringBuilder();
        for (ThreadInfo threadInfo : threadInfos) {
            dump.append(threadInfo.toString()).append("\n");
        }
        
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE)
            .body(dump.toString());
    }
    
    @GetMapping("/heap-dump")
    public ResponseEntity<String> generateHeapDump() {
        try {
            MBeanServer server = ManagementFactory.getPlatformMBeanServer();
            HotSpotDiagnosticMXBean mxBean = ManagementFactory.newPlatformMXBeanProxy(
                server, "com.sun.management:type=HotSpotDiagnostic", HotSpotDiagnosticMXBean.class);
            
            String filename = "heapdump-" + System.currentTimeMillis() + ".hprof";
            mxBean.dumpHeap(filename, true);
            
            return ResponseEntity.ok("Heap dump generated: " + filename);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Failed to generate heap dump: " + e.getMessage());
        }
    }
}
```

### Troubleshooting Checklist:

| Issue Type | Symptoms | Investigation Steps |
|------------|----------|-------------------|
| **Memory** | OutOfMemoryError | Heap dump analysis, GC logs |
| **Performance** | Slow responses | Profiling, metrics analysis |
| **Database** | Connection errors | Pool monitoring, query analysis |
| **Network** | Timeouts | Connection testing, latency checks |
| **Configuration** | Startup failures | Property validation, environment check |

### Follow-up Questions:
- How do you analyze heap dumps for memory leak detection?
- What are the key metrics to monitor in production?
- How do you implement effective logging strategies?

---

*This completes Chapter 10 with comprehensive coverage of advanced Spring Boot topics and production deployment strategies, providing essential knowledge for building and maintaining enterprise-grade applications.*