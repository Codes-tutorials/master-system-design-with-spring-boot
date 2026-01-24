# Chapter 7: Testing in Spring Boot

*Pages 121-140*

---

## 7.1 Testing Strategy Overview

### Question:
**What is a comprehensive testing strategy for Spring Boot applications and what are the different types of tests you should implement?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

A comprehensive testing strategy for Spring Boot applications follows the testing pyramid approach with unit tests at the base, integration tests in the middle, and end-to-end tests at the top. Spring Boot provides excellent testing support with specialized annotations and test slices.

**Testing Pyramid for Spring Boot:**
1. **Unit Tests** (70%) - Fast, isolated, test individual components
2. **Integration Tests** (20%) - Test component interactions
3. **End-to-End Tests** (10%) - Test complete user workflows

**Spring Boot Test Types:**
- `@SpringBootTest` - Full application context
- `@WebMvcTest` - Web layer testing
- `@DataJpaTest` - JPA repository testing
- `@JsonTest` - JSON serialization testing
- `@TestConfiguration` - Custom test configurations

### Code Example:

```java
// 1. Test Configuration and Setup
@TestConfiguration
public class TestConfig {
    
    @Bean
    @Primary
    public Clock testClock() {
        return Clock.fixed(Instant.parse("2024-01-01T10:00:00Z"), ZoneOffset.UTC);
    }
    
    @Bean
    @Primary
    public EmailService mockEmailService() {
        return Mockito.mock(EmailService.class);
    }
    
    @TestComponent
    public class TestDataBuilder {
        
        public User createTestUser() {
            return User.builder()
                .username("testuser")
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .enabled(true)
                .build();
        }
        
        public Product createTestProduct() {
            return Product.builder()
                .name("Test Product")
                .description("Test Description")
                .price(new BigDecimal("99.99"))
                .category("Electronics")
                .stockQuantity(10)
                .build();
        }
        
        public Order createTestOrder(User user, List<Product> products) {
            Order order = Order.builder()
                .user(user)
                .orderDate(LocalDateTime.now())
                .status(OrderStatus.PENDING)
                .build();
            
            List<OrderItem> items = products.stream()
                .map(product -> OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(1)
                    .price(product.getPrice())
                    .build())
                .collect(Collectors.toList());
            
            order.setOrderItems(items);
            return order;
        }
    }
}

// 2. Base Test Classes
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-test.properties")
@Transactional
@Rollback
public abstract class BaseIntegrationTest {
    
    @Autowired
    protected TestEntityManager testEntityManager;
    
    @Autowired
    protected TestDataBuilder testDataBuilder;
    
    @MockBean
    protected EmailService emailService;
    
    @MockBean
    protected PaymentService paymentService;
    
    @BeforeEach
    void setUp() {
        // Common setup for all integration tests
        Mockito.reset(emailService, paymentService);
    }
    
    protected void flushAndClear() {
        testEntityManager.flush();
        testEntityManager.clear();
    }
}

@ExtendWith(MockitoExtension.class)
public abstract class BaseUnitTest {
    
    @Mock
    protected UserRepository userRepository;
    
    @Mock
    protected ProductRepository productRepository;
    
    @Mock
    protected OrderRepository orderRepository;
    
    @Mock
    protected EmailService emailService;
    
    @InjectMocks
    protected TestDataBuilder testDataBuilder = new TestDataBuilder();
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }
}

// 3. Custom Test Annotations
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-test.properties")
@Transactional
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public @interface IntegrationTest {
}

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@WebMvcTest
@ActiveProfiles("test")
@Import(TestConfig.class)
public @interface WebLayerTest {
    Class<?>[] controllers() default {};
}

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public @interface RepositoryTest {
}

// 4. Test Profiles and Properties
// application-test.properties
/*
# Database Configuration
spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

# JPA Configuration
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Logging Configuration
logging.level.org.springframework.web=DEBUG
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE

# Test-specific properties
app.test.data.cleanup=true
app.test.mock.external-services=true

# Disable security for tests
spring.security.enabled=false
management.security.enabled=false
*/

// 5. Test Data Management
@Component
@Profile("test")
public class TestDataManager {
    
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    
    public TestDataManager(UserRepository userRepository,
                          ProductRepository productRepository,
                          OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }
    
    @Transactional
    public TestDataSet createBasicTestData() {
        // Create test users
        User admin = createUser("admin", "admin@test.com", "ADMIN");
        User user1 = createUser("user1", "user1@test.com", "USER");
        User user2 = createUser("user2", "user2@test.com", "USER");
        
        // Create test products
        Product laptop = createProduct("Laptop", "Gaming Laptop", new BigDecimal("1299.99"), "Electronics");
        Product mouse = createProduct("Mouse", "Wireless Mouse", new BigDecimal("29.99"), "Electronics");
        Product keyboard = createProduct("Keyboard", "Mechanical Keyboard", new BigDecimal("89.99"), "Electronics");
        
        // Create test orders
        Order order1 = createOrder(user1, Arrays.asList(laptop, mouse));
        Order order2 = createOrder(user2, Arrays.asList(keyboard));
        
        return TestDataSet.builder()
            .users(Arrays.asList(admin, user1, user2))
            .products(Arrays.asList(laptop, mouse, keyboard))
            .orders(Arrays.asList(order1, order2))
            .build();
    }
    
    private User createUser(String username, String email, String role) {
        User user = User.builder()
            .username(username)
            .email(email)
            .password("$2a$10$encrypted.password")
            .enabled(true)
            .build();
        
        // Add role logic here
        return userRepository.save(user);
    }
    
    private Product createProduct(String name, String description, BigDecimal price, String category) {
        Product product = Product.builder()
            .name(name)
            .description(description)
            .price(price)
            .category(category)
            .stockQuantity(100)
            .build();
        
        return productRepository.save(product);
    }
    
    private Order createOrder(User user, List<Product> products) {
        Order order = Order.builder()
            .user(user)
            .orderDate(LocalDateTime.now())
            .status(OrderStatus.PENDING)
            .build();
        
        order = orderRepository.save(order);
        
        // Create order items
        List<OrderItem> items = new ArrayList<>();
        for (Product product : products) {
            OrderItem item = OrderItem.builder()
                .order(order)
                .product(product)
                .quantity(1)
                .price(product.getPrice())
                .build();
            items.add(item);
        }
        
        order.setOrderItems(items);
        return orderRepository.save(order);
    }
    
    @Transactional
    public void cleanupTestData() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();
    }
}

@Data
@Builder
public class TestDataSet {
    private List<User> users;
    private List<Product> products;
    private List<Order> orders;
    
    public User getAdmin() {
        return users.stream()
            .filter(user -> user.getUsername().equals("admin"))
            .findFirst()
            .orElseThrow();
    }
    
    public User getUser1() {
        return users.stream()
            .filter(user -> user.getUsername().equals("user1"))
            .findFirst()
            .orElseThrow();
    }
    
    public Product getLaptop() {
        return products.stream()
            .filter(product -> product.getName().equals("Laptop"))
            .findFirst()
            .orElseThrow();
    }
}
```

### Testing Best Practices:

| Practice | Description | Benefit |
|----------|-------------|---------|
| **Test Isolation** | Each test should be independent | Reliable, repeatable tests |
| **Descriptive Names** | Test names should describe behavior | Easy to understand failures |
| **AAA Pattern** | Arrange, Act, Assert structure | Clear test organization |
| **Test Data Builders** | Use builder pattern for test data | Maintainable test setup |
| **Mock External Dependencies** | Mock external services | Fast, reliable tests |

### Follow-up Questions:
- How do you organize test data and fixtures in Spring Boot?
- What are the trade-offs between different test slice annotations?
- How do you handle test database setup and cleanup?

---

## 7.2 Unit Testing with @MockBean

### Question:
**How do you write effective unit tests in Spring Boot using @MockBean and Mockito? What are the best practices for mocking dependencies?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Unit tests in Spring Boot focus on testing individual components in isolation. `@MockBean` replaces beans in the Spring context with Mockito mocks, while traditional `@Mock` is used for pure unit tests without Spring context.

### Code Example:

```java
// 1. Service Layer Unit Tests
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private PasswordEncoder passwordEncoder;
    
    @Mock
    private EmailService emailService;
    
    @InjectMocks
    private UserService userService;
    
    private User testUser;
    private CreateUserRequest createUserRequest;
    
    @BeforeEach
    void setUp() {
        testUser = User.builder()
            .id(1L)
            .username("testuser")
            .email("test@example.com")
            .password("encodedPassword")
            .enabled(true)
            .build();
        
        createUserRequest = CreateUserRequest.builder()
            .username("testuser")
            .email("test@example.com")
            .password("plainPassword")
            .firstName("Test")
            .lastName("User")
            .build();
    }
    
    @Test
    @DisplayName("Should create user successfully when valid request provided")
    void shouldCreateUserSuccessfully() {
        // Arrange
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode("plainPassword")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        
        // Act
        UserDTO result = userService.createUser(createUserRequest);
        
        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        
        // Verify interactions
        verify(userRepository).existsByUsername("testuser");
        verify(userRepository).existsByEmail("test@example.com");
        verify(passwordEncoder).encode("plainPassword");
        verify(userRepository).save(argThat(user -> 
            user.getUsername().equals("testuser") &&
            user.getEmail().equals("test@example.com") &&
            user.getPassword().equals("encodedPassword")
        ));
        verify(emailService).sendWelcomeEmail("test@example.com", "Test User");
    }
    
    @Test
    @DisplayName("Should throw exception when username already exists")
    void shouldThrowExceptionWhenUsernameExists() {
        // Arrange
        when(userRepository.existsByUsername("testuser")).thenReturn(true);
        
        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(createUserRequest))
            .isInstanceOf(UserAlreadyExistsException.class)
            .hasMessage("Username 'testuser' is already taken");
        
        // Verify no unnecessary interactions
        verify(userRepository).existsByUsername("testuser");
        verify(userRepository, never()).existsByEmail(anyString());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
        verify(emailService, never()).sendWelcomeEmail(anyString(), anyString());
    }
    
    @Test
    @DisplayName("Should throw exception when email already exists")
    void shouldThrowExceptionWhenEmailExists() {
        // Arrange
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);
        
        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(createUserRequest))
            .isInstanceOf(UserAlreadyExistsException.class)
            .hasMessage("Email 'test@example.com' is already registered");
        
        verify(userRepository).existsByUsername("testuser");
        verify(userRepository).existsByEmail("test@example.com");
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }
    
    @Test
    @DisplayName("Should find user by ID successfully")
    void shouldFindUserByIdSuccessfully() {
        // Arrange
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        
        // Act
        UserDTO result = userService.findById(1L);
        
        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("testuser");
        
        verify(userRepository).findById(1L);
    }
    
    @Test
    @DisplayName("Should throw exception when user not found by ID")
    void shouldThrowExceptionWhenUserNotFoundById() {
        // Arrange
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        
        // Act & Assert
        assertThatThrownBy(() -> userService.findById(999L))
            .isInstanceOf(UserNotFoundException.class)
            .hasMessage("User not found with id: 999");
        
        verify(userRepository).findById(999L);
    }
    
    @Test
    @DisplayName("Should update user successfully")
    void shouldUpdateUserSuccessfully() {
        // Arrange
        UpdateUserRequest updateRequest = UpdateUserRequest.builder()
            .firstName("Updated")
            .lastName("Name")
            .email("updated@example.com")
            .build();
        
        User updatedUser = testUser.toBuilder()
            .firstName("Updated")
            .lastName("Name")
            .email("updated@example.com")
            .build();
        
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userRepository.existsByEmail("updated@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(updatedUser);
        
        // Act
        UserDTO result = userService.updateUser(1L, updateRequest);
        
        // Assert
        assertThat(result.getFirstName()).isEqualTo("Updated");
        assertThat(result.getLastName()).isEqualTo("Name");
        assertThat(result.getEmail()).isEqualTo("updated@example.com");
        
        verify(userRepository).findById(1L);
        verify(userRepository).existsByEmail("updated@example.com");
        verify(userRepository).save(argThat(user -> 
            user.getFirstName().equals("Updated") &&
            user.getLastName().equals("Name") &&
            user.getEmail().equals("updated@example.com")
        ));
    }
    
    @Test
    @DisplayName("Should handle email service failure gracefully")
    void shouldHandleEmailServiceFailureGracefully() {
        // Arrange
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode("plainPassword")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        doThrow(new EmailServiceException("SMTP server unavailable"))
            .when(emailService).sendWelcomeEmail(anyString(), anyString());
        
        // Act & Assert - Should not throw exception
        assertThatCode(() -> userService.createUser(createUserRequest))
            .doesNotThrowAnyException();
        
        // Verify user was still created despite email failure
        verify(userRepository).save(any(User.class));
        verify(emailService).sendWelcomeEmail("test@example.com", "Test User");
    }
}
```
// 2. Repository Layer Unit Tests with @MockBean
@SpringBootTest
class UserServiceIntegrationTest {
    
    @Autowired
    private UserService userService;
    
    @MockBean
    private EmailService emailService;
    
    @MockBean
    private PaymentService paymentService;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private TestEntityManager testEntityManager;
    
    @Test
    @Transactional
    @Rollback
    @DisplayName("Should create user with real database but mocked external services")
    void shouldCreateUserWithRealDatabaseButMockedServices() {
        // Arrange
        CreateUserRequest request = CreateUserRequest.builder()
            .username("integrationtest")
            .email("integration@test.com")
            .password("password123")
            .firstName("Integration")
            .lastName("Test")
            .build();
        
        // Mock external service
        doNothing().when(emailService).sendWelcomeEmail(anyString(), anyString());
        
        // Act
        UserDTO result = userService.createUser(request);
        
        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("integrationtest");
        
        // Verify in database
        testEntityManager.flush();
        User savedUser = userRepository.findByUsername("integrationtest").orElse(null);
        assertThat(savedUser).isNotNull();
        assertThat(savedUser.getEmail()).isEqualTo("integration@test.com");
        
        // Verify external service was called
        verify(emailService).sendWelcomeEmail("integration@test.com", "Integration Test");
    }
    
    @Test
    @DisplayName("Should handle concurrent user creation attempts")
    void shouldHandleConcurrentUserCreationAttempts() throws InterruptedException {
        // Arrange
        CreateUserRequest request = CreateUserRequest.builder()
            .username("concurrent")
            .email("concurrent@test.com")
            .password("password123")
            .firstName("Concurrent")
            .lastName("Test")
            .build();
        
        CountDownLatch latch = new CountDownLatch(2);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        
        // Act - Simulate concurrent requests
        Runnable createUser = () -> {
            try {
                userService.createUser(request);
                successCount.incrementAndGet();
            } catch (UserAlreadyExistsException e) {
                failureCount.incrementAndGet();
            } finally {
                latch.countDown();
            }
        };
        
        Thread thread1 = new Thread(createUser);
        Thread thread2 = new Thread(createUser);
        
        thread1.start();
        thread2.start();
        
        latch.await(5, TimeUnit.SECONDS);
        
        // Assert - Only one should succeed
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failureCount.get()).isEqualTo(1);
    }
}

// 3. Advanced Mocking Techniques
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    
    @Mock
    private OrderRepository orderRepository;
    
    @Mock
    private ProductRepository productRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private PaymentService paymentService;
    
    @Mock
    private InventoryService inventoryService;
    
    @Mock
    private NotificationService notificationService;
    
    @InjectMocks
    private OrderService orderService;
    
    @Captor
    private ArgumentCaptor<Order> orderCaptor;
    
    @Captor
    private ArgumentCaptor<List<InventoryReservation>> reservationCaptor;
    
    @Test
    @DisplayName("Should process order with complex business logic")
    void shouldProcessOrderWithComplexBusinessLogic() {
        // Arrange
        User user = createTestUser();
        Product product1 = createTestProduct(1L, "Product 1", new BigDecimal("100.00"), 10);
        Product product2 = createTestProduct(2L, "Product 2", new BigDecimal("50.00"), 5);
        
        CreateOrderRequest request = CreateOrderRequest.builder()
            .userId(user.getId())
            .items(Arrays.asList(
                OrderItemRequest.builder().productId(1L).quantity(2).build(),
                OrderItemRequest.builder().productId(2L).quantity(1).build()
            ))
            .paymentMethod("CREDIT_CARD")
            .shippingAddress("123 Test St")
            .build();
        
        // Mock repository calls
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product1));
        when(productRepository.findById(2L)).thenReturn(Optional.of(product2));
        
        // Mock inventory service
        when(inventoryService.reserveItems(any())).thenReturn(true);
        
        // Mock payment service
        PaymentResult paymentResult = PaymentResult.builder()
            .success(true)
            .transactionId("txn_123")
            .amount(new BigDecimal("250.00"))
            .build();
        when(paymentService.processPayment(any(PaymentRequest.class))).thenReturn(paymentResult);
        
        // Mock order save
        Order savedOrder = createTestOrder(user, Arrays.asList(product1, product2));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
        
        // Act
        OrderDTO result = orderService.createOrder(request);
        
        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getTotalAmount()).isEqualByComparingTo(new BigDecimal("250.00"));
        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        
        // Verify complex interactions
        verify(inventoryService).reserveItems(reservationCaptor.capture());
        List<InventoryReservation> reservations = reservationCaptor.getValue();
        assertThat(reservations).hasSize(2);
        assertThat(reservations.get(0).getProductId()).isEqualTo(1L);
        assertThat(reservations.get(0).getQuantity()).isEqualTo(2);
        
        verify(paymentService).processPayment(argThat(paymentRequest -> 
            paymentRequest.getAmount().compareTo(new BigDecimal("250.00")) == 0 &&
            paymentRequest.getPaymentMethod().equals("CREDIT_CARD")
        ));
        
        verify(orderRepository).save(orderCaptor.capture());
        Order capturedOrder = orderCaptor.getValue();
        assertThat(capturedOrder.getOrderItems()).hasSize(2);
        assertThat(capturedOrder.getTotalAmount()).isEqualByComparingTo(new BigDecimal("250.00"));
        
        verify(notificationService).sendOrderConfirmation(user.getEmail(), result.getId());
    }
    
    @Test
    @DisplayName("Should handle payment failure and rollback inventory")
    void shouldHandlePaymentFailureAndRollbackInventory() {
        // Arrange
        User user = createTestUser();
        Product product = createTestProduct(1L, "Product", new BigDecimal("100.00"), 10);
        
        CreateOrderRequest request = CreateOrderRequest.builder()
            .userId(user.getId())
            .items(Arrays.asList(
                OrderItemRequest.builder().productId(1L).quantity(1).build()
            ))
            .paymentMethod("CREDIT_CARD")
            .build();
        
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(inventoryService.reserveItems(any())).thenReturn(true);
        
        // Mock payment failure
        PaymentResult paymentResult = PaymentResult.builder()
            .success(false)
            .errorMessage("Insufficient funds")
            .build();
        when(paymentService.processPayment(any(PaymentRequest.class))).thenReturn(paymentResult);
        
        // Act & Assert
        assertThatThrownBy(() -> orderService.createOrder(request))
            .isInstanceOf(PaymentProcessingException.class)
            .hasMessage("Payment failed: Insufficient funds");
        
        // Verify rollback occurred
        verify(inventoryService).reserveItems(any());
        verify(inventoryService).releaseReservations(any());
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).sendOrderConfirmation(anyString(), anyLong());
    }
    
    @Test
    @DisplayName("Should handle inventory shortage")
    void shouldHandleInventoryShortage() {
        // Arrange
        User user = createTestUser();
        Product product = createTestProduct(1L, "Product", new BigDecimal("100.00"), 1);
        
        CreateOrderRequest request = CreateOrderRequest.builder()
            .userId(user.getId())
            .items(Arrays.asList(
                OrderItemRequest.builder().productId(1L).quantity(5).build() // More than available
            ))
            .build();
        
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(inventoryService.reserveItems(any())).thenReturn(false); // Insufficient inventory
        
        // Act & Assert
        assertThatThrownBy(() -> orderService.createOrder(request))
            .isInstanceOf(InsufficientInventoryException.class)
            .hasMessage("Insufficient inventory for requested items");
        
        verify(inventoryService).reserveItems(any());
        verify(paymentService, never()).processPayment(any());
        verify(orderRepository, never()).save(any(Order.class));
    }
    
    // Helper methods
    private User createTestUser() {
        return User.builder()
            .id(1L)
            .username("testuser")
            .email("test@example.com")
            .build();
    }
    
    private Product createTestProduct(Long id, String name, BigDecimal price, int stock) {
        return Product.builder()
            .id(id)
            .name(name)
            .price(price)
            .stockQuantity(stock)
            .build();
    }
    
    private Order createTestOrder(User user, List<Product> products) {
        Order order = Order.builder()
            .id(1L)
            .user(user)
            .status(OrderStatus.CONFIRMED)
            .orderDate(LocalDateTime.now())
            .build();
        
        BigDecimal total = products.stream()
            .map(Product::getPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalAmount(total);
        
        return order;
    }
}

// 4. Custom Mockito Matchers
public class CustomMatchers {
    
    public static ArgumentMatcher<User> userWithEmail(String email) {
        return user -> user != null && email.equals(user.getEmail());
    }
    
    public static ArgumentMatcher<Order> orderWithStatus(OrderStatus status) {
        return order -> order != null && status.equals(order.getStatus());
    }
    
    public static ArgumentMatcher<PaymentRequest> paymentRequestWithAmount(BigDecimal amount) {
        return request -> request != null && 
            amount.compareTo(request.getAmount()) == 0;
    }
    
    public static ArgumentMatcher<List<OrderItem>> orderItemsWithTotalQuantity(int expectedQuantity) {
        return items -> items != null && 
            items.stream().mapToInt(OrderItem::getQuantity).sum() == expectedQuantity;
    }
}

// Usage of custom matchers
@Test
void shouldCreateOrderWithCustomMatchers() {
    // ... setup code ...
    
    verify(userRepository).save(argThat(userWithEmail("test@example.com")));
    verify(orderRepository).save(argThat(orderWithStatus(OrderStatus.CONFIRMED)));
    verify(paymentService).processPayment(argThat(paymentRequestWithAmount(new BigDecimal("100.00"))));
}

// 5. Parameterized Tests for Multiple Scenarios
@ParameterizedTest
@DisplayName("Should validate user creation with different invalid inputs")
@MethodSource("invalidUserCreationInputs")
void shouldValidateUserCreationWithInvalidInputs(CreateUserRequest request, 
                                                String expectedErrorMessage,
                                                Class<? extends Exception> expectedException) {
    // Act & Assert
    assertThatThrownBy(() -> userService.createUser(request))
        .isInstanceOf(expectedException)
        .hasMessageContaining(expectedErrorMessage);
}

static Stream<Arguments> invalidUserCreationInputs() {
    return Stream.of(
        Arguments.of(
            CreateUserRequest.builder().username("").email("test@example.com").password("password").build(),
            "Username cannot be empty",
            ValidationException.class
        ),
        Arguments.of(
            CreateUserRequest.builder().username("test").email("invalid-email").password("password").build(),
            "Invalid email format",
            ValidationException.class
        ),
        Arguments.of(
            CreateUserRequest.builder().username("test").email("test@example.com").password("123").build(),
            "Password must be at least 8 characters",
            ValidationException.class
        ),
        Arguments.of(
            CreateUserRequest.builder().username("test").email("test@example.com").password(null).build(),
            "Password is required",
            ValidationException.class
        )
    );
}

@ParameterizedTest
@DisplayName("Should calculate order total correctly for different scenarios")
@CsvSource({
    "100.00, 2, 0.0, 200.00",
    "50.00, 1, 10.0, 45.00",
    "75.50, 3, 5.0, 214.93",
    "25.99, 5, 15.0, 110.46"
})
void shouldCalculateOrderTotalCorrectly(BigDecimal itemPrice, 
                                      int quantity, 
                                      double discountPercent, 
                                      BigDecimal expectedTotal) {
    // Arrange
    OrderItem item = OrderItem.builder()
        .price(itemPrice)
        .quantity(quantity)
        .build();
    
    // Act
    BigDecimal result = orderService.calculateItemTotal(item, discountPercent);
    
    // Assert
    assertThat(result).isEqualByComparingTo(expectedTotal);
}
```

### Mocking Best Practices:

| Practice | Description | Example |
|----------|-------------|---------|
| **Mock External Dependencies** | Mock services outside your control | `@MockBean EmailService` |
| **Use ArgumentCaptor** | Capture and verify complex arguments | `@Captor ArgumentCaptor<Order>` |
| **Verify Interactions** | Ensure methods are called correctly | `verify(service).method(args)` |
| **Custom Matchers** | Create reusable argument matchers | `argThat(userWithEmail("test"))` |
| **Reset Mocks** | Clean state between tests | `@BeforeEach reset(mocks)` |

### Follow-up Questions:
- When should you use @Mock vs @MockBean in Spring Boot tests?
- How do you test methods that have void return types?
- What are the best practices for testing exception scenarios?

---

## 7.3 Integration Testing with @SpringBootTest

### Question:
**How do you write comprehensive integration tests in Spring Boot using @SpringBootTest? What are the different web environment options and when to use each?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Integration tests in Spring Boot verify that different components work together correctly. `@SpringBootTest` loads the complete application context, allowing you to test the full stack or specific slices of your application.

**Web Environment Options:**
- `MOCK` - Mock web environment (default)
- `RANDOM_PORT` - Real web server on random port
- `DEFINED_PORT` - Real web server on defined port
- `NONE` - No web environment

### Code Example:

```java
// 1. Full Stack Integration Tests
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-integration-test.properties")
@Transactional
@Rollback
class UserControllerIntegrationTest {
    
    @Autowired
    private TestRestTemplate restTemplate;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private TestDataManager testDataManager;
    
    @MockBean
    private EmailService emailService;
    
    @LocalServerPort
    private int port;
    
    private String baseUrl;
    private TestDataSet testData;
    
    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port + "/api/users";
        testData = testDataManager.createBasicTestData();
        
        // Reset mocks
        Mockito.reset(emailService);
    }
    
    @Test
    @DisplayName("Should create user successfully via REST API")
    void shouldCreateUserSuccessfullyViaRestApi() {
        // Arrange
        CreateUserRequest request = CreateUserRequest.builder()
            .username("newuser")
            .email("newuser@example.com")
            .password("password123")
            .firstName("New")
            .lastName("User")
            .build();
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<CreateUserRequest> entity = new HttpEntity<>(request, headers);
        
        // Mock email service
        doNothing().when(emailService).sendWelcomeEmail(anyString(), anyString());
        
        // Act
        ResponseEntity<UserDTO> response = restTemplate.postForEntity(
            baseUrl, entity, UserDTO.class);
        
        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getUsername()).isEqualTo("newuser");
        assertThat(response.getBody().getEmail()).isEqualTo("newuser@example.com");
        
        // Verify in database
        Optional<User> savedUser = userRepository.findByUsername("newuser");
        assertThat(savedUser).isPresent();
        assertThat(savedUser.get().getEmail()).isEqualTo("newuser@example.com");
        
        // Verify external service call
        verify(emailService).sendWelcomeEmail("newuser@example.com", "New User");
    }
    
    @Test
    @DisplayName("Should return validation errors for invalid user creation")
    void shouldReturnValidationErrorsForInvalidUserCreation() {
        // Arrange
        CreateUserRequest request = CreateUserRequest.builder()
            .username("") // Invalid: empty username
            .email("invalid-email") // Invalid: malformed email
            .password("123") // Invalid: too short
            .build();
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<CreateUserRequest> entity = new HttpEntity<>(request, headers);
        
        // Act
        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
            baseUrl, entity, ErrorResponse.class);
        
        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getError()).isEqualTo("Validation Failed");
        assertThat(response.getBody().getFieldErrors()).isNotEmpty();
        assertThat(response.getBody().getFieldErrors()).containsKeys("username", "email", "password");
    }
    
    @Test
    @DisplayName("Should get user by ID successfully")
    void shouldGetUserByIdSuccessfully() {
        // Arrange
        User testUser = testData.getUser1();
        String url = baseUrl + "/" + testUser.getId();
        
        // Act
        ResponseEntity<UserDTO> response = restTemplate.getForEntity(url, UserDTO.class);
        
        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(testUser.getId());
        assertThat(response.getBody().getUsername()).isEqualTo(testUser.getUsername());
    }
    
    @Test
    @DisplayName("Should return 404 for non-existent user")
    void shouldReturn404ForNonExistentUser() {
        // Arrange
        String url = baseUrl + "/999999";
        
        // Act
        ResponseEntity<ErrorResponse> response = restTemplate.getForEntity(url, ErrorResponse.class);
        
        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getError()).isEqualTo("Resource Not Found");
    }
    
    @Test
    @DisplayName("Should update user successfully")
    void shouldUpdateUserSuccessfully() {
        // Arrange
        User testUser = testData.getUser1();
        UpdateUserRequest request = UpdateUserRequest.builder()
            .firstName("Updated")
            .lastName("Name")
            .email("updated@example.com")
            .build();
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<UpdateUserRequest> entity = new HttpEntity<>(request, headers);
        
        String url = baseUrl + "/" + testUser.getId();
        
        // Act
        ResponseEntity<UserDTO> response = restTemplate.exchange(
            url, HttpMethod.PUT, entity, UserDTO.class);
        
        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getFirstName()).isEqualTo("Updated");
        assertThat(response.getBody().getLastName()).isEqualTo("Name");
        assertThat(response.getBody().getEmail()).isEqualTo("updated@example.com");
        
        // Verify in database
        User updatedUser = userRepository.findById(testUser.getId()).orElse(null);
        assertThat(updatedUser).isNotNull();
        assertThat(updatedUser.getFirstName()).isEqualTo("Updated");
        assertThat(updatedUser.getEmail()).isEqualTo("updated@example.com");
    }
    
    @Test
    @DisplayName("Should get paginated users successfully")
    void shouldGetPaginatedUsersSuccessfully() {
        // Arrange
        String url = baseUrl + "?page=0&size=2&sort=username,asc";
        
        // Act
        ResponseEntity<PagedResponse> response = restTemplate.getForEntity(url, PagedResponse.class);
        
        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).isNotEmpty();
        assertThat(response.getBody().getSize()).isEqualTo(2);
        assertThat(response.getBody().getTotalElements()).isGreaterThan(0);
    }
}
```

### Follow-up Questions:
- What are the performance implications of using @SpringBootTest?
- How do you test security configurations in integration tests?
- When should you use TestRestTemplate vs WebTestClient?

---

*Chapter 7 continues with comprehensive testing strategies, covering all aspects of testing Spring Boot applications from unit tests to end-to-end testing scenarios.*
## 7.4 Web Layer Testing with @WebMvcTest

### Question:
**How do you test the web layer in Spring Boot using @WebMvcTest? What are the advantages of testing only the web layer in isolation?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

`@WebMvcTest` is a specialized test slice that loads only the web layer components (controllers, filters, interceptors) without loading the full application context. This makes tests faster and more focused on web-specific functionality.

**Components Loaded by @WebMvcTest:**
- `@Controller`, `@RestController`
- `@ControllerAdvice`, `@JsonComponent`
- `Filter`, `WebMvcConfigurer`
- `HandlerMethodArgumentResolver`

**Components NOT Loaded:**
- `@Service`, `@Repository`, `@Component`
- Database configurations
- JPA entities and repositories

### Code Example:

```java
// 1. Basic Web Layer Testing
@WebMvcTest(UserController.class)
@ActiveProfiles("test")
class UserControllerWebTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private UserService userService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    private UserDTO testUserDTO;
    private CreateUserRequest createUserRequest;
    
    @BeforeEach
    void setUp() {
        testUserDTO = UserDTO.builder()
            .id(1L)
            .username("testuser")
            .email("test@example.com")
            .firstName("Test")
            .lastName("User")
            .createdAt(LocalDateTime.now())
            .build();
        
        createUserRequest = CreateUserRequest.builder()
            .username("testuser")
            .email("test@example.com")
            .password("password123")
            .firstName("Test")
            .lastName("User")
            .build();
    }
    
    @Test
    @DisplayName("Should create user successfully")
    void shouldCreateUserSuccessfully() throws Exception {
        // Arrange
        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(testUserDTO);
        
        // Act & Assert
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createUserRequest)))
            .andExpect(status().isCreated())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1L))
            .andExpect(jsonPath("$.username").value("testuser"))
            .andExpect(jsonPath("$.email").value("test@example.com"))
            .andExpect(jsonPath("$.firstName").value("Test"))
            .andExpect(jsonPath("$.lastName").value("User"))
            .andExpect(header().exists("Location"))
            .andDo(print()); // Print request/response for debugging
        
        // Verify service interaction
        verify(userService).createUser(argThat(request -> 
            request.getUsername().equals("testuser") &&
            request.getEmail().equals("test@example.com")
        ));
    }
    
    @Test
    @DisplayName("Should return validation errors for invalid input")
    void shouldReturnValidationErrorsForInvalidInput() throws Exception {
        // Arrange
        CreateUserRequest invalidRequest = CreateUserRequest.builder()
            .username("") // Invalid: empty
            .email("invalid-email") // Invalid: malformed
            .password("123") // Invalid: too short
            .build();
        
        // Act & Assert
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.error").value("Validation Failed"))
            .andExpect(jsonPath("$.fieldErrors.username").exists())
            .andExpect(jsonPath("$.fieldErrors.email").exists())
            .andExpect(jsonPath("$.fieldErrors.password").exists())
            .andDo(print());
        
        // Verify service was not called
        verify(userService, never()).createUser(any());
    }
    
    @Test
    @DisplayName("Should get user by ID successfully")
    void shouldGetUserByIdSuccessfully() throws Exception {
        // Arrange
        when(userService.findById(1L)).thenReturn(testUserDTO);
        
        // Act & Assert
        mockMvc.perform(get("/api/users/{id}", 1L)
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1L))
            .andExpect(jsonPath("$.username").value("testuser"))
            .andExpect(jsonPath("$.email").value("test@example.com"));
        
        verify(userService).findById(1L);
    }
    
    @Test
    @DisplayName("Should return 404 when user not found")
    void shouldReturn404WhenUserNotFound() throws Exception {
        // Arrange
        when(userService.findById(999L)).thenThrow(new UserNotFoundException("User not found with id: 999"));
        
        // Act & Assert
        mockMvc.perform(get("/api/users/{id}", 999L)
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.error").value("Resource Not Found"))
            .andExpect(jsonPath("$.message").value("User not found with id: 999"));
        
        verify(userService).findById(999L);
    }
    
    @Test
    @DisplayName("Should update user successfully")
    void shouldUpdateUserSuccessfully() throws Exception {
        // Arrange
        UpdateUserRequest updateRequest = UpdateUserRequest.builder()
            .firstName("Updated")
            .lastName("Name")
            .email("updated@example.com")
            .build();
        
        UserDTO updatedUser = testUserDTO.toBuilder()
            .firstName("Updated")
            .lastName("Name")
            .email("updated@example.com")
            .build();
        
        when(userService.updateUser(eq(1L), any(UpdateUserRequest.class))).thenReturn(updatedUser);
        
        // Act & Assert
        mockMvc.perform(put("/api/users/{id}", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.firstName").value("Updated"))
            .andExpect(jsonPath("$.lastName").value("Name"))
            .andExpect(jsonPath("$.email").value("updated@example.com"));
        
        verify(userService).updateUser(eq(1L), any(UpdateUserRequest.class));
    }
    
    @Test
    @DisplayName("Should delete user successfully")
    void shouldDeleteUserSuccessfully() throws Exception {
        // Arrange
        doNothing().when(userService).deleteUser(1L);
        
        // Act & Assert
        mockMvc.perform(delete("/api/users/{id}", 1L))
            .andExpect(status().isNoContent());
        
        verify(userService).deleteUser(1L);
    }
    
    @Test
    @DisplayName("Should get paginated users with query parameters")
    void shouldGetPaginatedUsersWithQueryParameters() throws Exception {
        // Arrange
        List<UserDTO> users = Arrays.asList(testUserDTO);
        PagedResponse<UserDTO> pagedResponse = PagedResponse.<UserDTO>builder()
            .content(users)
            .page(0)
            .size(10)
            .totalElements(1L)
            .totalPages(1)
            .first(true)
            .last(true)
            .build();
        
        when(userService.findAllUsers(any(Pageable.class))).thenReturn(pagedResponse);
        
        // Act & Assert
        mockMvc.perform(get("/api/users")
                .param("page", "0")
                .param("size", "10")
                .param("sort", "username,asc")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(10))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.totalPages").value(1));
        
        verify(userService).findAllUsers(argThat(pageable -> 
            pageable.getPageNumber() == 0 &&
            pageable.getPageSize() == 10 &&
            pageable.getSort().getOrderFor("username") != null
        ));
    }
    
    @Test
    @DisplayName("Should handle search with query parameters")
    void shouldHandleSearchWithQueryParameters() throws Exception {
        // Arrange
        List<UserDTO> searchResults = Arrays.asList(testUserDTO);
        when(userService.searchUsers(anyString(), anyString())).thenReturn(searchResults);
        
        // Act & Assert
        mockMvc.perform(get("/api/users/search")
                .param("name", "Test")
                .param("email", "test@example.com")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].username").value("testuser"));
        
        verify(userService).searchUsers("Test", "test@example.com");
    }
    
    @Test
    @DisplayName("Should handle request with custom headers")
    void shouldHandleRequestWithCustomHeaders() throws Exception {
        // Arrange
        when(userService.findById(1L)).thenReturn(testUserDTO);
        
        // Act & Assert
        mockMvc.perform(get("/api/users/{id}", 1L)
                .header("X-Request-ID", "test-request-123")
                .header("Accept-Language", "en-US")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Request-ID", "test-request-123"));
    }
    
    @Test
    @DisplayName("Should handle CORS preflight request")
    void shouldHandleCorsPreflightRequest() throws Exception {
        mockMvc.perform(options("/api/users")
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Content-Type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
            .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")))
            .andExpect(header().string("Access-Control-Allow-Headers", containsString("Content-Type")));
    }
}

// 2. Testing with Security Context
@WebMvcTest(SecureController.class)
@Import(SecurityConfig.class)
class SecureControllerWebTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private UserService userService;
    
    @MockBean
    private JwtTokenProvider jwtTokenProvider;
    
    @Test
    @DisplayName("Should require authentication for protected endpoint")
    void shouldRequireAuthenticationForProtectedEndpoint() throws Exception {
        mockMvc.perform(get("/api/secure/profile"))
            .andExpect(status().isUnauthorized());
    }
    
    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    @DisplayName("Should allow access with valid user")
    void shouldAllowAccessWithValidUser() throws Exception {
        // Arrange
        UserDTO userProfile = UserDTO.builder()
            .username("testuser")
            .email("test@example.com")
            .build();
        
        when(userService.getCurrentUserProfile()).thenReturn(userProfile);
        
        // Act & Assert
        mockMvc.perform(get("/api/secure/profile"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("testuser"));
    }
    
    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    @DisplayName("Should allow admin access to admin endpoint")
    void shouldAllowAdminAccessToAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/secure/admin/users"))
            .andExpect(status().isOk());
    }
    
    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    @DisplayName("Should deny user access to admin endpoint")
    void shouldDenyUserAccessToAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/secure/admin/users"))
            .andExpect(status().isForbidden());
    }
}

// 3. Testing File Upload
@WebMvcTest(FileUploadController.class)
class FileUploadControllerWebTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private FileStorageService fileStorageService;
    
    @Test
    @DisplayName("Should upload file successfully")
    void shouldUploadFileSuccessfully() throws Exception {
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.txt",
            MediaType.TEXT_PLAIN_VALUE,
            "Hello, World!".getBytes()
        );
        
        FileUploadResponse response = FileUploadResponse.builder()
            .fileName("test.txt")
            .fileSize(13L)
            .fileUrl("/uploads/test.txt")
            .build();
        
        when(fileStorageService.storeFile(any(MultipartFile.class))).thenReturn(response);
        
        // Act & Assert
        mockMvc.perform(multipart("/api/files/upload")
                .file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fileName").value("test.txt"))
            .andExpect(jsonPath("$.fileSize").value(13))
            .andExpect(jsonPath("$.fileUrl").value("/uploads/test.txt"));
        
        verify(fileStorageService).storeFile(any(MultipartFile.class));
    }
    
    @Test
    @DisplayName("Should reject empty file upload")
    void shouldRejectEmptyFileUpload() throws Exception {
        // Arrange
        MockMultipartFile emptyFile = new MockMultipartFile(
            "file",
            "empty.txt",
            MediaType.TEXT_PLAIN_VALUE,
            new byte[0]
        );
        
        // Act & Assert
        mockMvc.perform(multipart("/api/files/upload")
                .file(emptyFile))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("File is empty"));
        
        verify(fileStorageService, never()).storeFile(any());
    }
    
    @Test
    @DisplayName("Should reject file with invalid type")
    void shouldRejectFileWithInvalidType() throws Exception {
        // Arrange
        MockMultipartFile invalidFile = new MockMultipartFile(
            "file",
            "malicious.exe",
            "application/octet-stream",
            "malicious content".getBytes()
        );
        
        // Act & Assert
        mockMvc.perform(multipart("/api/files/upload")
                .file(invalidFile))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("File type not allowed"));
    }
}

// 4. Testing Content Negotiation
@WebMvcTest(ProductController.class)
class ProductControllerContentNegotiationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private ProductService productService;
    
    private ProductDTO testProduct;
    
    @BeforeEach
    void setUp() {
        testProduct = ProductDTO.builder()
            .id(1L)
            .name("Test Product")
            .price(new BigDecimal("99.99"))
            .build();
    }
    
    @Test
    @DisplayName("Should return JSON when Accept header is application/json")
    void shouldReturnJsonWhenAcceptHeaderIsApplicationJson() throws Exception {
        // Arrange
        when(productService.findById(1L)).thenReturn(testProduct);
        
        // Act & Assert
        mockMvc.perform(get("/api/products/{id}", 1L)
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.name").value("Test Product"));
    }
    
    @Test
    @DisplayName("Should return XML when Accept header is application/xml")
    void shouldReturnXmlWhenAcceptHeaderIsApplicationXml() throws Exception {
        // Arrange
        when(productService.findById(1L)).thenReturn(testProduct);
        
        // Act & Assert
        mockMvc.perform(get("/api/products/{id}", 1L)
                .accept(MediaType.APPLICATION_XML))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_XML))
            .andExpect(xpath("/ProductDTO/name").string("Test Product"));
    }
    
    @Test
    @DisplayName("Should return 406 for unsupported media type")
    void shouldReturn406ForUnsupportedMediaType() throws Exception {
        mockMvc.perform(get("/api/products/{id}", 1L)
                .accept("application/pdf"))
            .andExpect(status().isNotAcceptable());
    }
}

// 5. Custom MockMvc Configuration
@WebMvcTest
@AutoConfigureMockMvc(addFilters = false) // Disable security filters
class CustomMockMvcTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private UserService userService;
    
    @Test
    @DisplayName("Should configure custom MockMvc settings")
    void shouldConfigureCustomMockMvcSettings() throws Exception {
        // Custom configuration allows bypassing security
        mockMvc.perform(get("/api/secure/profile"))
            .andExpect(status().isOk()); // Would normally require authentication
    }
}

// 6. Testing Exception Handling
@WebMvcTest(controllers = UserController.class)
@Import(GlobalExceptionHandler.class)
class ExceptionHandlingWebTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private UserService userService;
    
    @Test
    @DisplayName("Should handle business exception with proper error response")
    void shouldHandleBusinessExceptionWithProperErrorResponse() throws Exception {
        // Arrange
        when(userService.findById(1L)).thenThrow(
            new BusinessLogicException("User account is suspended", "ACCOUNT_SUSPENDED")
        );
        
        // Act & Assert
        mockMvc.perform(get("/api/users/{id}", 1L))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Business Logic Error"))
            .andExpect(jsonPath("$.message").value("User account is suspended"))
            .andExpect(jsonPath("$.errorCode").value("ACCOUNT_SUSPENDED"))
            .andExpect(jsonPath("$.timestamp").exists())
            .andExpect(jsonPath("$.path").value("/api/users/1"));
    }
    
    @Test
    @DisplayName("Should handle unexpected exception with generic error response")
    void shouldHandleUnexpectedExceptionWithGenericErrorResponse() throws Exception {
        // Arrange
        when(userService.findById(1L)).thenThrow(new RuntimeException("Unexpected error"));
        
        // Act & Assert
        mockMvc.perform(get("/api/users/{id}", 1L))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.error").value("Internal Server Error"))
            .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}
```

### Web Layer Testing Benefits:

| Benefit | Description | Impact |
|---------|-------------|--------|
| **Fast Execution** | Only web layer loaded | Faster test execution |
| **Focused Testing** | Tests only web concerns | Clear test boundaries |
| **Easy Mocking** | Service layer easily mocked | Isolated testing |
| **HTTP Testing** | Full HTTP request/response cycle | Realistic web testing |
| **Security Testing** | Can test security configurations | Complete web security validation |

### Follow-up Questions:
- How do you test custom argument resolvers and interceptors?
- What's the difference between @WebMvcTest and @AutoConfigureWebMvc?
- How do you test WebSocket endpoints in Spring Boot?

---

## 7.5 Data Layer Testing with @DataJpaTest

### Question:
**How do you test JPA repositories and data access layer in Spring Boot using @DataJpaTest? What are the best practices for testing database interactions?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

`@DataJpaTest` provides a test slice specifically for testing JPA repositories. It configures an in-memory database, scans for `@Entity` classes, and configures Spring Data JPA repositories while excluding other components.

**Components Loaded by @DataJpaTest:**
- JPA repositories
- `@Entity` classes
- `TestEntityManager`
- Database configuration
- Transaction management

**Components NOT Loaded:**
- `@Service`, `@Controller`, `@Component`
- Web layer components
- Full application context

### Code Example:

```java
// 1. Basic Repository Testing
@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {
    
    @Autowired
    private TestEntityManager entityManager;
    
    @Autowired
    private UserRepository userRepository;
    
    private User testUser;
    
    @BeforeEach
    void setUp() {
        testUser = User.builder()
            .username("testuser")
            .email("test@example.com")
            .password("encodedPassword")
            .firstName("Test")
            .lastName("User")
            .enabled(true)
            .build();
    }
    
    @Test
    @DisplayName("Should save and find user by username")
    void shouldSaveAndFindUserByUsername() {
        // Arrange & Act
        User savedUser = entityManager.persistAndFlush(testUser);
        
        // Assert
        Optional<User> foundUser = userRepository.findByUsername("testuser");
        
        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getId()).isEqualTo(savedUser.getId());
        assertThat(foundUser.get().getUsername()).isEqualTo("testuser");
        assertThat(foundUser.get().getEmail()).isEqualTo("test@example.com");
    }
    
    @Test
    @DisplayName("Should find user by email")
    void shouldFindUserByEmail() {
        // Arrange
        entityManager.persistAndFlush(testUser);
        
        // Act
        Optional<User> foundUser = userRepository.findByEmail("test@example.com");
        
        // Assert
        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getEmail()).isEqualTo("test@example.com");
    }
    
    @Test
    @DisplayName("Should find user by username or email")
    void shouldFindUserByUsernameOrEmail() {
        // Arrange
        entityManager.persistAndFlush(testUser);
        
        // Act & Assert - Find by username
        Optional<User> foundByUsername = userRepository.findByUsernameOrEmail("testuser", "wrong@email.com");
        assertThat(foundByUsername).isPresent();
        assertThat(foundByUsername.get().getUsername()).isEqualTo("testuser");
        
        // Act & Assert - Find by email
        Optional<User> foundByEmail = userRepository.findByUsernameOrEmail("wronguser", "test@example.com");
        assertThat(foundByEmail).isPresent();
        assertThat(foundByEmail.get().getEmail()).isEqualTo("test@example.com");
    }
    
    @Test
    @DisplayName("Should check if user exists by username")
    void shouldCheckIfUserExistsByUsername() {
        // Arrange
        entityManager.persistAndFlush(testUser);
        
        // Act & Assert
        assertThat(userRepository.existsByUsername("testuser")).isTrue();
        assertThat(userRepository.existsByUsername("nonexistent")).isFalse();
    }
    
    @Test
    @DisplayName("Should check if user exists by email")
    void shouldCheckIfUserExistsByEmail() {
        // Arrange
        entityManager.persistAndFlush(testUser);
        
        // Act & Assert
        assertThat(userRepository.existsByEmail("test@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("nonexistent@example.com")).isFalse();
    }
    
    @Test
    @DisplayName("Should find users by enabled status")
    void shouldFindUsersByEnabledStatus() {
        // Arrange
        User enabledUser = testUser;
        User disabledUser = User.builder()
            .username("disabled")
            .email("disabled@example.com")
            .password("password")
            .enabled(false)
            .build();
        
        entityManager.persistAndFlush(enabledUser);
        entityManager.persistAndFlush(disabledUser);
        
        // Act
        List<User> enabledUsers = userRepository.findByEnabled(true);
        List<User> disabledUsers = userRepository.findByEnabled(false);
        
        // Assert
        assertThat(enabledUsers).hasSize(1);
        assertThat(enabledUsers.get(0).getUsername()).isEqualTo("testuser");
        
        assertThat(disabledUsers).hasSize(1);
        assertThat(disabledUsers.get(0).getUsername()).isEqualTo("disabled");
    }
    
    @Test
    @DisplayName("Should find users created after specific date")
    void shouldFindUsersCreatedAfterSpecificDate() {
        // Arrange
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(1);
        
        User oldUser = User.builder()
            .username("olduser")
            .email("old@example.com")
            .password("password")
            .createdAt(cutoffDate.minusHours(1))
            .build();
        
        User newUser = testUser.toBuilder()
            .createdAt(cutoffDate.plusHours(1))
            .build();
        
        entityManager.persistAndFlush(oldUser);
        entityManager.persistAndFlush(newUser);
        
        // Act
        List<User> recentUsers = userRepository.findByCreatedAtAfter(cutoffDate);
        
        // Assert
        assertThat(recentUsers).hasSize(1);
        assertThat(recentUsers.get(0).getUsername()).isEqualTo("testuser");
    }
    
    @Test
    @DisplayName("Should update user last login time")
    void shouldUpdateUserLastLoginTime() {
        // Arrange
        User savedUser = entityManager.persistAndFlush(testUser);
        LocalDateTime loginTime = LocalDateTime.now();
        
        // Act
        int updatedRows = userRepository.updateLastLogin(savedUser.getId(), loginTime);
        entityManager.flush();
        entityManager.clear();
        
        // Assert
        assertThat(updatedRows).isEqualTo(1);
        
        User updatedUser = entityManager.find(User.class, savedUser.getId());
        assertThat(updatedUser.getLastLogin()).isEqualToIgnoringNanos(loginTime);
    }
    
    @Test
    @DisplayName("Should delete users by enabled status")
    void shouldDeleteUsersByEnabledStatus() {
        // Arrange
        User enabledUser = testUser;
        User disabledUser = User.builder()
            .username("disabled")
            .email("disabled@example.com")
            .password("password")
            .enabled(false)
            .build();
        
        entityManager.persistAndFlush(enabledUser);
        entityManager.persistAndFlush(disabledUser);
        
        // Act
        int deletedCount = userRepository.deleteByEnabled(false);
        entityManager.flush();
        
        // Assert
        assertThat(deletedCount).isEqualTo(1);
        
        List<User> remainingUsers = userRepository.findAll();
        assertThat(remainingUsers).hasSize(1);
        assertThat(remainingUsers.get(0).getUsername()).isEqualTo("testuser");
    }
}
```

### Follow-up Questions:
- How do you test custom JPA queries and native queries?
- What are the best practices for testing repository methods with complex relationships?
- How do you test database constraints and transaction behavior?

---

*Chapter 7 provides comprehensive coverage of testing strategies in Spring Boot, from unit testing with mocks to integration testing with real databases, ensuring robust and maintainable test suites.*