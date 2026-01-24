# Chapter 2: Core Spring Boot Concepts

*Pages 21-40*

---

## 2.1 Dependency Injection in Spring Boot

### Question:
**Explain how Dependency Injection works in Spring Boot and what are the different ways to implement it?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Dependency Injection (DI) is a design pattern where objects receive their dependencies from external sources rather than creating them internally. Spring Boot provides several ways to implement DI:

**Types of Dependency Injection:**

1. **Constructor Injection** (Recommended)
2. **Setter Injection**
3. **Field Injection**

**Constructor Injection** is preferred because:
- Ensures immutable objects
- Makes dependencies explicit
- Enables fail-fast behavior
- Facilitates testing

### Code Example:

```java
// Service Interface
public interface EmailService {
    void sendEmail(String to, String subject, String body);
}

// Service Implementation
@Service
public class SmtpEmailService implements EmailService {
    
    private final EmailConfiguration emailConfig;
    
    // Constructor Injection (Recommended)
    public SmtpEmailService(EmailConfiguration emailConfig) {
        this.emailConfig = emailConfig;
    }
    
    @Override
    public void sendEmail(String to, String subject, String body) {
        // Email sending logic
        System.out.println("Sending email via SMTP to: " + to);
    }
}

// Configuration Class
@Component
@ConfigurationProperties(prefix = "email")
public class EmailConfiguration {
    private String host;
    private int port;
    private String username;
    private String password;
    
    // Getters and setters
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}

// Controller using Constructor Injection
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    
    private final EmailService emailService;
    private final UserService userService;
    
    // Constructor Injection - Spring Boot automatically injects dependencies
    public NotificationController(EmailService emailService, UserService userService) {
        this.emailService = emailService;
        this.userService = userService;
    }
    
    @PostMapping("/send-welcome")
    public ResponseEntity<String> sendWelcomeEmail(@RequestParam String userId) {
        User user = userService.findById(userId);
        emailService.sendEmail(
            user.getEmail(), 
            "Welcome!", 
            "Welcome to our platform!"
        );
        return ResponseEntity.ok("Email sent successfully");
    }
}

// Alternative: Setter Injection (Less preferred)
@RestController
public class AlternativeController {
    
    private EmailService emailService;
    
    @Autowired
    public void setEmailService(EmailService emailService) {
        this.emailService = emailService;
    }
}

// Alternative: Field Injection (Not recommended)
@RestController
public class FieldInjectionController {
    
    @Autowired
    private EmailService emailService; // Hard to test, creates tight coupling
}
```

### Advanced DI Concepts:

```java
// Conditional Injection
@Service
@ConditionalOnProperty(name = "email.provider", havingValue = "smtp")
public class SmtpEmailService implements EmailService {
    // Implementation
}

@Service
@ConditionalOnProperty(name = "email.provider", havingValue = "sendgrid")
public class SendGridEmailService implements EmailService {
    // Implementation
}

// Qualifier for Multiple Implementations
@RestController
public class EmailController {
    
    private final EmailService primaryEmailService;
    private final EmailService backupEmailService;
    
    public EmailController(
            @Qualifier("smtpEmailService") EmailService primaryEmailService,
            @Qualifier("sendGridEmailService") EmailService backupEmailService) {
        this.primaryEmailService = primaryEmailService;
        this.backupEmailService = backupEmailService;
    }
}

// Primary Bean
@Service
@Primary
public class DefaultEmailService implements EmailService {
    // This will be injected when no qualifier is specified
}
```

### Follow-up Questions:
- What happens if Spring Boot cannot resolve a dependency?
- How do you handle circular dependencies?
- What is the difference between @Autowired and @Resource?

---

## 2.2 Inversion of Control (IoC) Container

### Question:
**What is the IoC container in Spring Boot and how does it manage the lifecycle of beans?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

The IoC (Inversion of Control) container is the core of Spring Framework that manages object creation, configuration, and lifecycle. In Spring Boot, the ApplicationContext serves as the IoC container.

**Key Responsibilities:**
1. **Bean Creation**: Instantiates objects based on configuration
2. **Dependency Injection**: Injects dependencies into beans
3. **Lifecycle Management**: Manages bean initialization and destruction
4. **Configuration**: Applies configuration metadata to beans

### Bean Lifecycle Phases:

```
Bean Definition → Instantiation → Populate Properties → 
Initialize → Ready for Use → Destroy
```

### Code Example:

```java
// Bean Lifecycle Demonstration
@Component
public class DatabaseConnectionManager implements InitializingBean, DisposableBean {
    
    private Connection connection;
    
    @Value("${database.url}")
    private String databaseUrl;
    
    @Value("${database.username}")
    private String username;
    
    @Value("${database.password}")
    private String password;
    
    // Constructor
    public DatabaseConnectionManager() {
        System.out.println("1. Constructor called");
    }
    
    // Property injection happens here automatically
    
    // Post-construct method (after properties are set)
    @PostConstruct
    public void initializeConnection() {
        System.out.println("2. @PostConstruct - Initializing database connection");
        // Initialize database connection
        try {
            this.connection = DriverManager.getConnection(databaseUrl, username, password);
            System.out.println("Database connection established");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to establish database connection", e);
        }
    }
    
    // InitializingBean interface method
    @Override
    public void afterPropertiesSet() throws Exception {
        System.out.println("3. afterPropertiesSet() called");
        // Additional initialization logic
    }
    
    // Custom init method (configured via @Bean annotation)
    public void customInit() {
        System.out.println("4. Custom init method called");
    }
    
    // Business method
    public void executeQuery(String sql) {
        if (connection != null) {
            System.out.println("Executing query: " + sql);
            // Execute query logic
        }
    }
    
    // Pre-destroy method
    @PreDestroy
    public void cleanup() {
        System.out.println("5. @PreDestroy - Cleaning up resources");
        if (connection != null) {
            try {
                connection.close();
                System.out.println("Database connection closed");
            } catch (SQLException e) {
                System.err.println("Error closing database connection: " + e.getMessage());
            }
        }
    }
    
    // DisposableBean interface method
    @Override
    public void destroy() throws Exception {
        System.out.println("6. destroy() method called");
        // Additional cleanup logic
    }
    
    // Custom destroy method
    public void customDestroy() {
        System.out.println("7. Custom destroy method called");
    }
}

// Configuration class demonstrating bean definition
@Configuration
public class DatabaseConfig {
    
    @Bean(initMethod = "customInit", destroyMethod = "customDestroy")
    @Scope("singleton") // Default scope
    public DatabaseConnectionManager databaseManager() {
        return new DatabaseConnectionManager();
    }
    
    // Conditional bean creation
    @Bean
    @ConditionalOnProperty(name = "cache.enabled", havingValue = "true")
    public CacheManager cacheManager() {
        return new SimpleCacheManager();
    }
    
    // Bean with dependencies
    @Bean
    public UserService userService(DatabaseConnectionManager dbManager, 
                                 @Qualifier("primaryCache") CacheManager cacheManager) {
        return new UserService(dbManager, cacheManager);
    }
}

// ApplicationContext usage
@Component
public class ApplicationContextDemo implements ApplicationContextAware {
    
    private ApplicationContext applicationContext;
    
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
    
    public void demonstrateContainerFeatures() {
        // Get bean by name
        DatabaseConnectionManager dbManager = 
            applicationContext.getBean("databaseConnectionManager", DatabaseConnectionManager.class);
        
        // Get bean by type
        UserService userService = applicationContext.getBean(UserService.class);
        
        // Check if bean exists
        boolean hasEmailService = applicationContext.containsBean("emailService");
        
        // Get all beans of a type
        Map<String, EmailService> emailServices = 
            applicationContext.getBeansOfType(EmailService.class);
        
        // Get bean definition names
        String[] beanNames = applicationContext.getBeanDefinitionNames();
        System.out.println("Total beans: " + beanNames.length);
        
        // Environment access
        Environment environment = applicationContext.getEnvironment();
        String activeProfile = String.join(",", environment.getActiveProfiles());
        System.out.println("Active profiles: " + activeProfile);
    }
}

// Bean Factory Post Processor (Advanced)
@Component
public class CustomBeanFactoryPostProcessor implements BeanFactoryPostProcessor {
    
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) 
            throws BeansException {
        System.out.println("BeanFactoryPostProcessor: Modifying bean definitions");
        
        // Modify bean definitions before instantiation
        BeanDefinition userServiceDef = beanFactory.getBeanDefinition("userService");
        userServiceDef.setScope("prototype");
    }
}

// Bean Post Processor (Advanced)
@Component
public class CustomBeanPostProcessor implements BeanPostProcessor {
    
    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) 
            throws BeansException {
        if (bean instanceof DatabaseConnectionManager) {
            System.out.println("BeanPostProcessor: Before initialization of " + beanName);
        }
        return bean;
    }
    
    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) 
            throws BeansException {
        if (bean instanceof DatabaseConnectionManager) {
            System.out.println("BeanPostProcessor: After initialization of " + beanName);
        }
        return bean;
    }
}
```

### Container Events:

```java
// Application Events
@Component
public class ApplicationEventListener {
    
    @EventListener
    public void handleContextRefreshed(ContextRefreshedEvent event) {
        System.out.println("Application context refreshed");
    }
    
    @EventListener
    public void handleContextStarted(ContextStartedEvent event) {
        System.out.println("Application context started");
    }
    
    @EventListener
    public void handleContextStopped(ContextStoppedEvent event) {
        System.out.println("Application context stopped");
    }
    
    @EventListener
    public void handleContextClosed(ContextClosedEvent event) {
        System.out.println("Application context closed");
    }
}

// Custom Application Event
public class UserRegistrationEvent extends ApplicationEvent {
    private final String username;
    private final String email;
    
    public UserRegistrationEvent(Object source, String username, String email) {
        super(source);
        this.username = username;
        this.email = email;
    }
    
    // Getters
    public String getUsername() { return username; }
    public String getEmail() { return email; }
}

// Event Publisher
@Service
public class UserRegistrationService {
    
    private final ApplicationEventPublisher eventPublisher;
    
    public UserRegistrationService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }
    
    public void registerUser(String username, String email) {
        // Registration logic
        System.out.println("Registering user: " + username);
        
        // Publish event
        UserRegistrationEvent event = new UserRegistrationEvent(this, username, email);
        eventPublisher.publishEvent(event);
    }
}

// Event Listener
@Component
public class UserRegistrationEventListener {
    
    @EventListener
    @Async
    public void handleUserRegistration(UserRegistrationEvent event) {
        System.out.println("Sending welcome email to: " + event.getEmail());
        // Send welcome email logic
    }
}
```

### Follow-up Questions:
- What is the difference between BeanFactory and ApplicationContext?
- How do you create a custom ApplicationContext?
- What are the different types of ApplicationContext implementations?

---

## 2.3 Bean Lifecycle and Scopes

### Question:
**Explain the different bean scopes in Spring Boot and when to use each one. How does bean lifecycle work with different scopes?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot supports several bean scopes that determine how and when beans are created and managed:

**Bean Scopes:**

1. **Singleton** (Default) - One instance per Spring container
2. **Prototype** - New instance every time requested
3. **Request** - One instance per HTTP request (Web applications)
4. **Session** - One instance per HTTP session (Web applications)
5. **Application** - One instance per ServletContext (Web applications)
6. **WebSocket** - One instance per WebSocket session

### Code Example:

```java
// Singleton Scope (Default)
@Component
@Scope("singleton") // or @Scope(ConfigurableBeanFactory.SCOPE_SINGLETON)
public class DatabaseConnectionPool {
    
    private final List<Connection> connections = new ArrayList<>();
    private static int instanceCount = 0;
    
    public DatabaseConnectionPool() {
        instanceCount++;
        System.out.println("DatabaseConnectionPool instance created. Count: " + instanceCount);
        initializePool();
    }
    
    private void initializePool() {
        // Initialize connection pool
        for (int i = 0; i < 10; i++) {
            // connections.add(createConnection());
        }
    }
    
    public Connection getConnection() {
        // Return available connection
        return connections.isEmpty() ? null : connections.get(0);
    }
}

// Prototype Scope
@Component
@Scope("prototype") // or @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class EmailMessage {
    
    private String to;
    private String subject;
    private String body;
    private LocalDateTime createdAt;
    private static int instanceCount = 0;
    
    public EmailMessage() {
        instanceCount++;
        this.createdAt = LocalDateTime.now();
        System.out.println("EmailMessage instance created. Count: " + instanceCount);
    }
    
    // Getters and setters
    public String getTo() { return to; }
    public void setTo(String to) { this.to = to; }
    
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
}

// Request Scope (Web applications)
@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class RequestContext {
    
    private String requestId;
    private String userAgent;
    private LocalDateTime requestTime;
    
    @PostConstruct
    public void initialize() {
        this.requestId = UUID.randomUUID().toString();
        this.requestTime = LocalDateTime.now();
        System.out.println("RequestContext created for request: " + requestId);
    }
    
    @PreDestroy
    public void cleanup() {
        System.out.println("RequestContext destroyed for request: " + requestId);
    }
    
    // Getters and setters
    public String getRequestId() { return requestId; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public LocalDateTime getRequestTime() { return requestTime; }
}

// Session Scope (Web applications)
@Component
@Scope(value = WebApplicationContext.SCOPE_SESSION, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class UserSession {
    
    private String sessionId;
    private String username;
    private LocalDateTime loginTime;
    private Map<String, Object> attributes = new HashMap<>();
    
    @PostConstruct
    public void initialize() {
        this.sessionId = UUID.randomUUID().toString();
        this.loginTime = LocalDateTime.now();
        System.out.println("UserSession created: " + sessionId);
    }
    
    @PreDestroy
    public void cleanup() {
        System.out.println("UserSession destroyed: " + sessionId);
    }
    
    public void setAttribute(String key, Object value) {
        attributes.put(key, value);
    }
    
    public Object getAttribute(String key) {
        return attributes.get(key);
    }
    
    // Getters and setters
    public String getSessionId() { return sessionId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public LocalDateTime getLoginTime() { return loginTime; }
}

// Application Scope
@Component
@Scope(value = WebApplicationContext.SCOPE_APPLICATION, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class ApplicationMetrics {
    
    private final AtomicLong requestCount = new AtomicLong(0);
    private final AtomicLong errorCount = new AtomicLong(0);
    private final LocalDateTime startTime;
    
    public ApplicationMetrics() {
        this.startTime = LocalDateTime.now();
        System.out.println("ApplicationMetrics created at: " + startTime);
    }
    
    public void incrementRequestCount() {
        requestCount.incrementAndGet();
    }
    
    public void incrementErrorCount() {
        errorCount.incrementAndGet();
    }
    
    public long getRequestCount() { return requestCount.get(); }
    public long getErrorCount() { return errorCount.get(); }
    public LocalDateTime getStartTime() { return startTime; }
}

// Service demonstrating scope usage
@Service
public class ScopeDemo {
    
    private final ApplicationContext applicationContext;
    
    public ScopeDemo(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }
    
    public void demonstrateScopes() {
        // Singleton - same instance every time
        DatabaseConnectionPool pool1 = applicationContext.getBean(DatabaseConnectionPool.class);
        DatabaseConnectionPool pool2 = applicationContext.getBean(DatabaseConnectionPool.class);
        System.out.println("Singleton same instance: " + (pool1 == pool2)); // true
        
        // Prototype - different instance every time
        EmailMessage msg1 = applicationContext.getBean(EmailMessage.class);
        EmailMessage msg2 = applicationContext.getBean(EmailMessage.class);
        System.out.println("Prototype different instance: " + (msg1 != msg2)); // true
    }
}

// Controller demonstrating web scopes
@RestController
@RequestMapping("/api/scope-demo")
public class ScopeController {
    
    private final RequestContext requestContext;
    private final UserSession userSession;
    private final ApplicationMetrics applicationMetrics;
    
    public ScopeController(RequestContext requestContext, 
                          UserSession userSession,
                          ApplicationMetrics applicationMetrics) {
        this.requestContext = requestContext;
        this.userSession = userSession;
        this.applicationMetrics = applicationMetrics;
    }
    
    @GetMapping("/request-info")
    public ResponseEntity<Map<String, Object>> getRequestInfo(HttpServletRequest request) {
        applicationMetrics.incrementRequestCount();
        
        requestContext.setUserAgent(request.getHeader("User-Agent"));
        
        Map<String, Object> info = new HashMap<>();
        info.put("requestId", requestContext.getRequestId());
        info.put("requestTime", requestContext.getRequestTime());
        info.put("userAgent", requestContext.getUserAgent());
        info.put("sessionId", userSession.getSessionId());
        info.put("totalRequests", applicationMetrics.getRequestCount());
        
        return ResponseEntity.ok(info);
    }
    
    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestParam String username) {
        userSession.setUsername(username);
        userSession.setAttribute("loginTime", LocalDateTime.now());
        
        return ResponseEntity.ok("Logged in as: " + username);
    }
    
    @GetMapping("/session-info")
    public ResponseEntity<Map<String, Object>> getSessionInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("sessionId", userSession.getSessionId());
        info.put("username", userSession.getUsername());
        info.put("loginTime", userSession.getLoginTime());
        
        return ResponseEntity.ok(info);
    }
}

// Custom Scope Implementation
public class ThreadLocalScope implements Scope {
    
    private final ThreadLocal<Map<String, Object>> threadLocal = new ThreadLocal<Map<String, Object>>() {
        @Override
        protected Map<String, Object> initialValue() {
            return new HashMap<>();
        }
    };
    
    @Override
    public Object get(String name, ObjectFactory<?> objectFactory) {
        Map<String, Object> scope = threadLocal.get();
        Object object = scope.get(name);
        if (object == null) {
            object = objectFactory.getObject();
            scope.put(name, object);
        }
        return object;
    }
    
    @Override
    public Object remove(String name) {
        Map<String, Object> scope = threadLocal.get();
        return scope.remove(name);
    }
    
    @Override
    public void registerDestructionCallback(String name, Runnable callback) {
        // Register destruction callback
    }
    
    @Override
    public Object resolveContextualObject(String key) {
        return null;
    }
    
    @Override
    public String getConversationId() {
        return Thread.currentThread().getName();
    }
}

// Register custom scope
@Configuration
public class CustomScopeConfig implements BeanFactoryPostProcessor {
    
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) 
            throws BeansException {
        beanFactory.registerScope("thread", new ThreadLocalScope());
    }
}

// Using custom scope
@Component
@Scope("thread")
public class ThreadLocalBean {
    private final String threadName;
    
    public ThreadLocalBean() {
        this.threadName = Thread.currentThread().getName();
        System.out.println("ThreadLocalBean created in thread: " + threadName);
    }
    
    public String getThreadName() {
        return threadName;
    }
}
```

### Scope Comparison Table:

| Scope | Lifecycle | Use Case | Thread Safety |
|-------|-----------|----------|---------------|
| Singleton | Application lifetime | Stateless services, configuration | Must be thread-safe |
| Prototype | Per request | Stateful objects, commands | No sharing, no concern |
| Request | HTTP request | Request-specific data | Single thread per request |
| Session | HTTP session | User-specific data | Single user, multiple requests |
| Application | ServletContext | Application-wide data | Must be thread-safe |

### Follow-up Questions:
- What happens when you inject a prototype bean into a singleton bean?
- How does Spring handle circular dependencies with different scopes?
- What is the purpose of proxyMode in scoped beans?

---

*This completes pages 21-25 of Chapter 2. The chapter continues with component scanning, configuration classes, profiles, property binding, conditional annotations, and Spring Boot events.*

## 2.4 Component Scanning and Stereotypes

### Question:
**How does component scanning work in Spring Boot and what are the different stereotype annotations available?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Component scanning is the process by which Spring automatically detects and registers beans in the application context. Spring Boot uses the `@ComponentScan` annotation (included in `@SpringBootApplication`) to scan for components.

**Stereotype Annotations:**

1. **@Component** - Generic stereotype for any Spring-managed component
2. **@Service** - Business logic layer
3. **@Repository** - Data access layer
4. **@Controller** - Presentation layer (MVC controllers)
5. **@RestController** - RESTful web services
6. **@Configuration** - Configuration classes

### Code Example:

```java
// Main Application Class - Enables component scanning
@SpringBootApplication // Includes @ComponentScan
public class EcommerceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }
}

// Generic Component
@Component
public class EmailValidator {
    
    public boolean isValidEmail(String email) {
        return email != null && email.contains("@") && email.contains(".");
    }
}

// Service Layer
@Service
@Transactional
public class OrderService {
    
    private final OrderRepository orderRepository;
    private final EmailValidator emailValidator;
    private final PaymentService paymentService;
    
    public OrderService(OrderRepository orderRepository, 
                       EmailValidator emailValidator,
                       PaymentService paymentService) {
        this.orderRepository = orderRepository;
        this.emailValidator = emailValidator;
        this.paymentService = paymentService;
    }
    
    public Order createOrder(OrderRequest request) {
        // Validate email
        if (!emailValidator.isValidEmail(request.getCustomerEmail())) {
            throw new IllegalArgumentException("Invalid email address");
        }
        
        // Create order
        Order order = new Order();
        order.setCustomerEmail(request.getCustomerEmail());
        order.setTotalAmount(request.getTotalAmount());
        order.setStatus("PENDING");
        
        // Process payment
        PaymentResult paymentResult = paymentService.processPayment(
            request.getPaymentDetails(), request.getTotalAmount());
        
        if (paymentResult.isSuccessful()) {
            order.setStatus("CONFIRMED");
        } else {
            order.setStatus("PAYMENT_FAILED");
        }
        
        return orderRepository.save(order);
    }
    
    public List<Order> getOrdersByCustomer(String customerEmail) {
        return orderRepository.findByCustomerEmail(customerEmail);
    }
}

// Repository Layer
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByCustomerEmail(String customerEmail);
    List<Order> findByStatus(String status);
    
    @Query("SELECT o FROM Order o WHERE o.totalAmount > :amount")
    List<Order> findHighValueOrders(@Param("amount") BigDecimal amount);
}

// Custom Repository Implementation
@Repository
public class CustomOrderRepositoryImpl {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    public List<Order> findOrdersWithComplexCriteria(OrderSearchCriteria criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Order> query = cb.createQuery(Order.class);
        Root<Order> root = query.from(Order.class);
        
        List<Predicate> predicates = new ArrayList<>();
        
        if (criteria.getCustomerEmail() != null) {
            predicates.add(cb.equal(root.get("customerEmail"), criteria.getCustomerEmail()));
        }
        
        if (criteria.getMinAmount() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("totalAmount"), criteria.getMinAmount()));
        }
        
        if (criteria.getStatus() != null) {
            predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
        }
        
        query.where(predicates.toArray(new Predicate[0]));
        
        return entityManager.createQuery(query).getResultList();
    }
}

// Controller Layer
@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
public class OrderController {
    
    private final OrderService orderService;
    
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }
    
    @PostMapping
    public ResponseEntity<Order> createOrder(@Valid @RequestBody OrderRequest request) {
        Order order = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }
    
    @GetMapping("/customer/{email}")
    public ResponseEntity<List<Order>> getOrdersByCustomer(@PathVariable String email) {
        List<Order> orders = orderService.getOrdersByCustomer(email);
        return ResponseEntity.ok(orders);
    }
}

// Configuration Class
@Configuration
@EnableJpaRepositories(basePackages = "com.example.repository")
@EnableTransactionManagement
public class DatabaseConfig {
    
    @Bean
    @Primary
    public DataSource primaryDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:mysql://localhost:3306/ecommerce");
        config.setUsername("user");
        config.setPassword("password");
        config.setMaximumPoolSize(20);
        return new HikariDataSource(config);
    }
    
    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}

// Custom Component Scanning Configuration
@Configuration
@ComponentScan(
    basePackages = {"com.example.service", "com.example.component"},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ANNOTATION, 
        classes = {Controller.class}
    ),
    includeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, 
        classes = {SpecialService.class}
    )
)
public class CustomScanConfig {
    // Custom scanning configuration
}

// Conditional Component
@Component
@ConditionalOnProperty(name = "feature.email.enabled", havingValue = "true")
public class EmailNotificationService {
    
    public void sendNotification(String email, String message) {
        System.out.println("Sending email to: " + email);
        // Email sending logic
    }
}

// Profile-specific Component
@Component
@Profile("production")
public class ProductionEmailService implements EmailService {
    
    @Override
    public void sendEmail(String to, String subject, String body) {
        // Production email implementation
        System.out.println("Sending production email to: " + to);
    }
}

@Component
@Profile("development")
public class DevelopmentEmailService implements EmailService {
    
    @Override
    public void sendEmail(String to, String subject, String body) {
        // Development email implementation (maybe just logging)
        System.out.println("DEV: Would send email to: " + to + " with subject: " + subject);
    }
}

// Component with Lazy Initialization
@Component
@Lazy
public class HeavyResourceComponent {
    
    public HeavyResourceComponent() {
        System.out.println("HeavyResourceComponent initialized - this is expensive!");
        // Simulate expensive initialization
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    public void doHeavyWork() {
        System.out.println("Doing heavy work...");
    }
}
```

### Advanced Component Scanning:

```java
// Custom Filter for Component Scanning
public class CustomTypeFilter implements TypeFilter {
    
    @Override
    public boolean match(MetadataReader metadataReader, 
                        MetadataReaderFactory metadataReaderFactory) throws IOException {
        
        ClassMetadata classMetadata = metadataReader.getClassMetadata();
        String className = classMetadata.getClassName();
        
        // Only include classes that end with "ServiceImpl"
        return className.endsWith("ServiceImpl");
    }
}

// Using Custom Filter
@Configuration
@ComponentScan(
    basePackages = "com.example",
    includeFilters = @ComponentScan.Filter(
        type = FilterType.CUSTOM,
        classes = CustomTypeFilter.class
    )
)
public class CustomFilterConfig {
}

// Bean Name Generator
public class CustomBeanNameGenerator implements BeanNameGenerator {
    
    @Override
    public String generateBeanName(BeanDefinition definition, BeanDefinitionRegistry registry) {
        String className = definition.getBeanClassName();
        if (className != null) {
            String shortName = ClassUtils.getShortName(className);
            return "custom_" + Introspector.decapitalize(shortName);
        }
        return null;
    }
}

// Using Custom Bean Name Generator
@Configuration
@ComponentScan(
    basePackages = "com.example",
    nameGenerator = CustomBeanNameGenerator.class
)
public class CustomNamingConfig {
}
```

### Follow-up Questions:
- How do you exclude specific packages from component scanning?
- What is the difference between @Component and @Bean?
- How does Spring Boot handle component scanning in modular applications?

---

## 2.5 Configuration Classes and @Bean

### Question:
**Explain the difference between @Component and @Bean annotations. When and how do you use @Configuration classes?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

**@Component vs @Bean:**

- **@Component**: Class-level annotation for auto-detection during classpath scanning
- **@Bean**: Method-level annotation in @Configuration classes for explicit bean definition

**@Configuration classes** are used to define beans programmatically and provide more control over bean creation.

### Code Example:

```java
// Configuration Class
@Configuration
@EnableWebSecurity
@EnableJpaRepositories
public class ApplicationConfig {
    
    // Simple Bean Definition
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    // Bean with Dependencies
    @Bean
    public UserService userService(UserRepository userRepository, 
                                  PasswordEncoder passwordEncoder) {
        return new UserService(userRepository, passwordEncoder);
    }
    
    // Conditional Bean
    @Bean
    @ConditionalOnProperty(name = "cache.type", havingValue = "redis")
    public CacheManager redisCacheManager() {
        RedisCacheManager.Builder builder = RedisCacheManager
            .RedisCacheManagerBuilder
            .fromConnectionFactory(redisConnectionFactory())
            .cacheDefaults(cacheConfiguration());
        
        return builder.build();
    }
    
    @Bean
    @ConditionalOnProperty(name = "cache.type", havingValue = "memory", matchIfMissing = true)
    public CacheManager memoryCacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        cacheManager.setCaches(Arrays.asList(
            new ConcurrentMapCache("users"),
            new ConcurrentMapCache("products"),
            new ConcurrentMapCache("orders")
        ));
        return cacheManager;
    }
    
    // Primary Bean
    @Bean
    @Primary
    public EmailService primaryEmailService() {
        return new SmtpEmailService();
    }
    
    @Bean
    @Qualifier("backup")
    public EmailService backupEmailService() {
        return new SendGridEmailService();
    }
    
    // Bean with Custom Name
    @Bean(name = "customDataSource")
    public DataSource dataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:mysql://localhost:3306/mydb");
        config.setUsername("user");
        config.setPassword("password");
        config.setMaximumPoolSize(20);
        config.setMinimumIdle(5);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);
        
        return new HikariDataSource(config);
    }
    
    // Bean with Init and Destroy Methods
    @Bean(initMethod = "initialize", destroyMethod = "cleanup")
    public ConnectionPoolManager connectionPoolManager() {
        return new ConnectionPoolManager();
    }
    
    // Bean with Scope
    @Bean
    @Scope("prototype")
    public ShoppingCart shoppingCart() {
        return new ShoppingCart();
    }
    
    // Lazy Bean
    @Bean
    @Lazy
    public ExpensiveService expensiveService() {
        return new ExpensiveService();
    }
}

// Multiple Configuration Classes
@Configuration
@Profile("development")
public class DevelopmentConfig {
    
    @Bean
    public DataSource devDataSource() {
        return new EmbeddedDatabaseBuilder()
            .setType(EmbeddedDatabaseType.H2)
            .addScript("schema.sql")
            .addScript("test-data.sql")
            .build();
    }
    
    @Bean
    public EmailService devEmailService() {
        return new MockEmailService(); // For testing
    }
}

@Configuration
@Profile("production")
public class ProductionConfig {
    
    @Bean
    public DataSource prodDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(System.getenv("DATABASE_URL"));
        config.setUsername(System.getenv("DATABASE_USERNAME"));
        config.setPassword(System.getenv("DATABASE_PASSWORD"));
        config.setMaximumPoolSize(50);
        return new HikariDataSource(config);
    }
    
    @Bean
    public EmailService prodEmailService() {
        return new SmtpEmailService();
    }
}

// Configuration with External Properties
@Configuration
@ConfigurationProperties(prefix = "app.security")
public class SecurityConfig {
    
    private String jwtSecret;
    private long jwtExpiration;
    private boolean enableCsrf;
    
    @Bean
    public JwtTokenProvider jwtTokenProvider() {
        return new JwtTokenProvider(jwtSecret, jwtExpiration);
    }
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(authz -> authz
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        
        if (!enableCsrf) {
            http.csrf(csrf -> csrf.disable());
        }
        
        return http.build();
    }
    
    // Getters and setters
    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
    
    public long getJwtExpiration() { return jwtExpiration; }
    public void setJwtExpiration(long jwtExpiration) { this.jwtExpiration = jwtExpiration; }
    
    public boolean isEnableCsrf() { return enableCsrf; }
    public void setEnableCsrf(boolean enableCsrf) { this.enableCsrf = enableCsrf; }
}

// Import Configuration
@Configuration
@Import({DatabaseConfig.class, SecurityConfig.class, CacheConfig.class})
public class MainConfig {
    
    @Bean
    public ApplicationEventPublisher applicationEventPublisher() {
        return new SimpleApplicationEventMulticaster();
    }
}

// Configuration with Bean Validation
@Configuration
@Validated
public class ValidatedConfig {
    
    @Bean
    public DatabaseConnection databaseConnection(
            @Value("${database.url}") @NotBlank String url,
            @Value("${database.username}") @NotBlank String username,
            @Value("${database.password}") @NotBlank String password,
            @Value("${database.pool.size}") @Min(1) @Max(100) int poolSize) {
        
        return new DatabaseConnection(url, username, password, poolSize);
    }
}

// Conditional Configuration
@Configuration
@ConditionalOnClass(RedisTemplate.class)
@ConditionalOnProperty(name = "spring.redis.host")
public class RedisConfig {
    
    @Bean
    public RedisConnectionFactory redisConnectionFactory(
            @Value("${spring.redis.host}") String host,
            @Value("${spring.redis.port}") int port) {
        
        LettuceConnectionFactory factory = new LettuceConnectionFactory(host, port);
        factory.setValidateConnection(true);
        return factory;
    }
    
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
}

// Factory Bean Configuration
@Configuration
public class FactoryBeanConfig {
    
    @Bean
    public FactoryBean<ComplexObject> complexObjectFactory() {
        return new FactoryBean<ComplexObject>() {
            @Override
            public ComplexObject getObject() throws Exception {
                ComplexObject obj = new ComplexObject();
                obj.setProperty1("value1");
                obj.setProperty2("value2");
                obj.initialize();
                return obj;
            }
            
            @Override
            public Class<?> getObjectType() {
                return ComplexObject.class;
            }
            
            @Override
            public boolean isSingleton() {
                return true;
            }
        };
    }
}

// Configuration with Method Injection
@Configuration
public class MethodInjectionConfig {
    
    @Bean
    @Scope("prototype")
    public Command createCommand() {
        return new Command();
    }
    
    @Bean
    public CommandManager commandManager() {
        return new CommandManager() {
            @Override
            protected Command createCommand() {
                return MethodInjectionConfig.this.createCommand();
            }
        };
    }
}
```

### Configuration Best Practices:

```java
// Modular Configuration
@Configuration
public class WebConfig implements WebMvcConfigurer {
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:3000")
            .allowedMethods("GET", "POST", "PUT", "DELETE")
            .allowedHeaders("*")
            .allowCredentials(true);
    }
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoggingInterceptor())
            .addPathPatterns("/api/**")
            .excludePathPatterns("/api/public/**");
    }
    
    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.setRequestFactory(new HttpComponentsClientHttpRequestFactory());
        return restTemplate;
    }
}

// Configuration Properties Binding
@Configuration
@EnableConfigurationProperties({DatabaseProperties.class, CacheProperties.class})
public class PropertiesConfig {
    
    @Bean
    public DataSource dataSource(DatabaseProperties dbProps) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(dbProps.getUrl());
        config.setUsername(dbProps.getUsername());
        config.setPassword(dbProps.getPassword());
        config.setMaximumPoolSize(dbProps.getPool().getMaxSize());
        config.setMinimumIdle(dbProps.getPool().getMinIdle());
        return new HikariDataSource(config);
    }
}

@ConfigurationProperties(prefix = "app.database")
public class DatabaseProperties {
    private String url;
    private String username;
    private String password;
    private Pool pool = new Pool();
    
    public static class Pool {
        private int maxSize = 10;
        private int minIdle = 5;
        
        // Getters and setters
        public int getMaxSize() { return maxSize; }
        public void setMaxSize(int maxSize) { this.maxSize = maxSize; }
        
        public int getMinIdle() { return minIdle; }
        public void setMinIdle(int minIdle) { this.minIdle = minIdle; }
    }
    
    // Getters and setters
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public Pool getPool() { return pool; }
    public void setPool(Pool pool) { this.pool = pool; }
}
```

### Follow-up Questions:
- How do you handle circular dependencies in @Configuration classes?
- What is the difference between @Configuration and @Component for defining beans?
- How does Spring Boot process @Configuration classes during startup?

---

## 2.6 Profiles and Environment-Specific Configuration

### Question:
**How do you manage different configurations for different environments (dev, test, prod) using Spring Boot profiles?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot profiles provide a way to segregate parts of your application configuration and make it available only in certain environments. This allows you to have different configurations for development, testing, and production environments.

### Code Example:

```java
// Profile-specific Configuration Classes
@Configuration
@Profile("development")
public class DevelopmentConfig {
    
    @Bean
    @Primary
    public DataSource developmentDataSource() {
        return new EmbeddedDatabaseBuilder()
            .setType(EmbeddedDatabaseType.H2)
            .setName("devdb")
            .addScript("classpath:schema.sql")
            .addScript("classpath:dev-data.sql")
            .build();
    }
    
    @Bean
    public EmailService developmentEmailService() {
        return new MockEmailService();
    }
    
    @Bean
    public CacheManager developmentCacheManager() {
        return new ConcurrentMapCacheManager("users", "products");
    }
}

@Configuration
@Profile("test")
public class TestConfig {
    
    @Bean
    @Primary
    public DataSource testDataSource() {
        return new EmbeddedDatabaseBuilder()
            .setType(EmbeddedDatabaseType.H2)
            .setName("testdb")
            .addScript("classpath:schema.sql")
            .addScript("classpath:test-data.sql")
            .build();
    }
    
    @Bean
    public EmailService testEmailService() {
        return new MockEmailService();
    }
}

@Configuration
@Profile("production")
public class ProductionConfig {
    
    @Bean
    @Primary
    public DataSource productionDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(System.getenv("DATABASE_URL"));
        config.setUsername(System.getenv("DATABASE_USERNAME"));
        config.setPassword(System.getenv("DATABASE_PASSWORD"));
        config.setMaximumPoolSize(50);
        config.setMinimumIdle(10);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);
        config.setLeakDetectionThreshold(60000);
        return new HikariDataSource(config);
    }
    
    @Bean
    public EmailService productionEmailService() {
        return new SmtpEmailService();
    }
    
    @Bean
    public CacheManager productionCacheManager() {
        RedisCacheManager.Builder builder = RedisCacheManager
            .RedisCacheManagerBuilder
            .fromConnectionFactory(redisConnectionFactory())
            .cacheDefaults(cacheConfiguration());
        return builder.build();
    }
}

// Multiple Profiles
@Configuration
@Profile({"development", "test"})
public class NonProductionConfig {
    
    @Bean
    public DebugService debugService() {
        return new DebugService();
    }
    
    @Bean
    public MockExternalService mockExternalService() {
        return new MockExternalService();
    }
}

// Profile Expressions
@Configuration
@Profile("!production") // Not production
public class NonProductionSecurityConfig {
    
    @Bean
    public SecurityFilterChain devSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(authz -> authz.anyRequest().permitAll())
            .csrf(csrf -> csrf.disable())
            .build();
    }
}

@Configuration
@Profile("production & cloud") // Production AND cloud
public class CloudProductionConfig {
    
    @Bean
    public CloudStorageService cloudStorageService() {
        return new S3StorageService();
    }
}

// Component with Profile
@Service
@Profile("development")
public class DevelopmentUserService implements UserService {
    
    @Override
    public User createUser(UserRequest request) {
        System.out.println("DEV: Creating user - " + request.getUsername());
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword("dev-password"); // Simplified for development
        return user;
    }
}

@Service
@Profile("production")
public class ProductionUserService implements UserService {
    
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final EmailService emailService;
    
    public ProductionUserService(PasswordEncoder passwordEncoder,
                               UserRepository userRepository,
                               EmailService emailService) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }
    
    @Override
    public User createUser(UserRequest request) {
        // Full validation and security for production
        validateUserRequest(request);
        
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setCreatedAt(LocalDateTime.now());
        user.setActive(false); // Requires email verification
        
        User savedUser = userRepository.save(user);
        
        // Send verification email
        emailService.sendVerificationEmail(savedUser.getEmail(), 
            generateVerificationToken(savedUser));
        
        return savedUser;
    }
    
    private void validateUserRequest(UserRequest request) {
        // Complex validation logic
        if (request.getUsername() == null || request.getUsername().length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters");
        }
        // More validation...
    }
    
    private String generateVerificationToken(User user) {
        // Generate secure verification token
        return UUID.randomUUID().toString();
    }
}

// Profile-specific Properties
@Component
public class ProfileAwareService {
    
    @Value("${app.feature.advanced-analytics:false}")
    private boolean advancedAnalyticsEnabled;
    
    @Value("${app.cache.ttl:3600}")
    private int cacheTtl;
    
    @Value("${app.external-service.url:http://localhost:8080}")
    private String externalServiceUrl;
    
    public void performAnalytics() {
        if (advancedAnalyticsEnabled) {
            System.out.println("Performing advanced analytics...");
        } else {
            System.out.println("Performing basic analytics...");
        }
    }
}

// Programmatic Profile Detection
@Component
public class ProfileDetectionService {
    
    @Autowired
    private Environment environment;
    
    public void logActiveProfiles() {
        String[] activeProfiles = environment.getActiveProfiles();
        String[] defaultProfiles = environment.getDefaultProfiles();
        
        System.out.println("Active profiles: " + Arrays.toString(activeProfiles));
        System.out.println("Default profiles: " + Arrays.toString(defaultProfiles));
        
        if (environment.acceptsProfiles(Profiles.of("development"))) {
            System.out.println("Running in development mode");
        }
        
        if (environment.acceptsProfiles(Profiles.of("production"))) {
            System.out.println("Running in production mode");
        }
    }
    
    public boolean isProductionEnvironment() {
        return environment.acceptsProfiles(Profiles.of("production"));
    }
    
    public boolean isDevelopmentEnvironment() {
        return environment.acceptsProfiles(Profiles.of("development"));
    }
}

// Conditional Profile Configuration
@Configuration
public class ConditionalProfileConfig {
    
    @Bean
    @ConditionalOnProfile("development")
    public DataInitializer developmentDataInitializer() {
        return new DataInitializer() {
            @Override
            public void initializeData() {
                System.out.println("Initializing development data...");
                // Load sample data for development
            }
        };
    }
    
    @Bean
    @ConditionalOnProfile("production")
    public DataInitializer productionDataInitializer() {
        return new DataInitializer() {
            @Override
            public void initializeData() {
                System.out.println("Initializing production data...");
                // Load minimal required data for production
            }
        };
    }
}

// Custom Profile Condition
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Conditional(OnProfileCondition.class)
public @interface ConditionalOnProfile {
    String value();
}

public class OnProfileCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String profile = (String) metadata.getAnnotationAttributes(
            ConditionalOnProfile.class.getName()).get("value");
        
        return context.getEnvironment().acceptsProfiles(Profiles.of(profile));
    }
}
```

### Application Properties by Profile:

```properties
# application.properties (default)
spring.application.name=my-application
server.port=8080
logging.level.com.example=INFO

# application-development.properties
spring.datasource.url=jdbc:h2:mem:devdb
spring.datasource.username=sa
spring.datasource.password=
spring.h2.console.enabled=true
spring.jpa.show-sql=true
logging.level.com.example=DEBUG
app.feature.advanced-analytics=false
app.cache.ttl=60
app.external-service.url=http://localhost:9090

# application-test.properties
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=create-drop
logging.level.com.example=WARN
app.feature.advanced-analytics=false
app.cache.ttl=30

# application-production.properties
spring.datasource.url=${DATABASE_URL}
spring.datasource.username=${DATABASE_USERNAME}
spring.datasource.password=${DATABASE_PASSWORD}
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
logging.level.com.example=ERROR
logging.level.org.springframework=WARN
app.feature.advanced-analytics=true
app.cache.ttl=3600
app.external-service.url=${EXTERNAL_SERVICE_URL}

# Security settings for production
server.ssl.enabled=true
server.ssl.key-store=${SSL_KEYSTORE_PATH}
server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD}
```

### YAML Configuration:

```yaml
# application.yml
spring:
  application:
    name: my-application
  profiles:
    active: development

---
# Development Profile
spring:
  config:
    activate:
      on-profile: development
  datasource:
    url: jdbc:h2:mem:devdb
    username: sa
    password: ""
  h2:
    console:
      enabled: true
  jpa:
    show-sql: true
    hibernate:
      ddl-auto: create-drop

app:
  feature:
    advanced-analytics: false
  cache:
    ttl: 60

---
# Production Profile
spring:
  config:
    activate:
      on-profile: production
  datasource:
    url: ${DATABASE_URL}
    username: ${DATABASE_USERNAME}
    password: ${DATABASE_PASSWORD}
  jpa:
    show-sql: false
    hibernate:
      ddl-auto: validate

app:
  feature:
    advanced-analytics: true
  cache:
    ttl: 3600

server:
  ssl:
    enabled: true
    key-store: ${SSL_KEYSTORE_PATH}
    key-store-password: ${SSL_KEYSTORE_PASSWORD}
```

### Activating Profiles:

```bash
# Command line
java -jar myapp.jar --spring.profiles.active=production

# Environment variable
export SPRING_PROFILES_ACTIVE=production
java -jar myapp.jar

# JVM system property
java -Dspring.profiles.active=production -jar myapp.jar

# Multiple profiles
java -jar myapp.jar --spring.profiles.active=production,cloud

# IDE configuration
-Dspring.profiles.active=development
```

### Follow-up Questions:
- How do you test profile-specific configurations?
- Can you have nested profiles or profile inheritance?
- How do you handle sensitive data in production profiles?

---

## 2.7 Property Binding and @ConfigurationProperties

### Question:
**How does @ConfigurationProperties work and what are the best practices for external configuration in Spring Boot?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

`@ConfigurationProperties` provides type-safe configuration properties binding in Spring Boot. It allows you to bind external configuration (from application.properties, YAML files, environment variables, etc.) to Java objects with validation and IDE support.

### Code Example:

```java
// Basic Configuration Properties
@ConfigurationProperties(prefix = "app.database")
@Component
public class DatabaseProperties {
    
    private String url;
    private String username;
    private String password;
    private int maxConnections = 10;
    private Duration connectionTimeout = Duration.ofSeconds(30);
    private boolean enableSsl = false;
    
    // Nested properties
    private Pool pool = new Pool();
    private Retry retry = new Retry();
    
    public static class Pool {
        private int minIdle = 5;
        private int maxIdle = 10;
        private Duration maxWait = Duration.ofMinutes(1);
        private boolean testOnBorrow = true;
        
        // Getters and setters
        public int getMinIdle() { return minIdle; }
        public void setMinIdle(int minIdle) { this.minIdle = minIdle; }
        
        public int getMaxIdle() { return maxIdle; }
        public void setMaxIdle(int maxIdle) { this.maxIdle = maxIdle; }
        
        public Duration getMaxWait() { return maxWait; }
        public void setMaxWait(Duration maxWait) { this.maxWait = maxWait; }
        
        public boolean isTestOnBorrow() { return testOnBorrow; }
        public void setTestOnBorrow(boolean testOnBorrow) { this.testOnBorrow = testOnBorrow; }
    }
    
    public static class Retry {
        private int maxAttempts = 3;
        private Duration delay = Duration.ofSeconds(1);
        private double multiplier = 2.0;
        
        // Getters and setters
        public int getMaxAttempts() { return maxAttempts; }
        public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
        
        public Duration getDelay() { return delay; }
        public void setDelay(Duration delay) { this.delay = delay; }
        
        public double getMultiplier() { return multiplier; }
        public void setMultiplier(double multiplier) { this.multiplier = multiplier; }
    }
    
    // Main class getters and setters
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public int getMaxConnections() { return maxConnections; }
    public void setMaxConnections(int maxConnections) { this.maxConnections = maxConnections; }
    
    public Duration getConnectionTimeout() { return connectionTimeout; }
    public void setConnectionTimeout(Duration connectionTimeout) { this.connectionTimeout = connectionTimeout; }
    
    public boolean isEnableSsl() { return enableSsl; }
    public void setEnableSsl(boolean enableSsl) { this.enableSsl = enableSsl; }
    
    public Pool getPool() { return pool; }
    public void setPool(Pool pool) { this.pool = pool; }
    
    public Retry getRetry() { return retry; }
    public void setRetry(Retry retry) { this.retry = retry; }
}

// Configuration Properties with Validation
@ConfigurationProperties(prefix = "app.security")
@Validated
@Component
public class SecurityProperties {
    
    @NotBlank(message = "JWT secret cannot be blank")
    @Size(min = 32, message = "JWT secret must be at least 32 characters")
    private String jwtSecret;
    
    @Min(value = 300, message = "JWT expiration must be at least 5 minutes")
    @Max(value = 86400, message = "JWT expiration cannot exceed 24 hours")
    private long jwtExpirationSeconds = 3600;
    
    @Valid
    private Cors cors = new Cors();
    
    @Valid
    private RateLimit rateLimit = new RateLimit();
    
    public static class Cors {
        @NotEmpty(message = "Allowed origins cannot be empty")
        private List<String> allowedOrigins = Arrays.asList("http://localhost:3000");
        
        @NotEmpty(message = "Allowed methods cannot be empty")
        private List<String> allowedMethods = Arrays.asList("GET", "POST", "PUT", "DELETE");
        
        private boolean allowCredentials = true;
        
        @Min(value = 0, message = "Max age cannot be negative")
        private long maxAge = 3600;
        
        // Getters and setters
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
        
        public List<String> getAllowedMethods() { return allowedMethods; }
        public void setAllowedMethods(List<String> allowedMethods) { this.allowedMethods = allowedMethods; }
        
        public boolean isAllowCredentials() { return allowCredentials; }
        public void setAllowCredentials(boolean allowCredentials) { this.allowCredentials = allowCredentials; }
        
        public long getMaxAge() { return maxAge; }
        public void setMaxAge(long maxAge) { this.maxAge = maxAge; }
    }
    
    public static class RateLimit {
        private boolean enabled = true;
        
        @Min(value = 1, message = "Requests per minute must be at least 1")
        private int requestsPerMinute = 100;
        
        @Min(value = 1, message = "Burst capacity must be at least 1")
        private int burstCapacity = 200;
        
        // Getters and setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        
        public int getRequestsPerMinute() { return requestsPerMinute; }
        public void setRequestsPerMinute(int requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }
        
        public int getBurstCapacity() { return burstCapacity; }
        public void setBurstCapacity(int burstCapacity) { this.burstCapacity = burstCapacity; }
    }
    
    // Main class getters and setters
    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
    
    public long getJwtExpirationSeconds() { return jwtExpirationSeconds; }
    public void setJwtExpirationSeconds(long jwtExpirationSeconds) { this.jwtExpirationSeconds = jwtExpirationSeconds; }
    
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    
    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }
}

// Configuration Properties with Collections and Maps
@ConfigurationProperties(prefix = "app.features")
@Component
public class FeatureProperties {
    
    private Map<String, Boolean> flags = new HashMap<>();
    private List<String> enabledModules = new ArrayList<>();
    private Set<String> adminUsers = new HashSet<>();
    
    // Complex nested structure
    private Map<String, ServiceConfig> services = new HashMap<>();
    
    public static class ServiceConfig {
        private String url;
        private int timeout = 5000;
        private boolean enabled = true;
        private Map<String, String> headers = new HashMap<>();
        
        // Getters and setters
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        
        public int getTimeout() { return timeout; }
        public void setTimeout(int timeout) { this.timeout = timeout; }
        
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        
        public Map<String, String> getHeaders() { return headers; }
        public void setHeaders(Map<String, String> headers) { this.headers = headers; }
    }
    
    // Getters and setters
    public Map<String, Boolean> getFlags() { return flags; }
    public void setFlags(Map<String, Boolean> flags) { this.flags = flags; }
    
    public List<String> getEnabledModules() { return enabledModules; }
    public void setEnabledModules(List<String> enabledModules) { this.enabledModules = enabledModules; }
    
    public Set<String> getAdminUsers() { return adminUsers; }
    public void setAdminUsers(Set<String> adminUsers) { this.adminUsers = adminUsers; }
    
    public Map<String, ServiceConfig> getServices() { return services; }
    public void setServices(Map<String, ServiceConfig> services) { this.services = services; }
}

// Configuration Properties with Constructor Binding (Immutable)
@ConfigurationProperties(prefix = "app.cache")
@ConstructorBinding
public class CacheProperties {
    
    private final String type;
    private final Duration ttl;
    private final int maxSize;
    private final RedisConfig redis;
    
    public CacheProperties(String type, Duration ttl, int maxSize, RedisConfig redis) {
        this.type = type != null ? type : "memory";
        this.ttl = ttl != null ? ttl : Duration.ofMinutes(30);
        this.maxSize = maxSize > 0 ? maxSize : 1000;
        this.redis = redis != null ? redis : new RedisConfig("localhost", 6379, null);
    }
    
    public static class RedisConfig {
        private final String host;
        private final int port;
        private final String password;
        
        public RedisConfig(String host, int port, String password) {
            this.host = host;
            this.port = port;
            this.password = password;
        }
        
        // Getters only (immutable)
        public String getHost() { return host; }
        public int getPort() { return port; }
        public String getPassword() { return password; }
    }
    
    // Getters only (immutable)
    public String getType() { return type; }
    public Duration getTtl() { return ttl; }
    public int getMaxSize() { return maxSize; }
    public RedisConfig getRedis() { return redis; }
}

// Configuration Class using @EnableConfigurationProperties
@Configuration
@EnableConfigurationProperties({
    DatabaseProperties.class,
    SecurityProperties.class,
    FeatureProperties.class,
    CacheProperties.class
})
public class ApplicationConfig {
    
    @Bean
    public DataSource dataSource(DatabaseProperties dbProps) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(dbProps.getUrl());
        config.setUsername(dbProps.getUsername());
        config.setPassword(dbProps.getPassword());
        config.setMaximumPoolSize(dbProps.getMaxConnections());
        config.setConnectionTimeout(dbProps.getConnectionTimeout().toMillis());
        config.setMinimumIdle(dbProps.getPool().getMinIdle());
        config.setMaximumPoolSize(dbProps.getPool().getMaxIdle());
        
        return new HikariDataSource(config);
    }
    
    @Bean
    public JwtTokenProvider jwtTokenProvider(SecurityProperties securityProps) {
        return new JwtTokenProvider(
            securityProps.getJwtSecret(),
            securityProps.getJwtExpirationSeconds()
        );
    }
    
    @Bean
    public CorsConfigurationSource corsConfigurationSource(SecurityProperties securityProps) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(securityProps.getCors().getAllowedOrigins());
        configuration.setAllowedMethods(securityProps.getCors().getAllowedMethods());
        configuration.setAllowCredentials(securityProps.getCors().isAllowCredentials());
        configuration.setMaxAge(securityProps.getCors().getMaxAge());
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}

// Property Conversion and Custom Converters
@Component
public class CustomPropertyConverter implements Converter<String, DatabaseType> {
    
    @Override
    public DatabaseType convert(String source) {
        try {
            return DatabaseType.valueOf(source.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid database type: " + source);
        }
    }
}

public enum DatabaseType {
    MYSQL, POSTGRESQL, H2, ORACLE
}

// Configuration Properties with Custom Converter
@ConfigurationProperties(prefix = "app.database")
@Component
public class DatabaseConfigProperties {
    
    private DatabaseType type = DatabaseType.H2;
    private String url;
    private List<DatabaseType> supportedTypes = Arrays.asList(DatabaseType.H2, DatabaseType.MYSQL);
    
    // Getters and setters
    public DatabaseType getType() { return type; }
    public void setType(DatabaseType type) { this.type = type; }
    
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    
    public List<DatabaseType> getSupportedTypes() { return supportedTypes; }
    public void setSupportedTypes(List<DatabaseType> supportedTypes) { this.supportedTypes = supportedTypes; }
}

// Relaxed Binding Examples
@ConfigurationProperties(prefix = "app.mail")
@Component
public class MailProperties {
    
    // All these property names will bind to the same field:
    // app.mail.host-name, app.mail.hostname, app.mail.hostName, APP_MAIL_HOSTNAME
    private String hostName;
    
    // app.mail.port, APP_MAIL_PORT
    private int port = 587;
    
    // app.mail.use-ssl, app.mail.useSsl, app.mail.use_ssl, APP_MAIL_USE_SSL
    private boolean useSsl = false;
    
    // Getters and setters
    public String getHostName() { return hostName; }
    public void setHostName(String hostName) { this.hostName = hostName; }
    
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    
    public boolean isUseSsl() { return useSsl; }
    public void setUseSsl(boolean useSsl) { this.useSsl = useSsl; }
}

// Profile-specific Configuration Properties
@ConfigurationProperties(prefix = "app.logging")
@Component
public class LoggingProperties {
    
    private String level = "INFO";
    private String pattern = "%d{yyyy-MM-dd HH:mm:ss} - %msg%n";
    private File file = new File();
    
    public static class File {
        private String name;
        private String maxSize = "10MB";
        private int maxHistory = 30;
        
        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getMaxSize() { return maxSize; }
        public void setMaxSize(String maxSize) { this.maxSize = maxSize; }
        
        public int getMaxHistory() { return maxHistory; }
        public void setMaxHistory(int maxHistory) { this.maxHistory = maxHistory; }
    }
    
    // Getters and setters
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    
    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }
    
    public File getFile() { return file; }
    public void setFile(File file) { this.file = file; }
}
```

### Application Properties Examples:

```properties
# application.properties

# Database Configuration
app.database.url=jdbc:mysql://localhost:3306/myapp
app.database.username=dbuser
app.database.password=dbpass
app.database.max-connections=20
app.database.connection-timeout=PT45S
app.database.enable-ssl=true

# Pool Configuration
app.database.pool.min-idle=5
app.database.pool.max-idle=15
app.database.pool.max-wait=PT2M
app.database.pool.test-on-borrow=true

# Retry Configuration
app.database.retry.max-attempts=5
app.database.retry.delay=PT2S
app.database.retry.multiplier=1.5

# Security Configuration
app.security.jwt-secret=myverylongsecretkeythatisatleast32characterslong
app.security.jwt-expiration-seconds=7200

# CORS Configuration
app.security.cors.allowed-origins=http://localhost:3000,https://myapp.com
app.security.cors.allowed-methods=GET,POST,PUT,DELETE,OPTIONS
app.security.cors.allow-credentials=true
app.security.cors.max-age=3600

# Rate Limiting
app.security.rate-limit.enabled=true
app.security.rate-limit.requests-per-minute=120
app.security.rate-limit.burst-capacity=240

# Feature Flags
app.features.flags.new-ui=true
app.features.flags.beta-features=false
app.features.enabled-modules=user-management,reporting,analytics
app.features.admin-users=admin,superuser,manager

# Service Configuration
app.features.services.payment.url=https://api.payment.com
app.features.services.payment.timeout=10000
app.features.services.payment.enabled=true
app.features.services.payment.headers.api-key=secret-key
app.features.services.payment.headers.content-type=application/json

app.features.services.notification.url=https://api.notification.com
app.features.services.notification.timeout=5000
app.features.services.notification.enabled=false

# Cache Configuration
app.cache.type=redis
app.cache.ttl=PT30M
app.cache.max-size=5000
app.cache.redis.host=localhost
app.cache.redis.port=6379
app.cache.redis.password=redispass

# Mail Configuration (Relaxed Binding Examples)
app.mail.host-name=smtp.gmail.com
app.mail.port=587
app.mail.use-ssl=true

# Logging Configuration
app.logging.level=DEBUG
app.logging.pattern=%d{ISO8601} [%thread] %-5level %logger{36} - %msg%n
app.logging.file.name=logs/application.log
app.logging.file.max-size=50MB
app.logging.file.max-history=10
```

### YAML Configuration:

```yaml
app:
  database:
    url: jdbc:postgresql://localhost:5432/myapp
    username: ${DB_USERNAME:dbuser}
    password: ${DB_PASSWORD:dbpass}
    max-connections: 25
    connection-timeout: PT1M
    enable-ssl: true
    pool:
      min-idle: 5
      max-idle: 20
      max-wait: PT3M
      test-on-borrow: true
    retry:
      max-attempts: 3
      delay: PT1S
      multiplier: 2.0
  
  security:
    jwt-secret: ${JWT_SECRET:defaultsecretkeythatisatleast32chars}
    jwt-expiration-seconds: 3600
    cors:
      allowed-origins:
        - http://localhost:3000
        - https://myapp.com
      allowed-methods:
        - GET
        - POST
        - PUT
        - DELETE
      allow-credentials: true
      max-age: 3600
    rate-limit:
      enabled: true
      requests-per-minute: 100
      burst-capacity: 200
  
  features:
    flags:
      new-ui: true
      beta-features: false
      advanced-search: true
    enabled-modules:
      - user-management
      - reporting
      - analytics
    admin-users:
      - admin
      - superuser
    services:
      payment:
        url: https://api.payment.com
        timeout: 10000
        enabled: true
        headers:
          api-key: secret-key
          content-type: application/json
      notification:
        url: https://api.notification.com
        timeout: 5000
        enabled: false
  
  cache:
    type: memory
    ttl: PT15M
    max-size: 1000
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
```

### Follow-up Questions:
- How do you handle property validation errors gracefully?
- What is the difference between @Value and @ConfigurationProperties?
- How do you implement custom property converters for complex types?

---

## 2.8 Conditional Annotations

### Question:
**Explain the different conditional annotations available in Spring Boot and how to create custom conditions.**

**Difficulty Level:** 🔴 Advanced

### Answer:

Conditional annotations in Spring Boot allow you to conditionally register beans or apply configurations based on various conditions. They provide fine-grained control over when components should be created and configured.

### Code Example:

```java
// Built-in Conditional Annotations Examples

// 1. @ConditionalOnClass - Bean created only if class is present on classpath
@Configuration
@ConditionalOnClass(RedisTemplate.class)
public class RedisConfig {
    
    @Bean
    public RedisTemplate<String, Object> redisTemplate() {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        // Configuration...
        return template;
    }
}

// 2. @ConditionalOnMissingClass - Bean created only if class is NOT present
@Configuration
@ConditionalOnMissingClass("org.springframework.data.redis.core.RedisTemplate")
public class InMemoryCacheConfig {
    
    @Bean
    public CacheManager inMemoryCacheManager() {
        return new ConcurrentMapCacheManager();
    }
}

// 3. @ConditionalOnBean - Bean created only if another bean exists
@Configuration
public class DatabaseConfig {
    
    @Bean
    @ConditionalOnBean(DataSource.class)
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
    
    @Bean
    @ConditionalOnBean(name = "primaryDataSource")
    public TransactionManager transactionManager(@Qualifier("primaryDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}

// 4. @ConditionalOnMissingBean - Bean created only if bean doesn't exist
@Configuration
public class DefaultConfig {
    
    @Bean
    @ConditionalOnMissingBean(EmailService.class)
    public EmailService defaultEmailService() {
        return new MockEmailService();
    }
    
    @Bean
    @ConditionalOnMissingBean(name = "cacheManager")
    public CacheManager defaultCacheManager() {
        return new NoOpCacheManager();
    }
}

// 5. @ConditionalOnProperty - Bean created based on property values
@Configuration
public class FeatureConfig {
    
    @Bean
    @ConditionalOnProperty(name = "app.features.analytics.enabled", havingValue = "true")
    public AnalyticsService analyticsService() {
        return new AdvancedAnalyticsService();
    }
    
    @Bean
    @ConditionalOnProperty(
        name = "app.cache.type", 
        havingValue = "redis", 
        matchIfMissing = false
    )
    public RedisCacheManager redisCacheManager() {
        return RedisCacheManager.builder(redisConnectionFactory()).build();
    }
    
    @Bean
    @ConditionalOnProperty(
        prefix = "app.security",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
    )
    public SecurityService securityService() {
        return new DefaultSecurityService();
    }
}

// 6. @ConditionalOnExpression - Bean created based on SpEL expression
@Configuration
public class ExpressionBasedConfig {
    
    @Bean
    @ConditionalOnExpression("${app.features.advanced:false} and ${app.environment} == 'production'")
    public AdvancedFeatureService advancedFeatureService() {
        return new AdvancedFeatureService();
    }
    
    @Bean
    @ConditionalOnExpression("'${spring.profiles.active}'.contains('dev') or '${spring.profiles.active}'.contains('test')")
    public MockExternalService mockExternalService() {
        return new MockExternalService();
    }
    
    @Bean
    @ConditionalOnExpression("#{systemProperties['os.name'].toLowerCase().contains('windows')}")
    public WindowsSpecificService windowsService() {
        return new WindowsSpecificService();
    }
}

// 7. @ConditionalOnProfile - Bean created for specific profiles
@Configuration
public class ProfileBasedConfig {
    
    @Bean
    @ConditionalOnProfile("development")
    public DataInitializer devDataInitializer() {
        return new DevelopmentDataInitializer();
    }
    
    @Bean
    @ConditionalOnProfile({"production", "staging"})
    public MonitoringService productionMonitoringService() {
        return new ProductionMonitoringService();
    }
    
    @Bean
    @ConditionalOnProfile("!test")
    public ExternalApiClient externalApiClient() {
        return new RealExternalApiClient();
    }
}

// 8. @ConditionalOnWebApplication - Bean created only in web applications
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class WebConfig {
    
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE"));
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class ReactiveWebConfig {
    
    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration corsConfig = new CorsConfiguration();
        corsConfig.setAllowedOriginPatterns(Arrays.asList("*"));
        corsConfig.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE"));
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);
        
        return new CorsWebFilter(source);
    }
}

// 9. @ConditionalOnNotWebApplication - Bean created only in non-web applications
@Configuration
@ConditionalOnNotWebApplication
public class BatchConfig {
    
    @Bean
    public JobLauncher jobLauncher() {
        return new SimpleJobLauncher();
    }
    
    @Bean
    public BatchProcessor batchProcessor() {
        return new DefaultBatchProcessor();
    }
}

// 10. Custom Conditional Annotations

// Custom condition for operating system
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnOperatingSystemCondition.class)
public @interface ConditionalOnOperatingSystem {
    OS value();
    
    enum OS {
        WINDOWS, LINUX, MAC, UNIX
    }
}

public class OnOperatingSystemCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnOperatingSystem.class.getName());
        
        if (attributes == null) {
            return false;
        }
        
        ConditionalOnOperatingSystem.OS requiredOS = 
            (ConditionalOnOperatingSystem.OS) attributes.get("value");
        
        String osName = System.getProperty("os.name").toLowerCase();
        
        switch (requiredOS) {
            case WINDOWS:
                return osName.contains("windows");
            case LINUX:
                return osName.contains("linux");
            case MAC:
                return osName.contains("mac");
            case UNIX:
                return osName.contains("unix") || osName.contains("linux");
            default:
                return false;
        }
    }
}

// Custom condition for feature flags
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnFeatureEnabledCondition.class)
public @interface ConditionalOnFeatureEnabled {
    String value();
    boolean defaultValue() default false;
}

public class OnFeatureEnabledCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnFeatureEnabled.class.getName());
        
        if (attributes == null) {
            return false;
        }
        
        String featureName = (String) attributes.get("value");
        boolean defaultValue = (Boolean) attributes.get("defaultValue");
        
        Environment environment = context.getEnvironment();
        String propertyName = "app.features." + featureName + ".enabled";
        
        return environment.getProperty(propertyName, Boolean.class, defaultValue);
    }
}

// Custom condition for database type
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnDatabaseTypeCondition.class)
public @interface ConditionalOnDatabaseType {
    DatabaseType[] value();
    
    enum DatabaseType {
        H2, MYSQL, POSTGRESQL, ORACLE, SQL_SERVER
    }
}

public class OnDatabaseTypeCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnDatabaseType.class.getName());
        
        if (attributes == null) {
            return false;
        }
        
        ConditionalOnDatabaseType.DatabaseType[] requiredTypes = 
            (ConditionalOnDatabaseType.DatabaseType[]) attributes.get("value");
        
        Environment environment = context.getEnvironment();
        String jdbcUrl = environment.getProperty("spring.datasource.url", "");
        
        for (ConditionalOnDatabaseType.DatabaseType type : requiredTypes) {
            if (matchesDatabase(jdbcUrl, type)) {
                return true;
            }
        }
        
        return false;
    }
    
    private boolean matchesDatabase(String jdbcUrl, ConditionalOnDatabaseType.DatabaseType type) {
        String url = jdbcUrl.toLowerCase();
        switch (type) {
            case H2:
                return url.contains(":h2:");
            case MYSQL:
                return url.contains(":mysql:");
            case POSTGRESQL:
                return url.contains(":postgresql:");
            case ORACLE:
                return url.contains(":oracle:");
            case SQL_SERVER:
                return url.contains(":sqlserver:");
            default:
                return false;
        }
    }
}

// Using Custom Conditional Annotations
@Configuration
public class CustomConditionalConfig {
    
    @Bean
    @ConditionalOnOperatingSystem(ConditionalOnOperatingSystem.OS.WINDOWS)
    public FileSystemService windowsFileSystemService() {
        return new WindowsFileSystemService();
    }
    
    @Bean
    @ConditionalOnOperatingSystem(ConditionalOnOperatingSystem.OS.LINUX)
    public FileSystemService linuxFileSystemService() {
        return new LinuxFileSystemService();
    }
    
    @Bean
    @ConditionalOnFeatureEnabled(value = "advanced-search", defaultValue = false)
    public SearchService advancedSearchService() {
        return new ElasticsearchService();
    }
    
    @Bean
    @ConditionalOnFeatureEnabled(value = "machine-learning", defaultValue = false)
    public MLService machineLearningService() {
        return new TensorFlowService();
    }
    
    @Bean
    @ConditionalOnDatabaseType({
        ConditionalOnDatabaseType.DatabaseType.MYSQL,
        ConditionalOnDatabaseType.DatabaseType.POSTGRESQL
    })
    public DatabaseOptimizer relationalDatabaseOptimizer() {
        return new RelationalDatabaseOptimizer();
    }
    
    @Bean
    @ConditionalOnDatabaseType(ConditionalOnDatabaseType.DatabaseType.H2)
    public DataInitializer h2DataInitializer() {
        return new H2DataInitializer();
    }
}

// Complex Conditional Logic
@Configuration
public class ComplexConditionalConfig {
    
    // Multiple conditions (AND logic)
    @Bean
    @ConditionalOnClass(RedisTemplate.class)
    @ConditionalOnProperty(name = "app.cache.type", havingValue = "redis")
    @ConditionalOnMissingBean(CacheManager.class)
    public CacheManager redisCacheManager() {
        return RedisCacheManager.builder(redisConnectionFactory()).build();
    }
    
    // Conditional with profile and property
    @Bean
    @ConditionalOnProfile("production")
    @ConditionalOnProperty(name = "app.monitoring.enabled", havingValue = "true", matchIfMissing = true)
    public MonitoringService productionMonitoringService() {
        return new ProductionMonitoringService();
    }
    
    // Conditional with expression combining multiple properties
    @Bean
    @ConditionalOnExpression(
        "${app.features.notifications.enabled:false} and " +
        "${app.features.notifications.email.enabled:false}"
    )
    public EmailNotificationService emailNotificationService() {
        return new EmailNotificationService();
    }
}

// Conditional Configuration Classes
@Configuration
@ConditionalOnClass(name = "org.springframework.security.config.annotation.web.configuration.EnableWebSecurity")
@ConditionalOnProperty(name = "app.security.enabled", havingValue = "true", matchIfMissing = true)
public class SecurityAutoConfiguration {
    
    @Bean
    @ConditionalOnMissingBean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    @Bean
    @ConditionalOnProperty(name = "app.security.jwt.enabled", havingValue = "true")
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter();
    }
}

// Conditional Service Implementation
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "stripe")
public class StripePaymentService implements PaymentService {
    
    @Override
    public PaymentResult processPayment(PaymentRequest request) {
        // Stripe implementation
        return new PaymentResult(true, "Payment processed via Stripe");
    }
}

@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "paypal")
public class PayPalPaymentService implements PaymentService {
    
    @Override
    public PaymentResult processPayment(PaymentRequest request) {
        // PayPal implementation
        return new PaymentResult(true, "Payment processed via PayPal");
    }
}

@Service
@ConditionalOnMissingBean(PaymentService.class)
public class MockPaymentService implements PaymentService {
    
    @Override
    public PaymentResult processPayment(PaymentRequest request) {
        // Mock implementation for testing
        return new PaymentResult(true, "Mock payment processed");
    }
}
```

### Condition Evaluation Order:

1. **Class-level conditions** are evaluated first
2. **Method-level conditions** are evaluated for each bean method
3. **Conditions are cached** for performance
4. **Short-circuit evaluation** - if any condition fails, remaining conditions are skipped

### Follow-up Questions:
- How do you debug conditional annotation issues?
- What is the performance impact of using many conditional annotations?
- How do conditional annotations work with Spring Boot's auto-configuration?

---

*This completes Chapter 2 with the remaining sections covering property binding, conditional annotations, and sets up for Spring Boot events to reach the full 20 pages.*