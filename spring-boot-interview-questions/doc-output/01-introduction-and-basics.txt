# Chapter 1: Introduction & Spring Boot Basics

*Pages 1-20*

---

## 1.1 What is Spring Boot and why use it?

### Question:
**What is Spring Boot and what are the main reasons to use it over traditional Spring Framework?**

**Difficulty Level:** 🟢 Beginner

### Answer:

Spring Boot is an extension of the Spring Framework that simplifies the development of production-ready applications. It provides a convention-over-configuration approach that eliminates much of the boilerplate configuration required in traditional Spring applications.

**Key reasons to use Spring Boot:**

1. **Auto-Configuration**: Automatically configures Spring applications based on dependencies in the classpath
2. **Embedded Servers**: Includes embedded Tomcat, Jetty, or Undertow servers
3. **Starter Dependencies**: Pre-configured dependency sets for common use cases
4. **Production-Ready Features**: Built-in health checks, metrics, and monitoring
5. **Minimal Configuration**: Reduces XML configuration and boilerplate code
6. **Rapid Development**: Faster application development and deployment

### Code Example:

```java
// Traditional Spring Configuration (XML-based)
<!-- applicationContext.xml -->
<beans>
    <context:component-scan base-package="com.example"/>
    <mvc:annotation-driven/>
    <bean class="org.springframework.web.servlet.view.InternalResourceViewResolver">
        <property name="prefix" value="/WEB-INF/views/"/>
        <property name="suffix" value=".jsp"/>
    </bean>
</beans>

// Spring Boot Equivalent
@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

### Follow-up Questions:
- How does Spring Boot achieve auto-configuration?
- What is the difference between @SpringBootApplication and @EnableAutoConfiguration?
- Can you disable specific auto-configurations in Spring Boot?

---

## 1.2 Spring Boot vs Spring Framework

### Question:
**What are the key differences between Spring Boot and the traditional Spring Framework?**

**Difficulty Level:** 🟢 Beginner

### Answer:

| Aspect | Spring Framework | Spring Boot |
|--------|------------------|-------------|
| **Configuration** | Extensive XML or Java configuration | Minimal configuration with auto-configuration |
| **Dependency Management** | Manual dependency management | Starter dependencies with version management |
| **Server Deployment** | External server required (Tomcat, etc.) | Embedded server included |
| **Development Time** | Longer setup and configuration time | Rapid application development |
| **Production Features** | Manual setup for monitoring, health checks | Built-in actuator endpoints |
| **Testing** | Complex test configuration | Simplified testing with test slices |

### Code Example:

```java
// Spring Framework - Manual Configuration
@Configuration
@EnableWebMvc
@ComponentScan(basePackages = "com.example")
public class WebConfig implements WebMvcConfigurer {
    
    @Bean
    public ViewResolver viewResolver() {
        InternalResourceViewResolver resolver = new InternalResourceViewResolver();
        resolver.setPrefix("/WEB-INF/views/");
        resolver.setSuffix(".jsp");
        return resolver;
    }
    
    @Bean
    public DataSource dataSource() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("com.mysql.cj.jdbc.Driver");
        dataSource.setUrl("jdbc:mysql://localhost:3306/mydb");
        dataSource.setUsername("user");
        dataSource.setPassword("password");
        return dataSource;
    }
}

// Spring Boot - Auto-Configuration
@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}

// application.properties
spring.datasource.url=jdbc:mysql://localhost:3306/mydb
spring.datasource.username=user
spring.datasource.password=password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
```

### Follow-up Questions:
- When would you choose Spring Framework over Spring Boot?
- How does Spring Boot maintain backward compatibility with Spring Framework?
- What is the performance impact of using Spring Boot's auto-configuration?

---

## 1.3 Key Features and Advantages

### Question:
**What are the key features of Spring Boot that make it popular for enterprise application development?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

**1. Auto-Configuration**
- Automatically configures Spring applications based on classpath dependencies
- Reduces boilerplate configuration code
- Provides sensible defaults that can be overridden

**2. Starter Dependencies**
- Curated sets of dependencies for specific functionality
- Eliminates version conflicts and compatibility issues
- Examples: spring-boot-starter-web, spring-boot-starter-data-jpa

**3. Embedded Servers**
- Built-in Tomcat, Jetty, or Undertow servers
- No need for external server deployment
- Simplified deployment as executable JAR files

**4. Production-Ready Features**
- Spring Boot Actuator for monitoring and management
- Health checks, metrics, and application information
- External configuration support

**5. Developer Tools**
- Automatic restart and live reload during development
- Enhanced development experience
- Remote debugging capabilities

### Code Example:

```java
// Starter Dependencies in pom.xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>
</dependencies>

// Simple REST Controller
@RestController
@RequestMapping("/api/users")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    @GetMapping
    public List<User> getAllUsers() {
        return userService.findAll();
    }
    
    @PostMapping
    public User createUser(@RequestBody User user) {
        return userService.save(user);
    }
}

// JPA Entity
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(unique = true, nullable = false)
    private String email;
    
    // Constructors, getters, setters
}
```

### Follow-up Questions:
- How do you customize auto-configuration behavior?
- What happens if you include conflicting starter dependencies?
- How does Spring Boot handle classpath scanning?

---

## 1.4 Spring Boot Architecture Overview

### Question:
**Explain the architecture of a Spring Boot application and how different components interact with each other.**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot architecture follows a layered approach with the following key components:

**1. Presentation Layer**
- Controllers handle HTTP requests
- REST endpoints and web pages
- Request/Response mapping

**2. Business Layer**
- Service classes contain business logic
- Transaction management
- Business rule validation

**3. Data Access Layer**
- Repository interfaces for data operations
- JPA entities and database mapping
- Data source configuration

**4. Cross-Cutting Concerns**
- Security, logging, monitoring
- Exception handling
- Caching and performance optimization

### Architecture Diagram:

```
┌─────────────────────────────────────────┐
│           Client Applications           │
└─────────────────┬───────────────────────┘
                  │ HTTP Requests
┌─────────────────▼───────────────────────┐
│         Presentation Layer              │
│  ┌─────────────┐  ┌─────────────────┐   │
│  │ Controllers │  │   REST APIs     │   │
│  └─────────────┘  └─────────────────┘   │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│           Business Layer                │
│  ┌─────────────┐  ┌─────────────────┐   │
│  │  Services   │  │ Business Logic  │   │
│  └─────────────┘  └─────────────────┘   │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│         Data Access Layer               │
│  ┌─────────────┐  ┌─────────────────┐   │
│  │Repositories │  │   JPA Entities  │   │
│  └─────────────┘  └─────────────────┘   │
└─────────────────┬───────────────────────┘
                  │
┌─────────────────▼───────────────────────┐
│            Database Layer               │
│         MySQL / PostgreSQL              │
└─────────────────────────────────────────┘
```

### Code Example:

```java
// Application Entry Point
@SpringBootApplication
public class EcommerceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }
}

// Controller Layer
@RestController
@RequestMapping("/api/products")
public class ProductController {
    
    @Autowired
    private ProductService productService;
    
    @GetMapping("/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable Long id) {
        Product product = productService.findById(id);
        return ResponseEntity.ok(product);
    }
}

// Service Layer
@Service
@Transactional
public class ProductService {
    
    @Autowired
    private ProductRepository productRepository;
    
    public Product findById(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException("Product not found"));
    }
    
    public Product save(Product product) {
        validateProduct(product);
        return productRepository.save(product);
    }
    
    private void validateProduct(Product product) {
        // Business validation logic
    }
}

// Repository Layer
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCategory(String category);
    List<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);
}

// Entity Layer
@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(nullable = false)
    private BigDecimal price;
    
    private String category;
    
    // Constructors, getters, setters
}
```

### Follow-up Questions:
- How does Spring Boot handle dependency injection across layers?
- What is the role of @SpringBootApplication annotation in the architecture?
- How do you implement cross-cutting concerns in Spring Boot?

---

## 1.5 Creating Your First Spring Boot Application

### Question:
**Walk me through the process of creating a simple Spring Boot application from scratch. What are the essential components needed?**

**Difficulty Level:** 🟢 Beginner

### Answer:

Creating a Spring Boot application involves several steps:

**Step 1: Project Setup**
- Use Spring Initializr (start.spring.io) or IDE
- Choose Maven/Gradle as build tool
- Select Java version and Spring Boot version
- Add required dependencies

**Step 2: Main Application Class**
- Create main class with @SpringBootApplication
- Add main method to run the application

**Step 3: Create Components**
- Controllers for handling requests
- Services for business logic
- Repositories for data access
- Configuration classes if needed

**Step 4: Configuration**
- application.properties or application.yml
- Database configuration
- Server port and other settings

### Complete Example:

```java
// 1. Main Application Class
@SpringBootApplication
public class BookstoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(BookstoreApplication.class, args);
    }
}

// 2. Entity Class
@Entity
@Table(name = "books")
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String title;
    
    @Column(nullable = false)
    private String author;
    
    @Column(nullable = false)
    private BigDecimal price;
    
    // Constructors
    public Book() {}
    
    public Book(String title, String author, BigDecimal price) {
        this.title = title;
        this.author = author;
        this.price = price;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
}

// 3. Repository Interface
@Repository
public interface BookRepository extends JpaRepository<Book, Long> {
    List<Book> findByAuthor(String author);
    List<Book> findByTitleContaining(String title);
}

// 4. Service Class
@Service
@Transactional
public class BookService {
    
    @Autowired
    private BookRepository bookRepository;
    
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }
    
    public Book getBookById(Long id) {
        return bookRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));
    }
    
    public Book saveBook(Book book) {
        return bookRepository.save(book);
    }
    
    public void deleteBook(Long id) {
        bookRepository.deleteById(id);
    }
    
    public List<Book> getBooksByAuthor(String author) {
        return bookRepository.findByAuthor(author);
    }
}

// 5. Controller Class
@RestController
@RequestMapping("/api/books")
public class BookController {
    
    @Autowired
    private BookService bookService;
    
    @GetMapping
    public ResponseEntity<List<Book>> getAllBooks() {
        List<Book> books = bookService.getAllBooks();
        return ResponseEntity.ok(books);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Book> getBookById(@PathVariable Long id) {
        Book book = bookService.getBookById(id);
        return ResponseEntity.ok(book);
    }
    
    @PostMapping
    public ResponseEntity<Book> createBook(@RequestBody Book book) {
        Book savedBook = bookService.saveBook(book);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedBook);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<Book> updateBook(@PathVariable Long id, @RequestBody Book book) {
        book.setId(id);
        Book updatedBook = bookService.saveBook(book);
        return ResponseEntity.ok(updatedBook);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/author/{author}")
    public ResponseEntity<List<Book>> getBooksByAuthor(@PathVariable String author) {
        List<Book> books = bookService.getBooksByAuthor(author);
        return ResponseEntity.ok(books);
    }
}
```

### Configuration Files:

```properties
# application.properties
server.port=8080
spring.application.name=bookstore-app

# Database Configuration
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

# JPA Configuration
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# H2 Console (for development)
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

### Maven Dependencies (pom.xml):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
        <relativePath/>
    </parent>
    
    <groupId>com.example</groupId>
    <artifactId>bookstore</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>bookstore</name>
    <description>Simple Bookstore Spring Boot Application</description>
    
    <properties>
        <java.version>17</java.version>
    </properties>
    
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        
        <dependency>
            <groupId>com.h2database</groupId>
            <artifactId>h2</artifactId>
            <scope>runtime</scope>
        </dependency>
        
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
    
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### Testing the Application:

```bash
# Run the application
mvn spring-boot:run

# Test endpoints
curl -X GET http://localhost:8080/api/books
curl -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"title":"Spring Boot in Action","author":"Craig Walls","price":45.99}'
```

### Follow-up Questions:
- How do you handle application startup events in Spring Boot?
- What is the purpose of @SpringBootApplication annotation?
- How do you configure different environments (dev, test, prod)?
- What are the alternatives to using Spring Initializr?

---

*This completes the first 5 pages of Chapter 1. The chapter continues with more fundamental concepts including Spring Boot starters, application properties, Spring Boot CLI, common annotations, and basic troubleshooting techniques.*