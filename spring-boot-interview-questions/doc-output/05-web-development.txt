# Chapter 5: Web Development with Spring Boot

*Pages 81-100*

---

## 5.1 Spring MVC in Spring Boot

### Question:
**How does Spring MVC work in Spring Boot and what are the key components of the MVC architecture?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring MVC is a web framework built on the Model-View-Controller design pattern. Spring Boot provides auto-configuration for Spring MVC, making it easy to build web applications with minimal configuration.

**Key Components:**
1. **DispatcherServlet** - Front controller that handles all requests
2. **Controllers** - Handle HTTP requests and return responses
3. **Model** - Data that is passed between controller and view
4. **View** - Presentation layer (templates, JSON, etc.)
5. **ViewResolver** - Resolves view names to actual views

### Code Example:

```java
// 1. Basic REST Controller
@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
@Validated
public class UserController {
    
    private final UserService userService;
    
    public UserController(UserService userService) {
        this.userService = userService;
    }
    
    // GET - Retrieve all users with pagination
    @GetMapping
    public ResponseEntity<Page<UserDTO>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        
        Sort.Direction direction = sortDir.equalsIgnoreCase("desc") ? 
            Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        
        Page<UserDTO> users = userService.getAllUsers(pageable);
        return ResponseEntity.ok(users);
    }
    
    // GET - Retrieve user by ID
    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUserById(@PathVariable Long id) {
        UserDTO user = userService.getUserById(id);
        return ResponseEntity.ok(user);
    }
    
    // POST - Create new user
    @PostMapping
    public ResponseEntity<UserDTO> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserDTO createdUser = userService.createUser(request);
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(createdUser.getId())
            .toUri();
        
        return ResponseEntity.created(location).body(createdUser);
    }
    
    // PUT - Update existing user
    @PutMapping("/{id}")
    public ResponseEntity<UserDTO> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        UserDTO updatedUser = userService.updateUser(id, request);
        return ResponseEntity.ok(updatedUser);
    }
    
    // PATCH - Partial update
    @PatchMapping("/{id}")
    public ResponseEntity<UserDTO> partialUpdateUser(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates) {
        UserDTO updatedUser = userService.partialUpdateUser(id, updates);
        return ResponseEntity.ok(updatedUser);
    }
    
    // DELETE - Delete user
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
    
    // GET - Search users
    @GetMapping("/search")
    public ResponseEntity<List<UserDTO>> searchUsers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String status) {
        
        UserSearchCriteria criteria = new UserSearchCriteria(name, email, status);
        List<UserDTO> users = userService.searchUsers(criteria);
        return ResponseEntity.ok(users);
    }
    
    // GET - Get users by status with custom headers
    @GetMapping("/status/{status}")
    public ResponseEntity<List<UserDTO>> getUsersByStatus(
            @PathVariable String status,
            HttpServletRequest request,
            HttpServletResponse response) {
        
        List<UserDTO> users = userService.getUsersByStatus(status);
        
        // Add custom headers
        response.setHeader("X-Total-Count", String.valueOf(users.size()));
        response.setHeader("X-Request-ID", request.getHeader("X-Request-ID"));
        
        return ResponseEntity.ok(users);
    }
}

// 2. Traditional MVC Controller (with Views)
@Controller
@RequestMapping("/web/users")
public class UserWebController {
    
    private final UserService userService;
    
    public UserWebController(UserService userService) {
        this.userService = userService;
    }
    
    // Display user list page
    @GetMapping
    public String listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<UserDTO> users = userService.getAllUsers(pageable);
        
        model.addAttribute("users", users);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", users.getTotalPages());
        
        return "users/list"; // Returns users/list.html template
    }
    
    // Display user creation form
    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("user", new CreateUserRequest());
        return "users/create";
    }
    
    // Handle user creation form submission
    @PostMapping
    public String createUser(
            @Valid @ModelAttribute CreateUserRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            return "users/create";
        }
        
        try {
            UserDTO createdUser = userService.createUser(request);
            redirectAttributes.addFlashAttribute("successMessage", 
                "User created successfully!");
            return "redirect:/web/users/" + createdUser.getId();
        } catch (Exception e) {
            bindingResult.rejectValue("email", "error.user", 
                "Email already exists");
            return "users/create";
        }
    }
    
    // Display user details
    @GetMapping("/{id}")
    public String showUser(@PathVariable Long id, Model model) {
        UserDTO user = userService.getUserById(id);
        model.addAttribute("user", user);
        return "users/detail";
    }
    
    // Display user edit form
    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        UserDTO user = userService.getUserById(id);
        UpdateUserRequest updateRequest = new UpdateUserRequest();
        updateRequest.setFirstName(user.getFirstName());
        updateRequest.setLastName(user.getLastName());
        updateRequest.setEmail(user.getEmail());
        
        model.addAttribute("user", updateRequest);
        model.addAttribute("userId", id);
        return "users/edit";
    }
    
    // Handle user update form submission
    @PostMapping("/{id}")
    public String updateUser(
            @PathVariable Long id,
            @Valid @ModelAttribute UpdateUserRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            return "users/edit";
        }
        
        userService.updateUser(id, request);
        redirectAttributes.addFlashAttribute("successMessage", 
            "User updated successfully!");
        return "redirect:/web/users/" + id;
    }
}

// 3. Advanced Controller with Content Negotiation
@RestController
@RequestMapping("/api/products")
public class ProductController {
    
    private final ProductService productService;
    
    public ProductController(ProductService productService) {
        this.productService = productService;
    }
    
    // Content negotiation - returns JSON or XML based on Accept header
    @GetMapping(produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<List<ProductDTO>> getAllProducts() {
        List<ProductDTO> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }
    
    // Multiple content types for request body
    @PostMapping(
        consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE},
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE}
    )
    public ResponseEntity<ProductDTO> createProduct(@RequestBody ProductCreateRequest request) {
        ProductDTO product = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }
    
    // File upload endpoint
    @PostMapping("/{id}/image")
    public ResponseEntity<String> uploadProductImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("File is empty");
        }
        
        // Validate file type
        String contentType = file.getContentType();
        if (!contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body("File must be an image");
        }
        
        // Validate file size (max 5MB)
        if (file.getSize() > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest().body("File size must be less than 5MB");
        }
        
        String imageUrl = productService.uploadProductImage(id, file);
        return ResponseEntity.ok(imageUrl);
    }
    
    // File download endpoint
    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> downloadProductImage(@PathVariable Long id) {
        Resource imageResource = productService.getProductImage(id);
        
        return ResponseEntity.ok()
            .contentType(MediaType.IMAGE_JPEG)
            .header(HttpHeaders.CONTENT_DISPOSITION, 
                "attachment; filename=\"product-" + id + ".jpg\"")
            .body(imageResource);
    }
    
    // Streaming response for large data
    @GetMapping(value = "/export", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> exportProducts() {
        StreamingResponseBody stream = outputStream -> {
            try (PrintWriter writer = new PrintWriter(outputStream)) {
                writer.println("ID,Name,Price,Category");
                
                productService.getAllProducts().forEach(product -> {
                    writer.printf("%d,%s,%.2f,%s%n",
                        product.getId(),
                        product.getName(),
                        product.getPrice(),
                        product.getCategory());
                });
            }
        };
        
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=products.csv")
            .body(stream);
    }
}

// 4. Request/Response DTOs
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserDTO {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String status;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
    
    // Constructors, getters, setters
    public UserDTO() {}
    
    public UserDTO(Long id, String firstName, String lastName, String email, String status) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.status = status;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

public class CreateUserRequest {
    
    @NotBlank(message = "First name is required")
    @Size(min = 2, max = 50, message = "First name must be between 2 and 50 characters")
    private String firstName;
    
    @NotBlank(message = "Last name is required")
    @Size(min = 2, max = 50, message = "Last name must be between 2 and 50 characters")
    private String lastName;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;
    
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$", 
             message = "Password must contain at least one lowercase letter, one uppercase letter, and one digit")
    private String password;
    
    // Getters and setters
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}

public class UpdateUserRequest {
    
    @Size(min = 2, max = 50, message = "First name must be between 2 and 50 characters")
    private String firstName;
    
    @Size(min = 2, max = 50, message = "Last name must be between 2 and 50 characters")
    private String lastName;
    
    @Email(message = "Email must be valid")
    private String email;
    
    // Getters and setters
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}

// 5. Web Configuration
@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {
    
    // CORS Configuration
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:3000", "https://myapp.com")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }
    
    // Interceptors
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoggingInterceptor())
            .addPathPatterns("/api/**")
            .excludePathPatterns("/api/public/**");
        
        registry.addInterceptor(new AuthenticationInterceptor())
            .addPathPatterns("/api/secure/**");
    }
    
    // View Controllers for simple mappings
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("index");
        registry.addViewController("/login").setViewName("auth/login");
        registry.addViewController("/register").setViewName("auth/register");
    }
    
    // Resource Handlers
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**")
            .addResourceLocations("classpath:/static/")
            .setCachePeriod(3600)
            .resourceChain(true)
            .addResolver(new PathResourceResolver());
        
        registry.addResourceHandler("/uploads/**")
            .addResourceLocations("file:uploads/")
            .setCachePeriod(0);
    }
    
    // Message Converters
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        // JSON converter
        MappingJackson2HttpMessageConverter jsonConverter = 
            new MappingJackson2HttpMessageConverter();
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        objectMapper.registerModule(new JavaTimeModule());
        jsonConverter.setObjectMapper(objectMapper);
        converters.add(jsonConverter);
        
        // XML converter
        MappingJackson2XmlHttpMessageConverter xmlConverter = 
            new MappingJackson2XmlHttpMessageConverter();
        converters.add(xmlConverter);
    }
    
    // Content Negotiation
    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer
            .favorParameter(true)
            .parameterName("format")
            .ignoreAcceptHeader(false)
            .useRegisteredExtensionsOnly(false)
            .defaultContentType(MediaType.APPLICATION_JSON)
            .mediaType("json", MediaType.APPLICATION_JSON)
            .mediaType("xml", MediaType.APPLICATION_XML);
    }
    
    // Path Matching
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer
            .setUseTrailingSlashMatch(true)
            .setUseSuffixPatternMatch(false);
    }
}

// 6. Custom Interceptors
@Component
public class LoggingInterceptor implements HandlerInterceptor {
    
    private static final Logger logger = LoggerFactory.getLogger(LoggingInterceptor.class);
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, 
                           Object handler) throws Exception {
        String requestId = UUID.randomUUID().toString();
        request.setAttribute("requestId", requestId);
        
        logger.info("Request [{}] {} {} from {}",
            requestId,
            request.getMethod(),
            request.getRequestURI(),
            request.getRemoteAddr());
        
        return true;
    }
    
    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, 
                          Object handler, ModelAndView modelAndView) throws Exception {
        String requestId = (String) request.getAttribute("requestId");
        logger.info("Request [{}] completed with status {}", requestId, response.getStatus());
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, 
                               Object handler, Exception ex) throws Exception {
        if (ex != null) {
            String requestId = (String) request.getAttribute("requestId");
            logger.error("Request [{}] failed with exception", requestId, ex);
        }
    }
}

@Component
public class AuthenticationInterceptor implements HandlerInterceptor {
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, 
                           Object handler) throws Exception {
        String authHeader = request.getHeader("Authorization");
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.getWriter().write("{\"error\":\"Authentication required\"}");
            return false;
        }
        
        // Validate token (simplified)
        String token = authHeader.substring(7);
        if (!isValidToken(token)) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.getWriter().write("{\"error\":\"Invalid token\"}");
            return false;
        }
        
        return true;
    }
    
    private boolean isValidToken(String token) {
        // Token validation logic
        return token != null && token.length() > 10;
    }
}
```

### Spring MVC Request Processing Flow:

1. **Client Request** → DispatcherServlet
2. **Handler Mapping** → Finds appropriate controller method
3. **Handler Adapter** → Invokes controller method
4. **Controller** → Processes request and returns ModelAndView
5. **View Resolver** → Resolves view name to actual view
6. **View** → Renders response
7. **Response** → Sent back to client

### Follow-up Questions:
- How does Spring Boot auto-configure Spring MVC components?
- What is the difference between @Controller and @RestController?
- How do you handle different content types in Spring MVC?

---

## 5.2 RESTful Web Services Development

### Question:
**How do you design and implement RESTful web services in Spring Boot following REST principles and best practices?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

RESTful web services follow REST (Representational State Transfer) architectural principles. Spring Boot provides excellent support for building REST APIs with proper HTTP methods, status codes, and resource-based URLs.

### Code Example:

```java
// 1. RESTful API Design with Proper HTTP Methods
@RestController
@RequestMapping("/api/v1/books")
@Validated
public class BookController {
    
    private final BookService bookService;
    
    public BookController(BookService bookService) {
        this.bookService = bookService;
    }
    
    // GET /api/v1/books - Get all books with filtering and pagination
    @GetMapping
    public ResponseEntity<PagedResponse<BookDTO>> getAllBooks(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "title") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) @DecimalMin("0.0") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin("0.0") BigDecimal maxPrice) {
        
        BookSearchCriteria criteria = BookSearchCriteria.builder()
            .category(category)
            .author(author)
            .minPrice(minPrice)
            .maxPrice(maxPrice)
            .build();
        
        Sort.Direction direction = sortDir.equalsIgnoreCase("desc") ? 
            Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        
        Page<BookDTO> books = bookService.findBooks(criteria, pageable);
        
        PagedResponse<BookDTO> response = PagedResponse.<BookDTO>builder()
            .content(books.getContent())
            .page(books.getNumber())
            .size(books.getSize())
            .totalElements(books.getTotalElements())
            .totalPages(books.getTotalPages())
            .first(books.isFirst())
            .last(books.isLast())
            .build();
        
        return ResponseEntity.ok(response);
    }
    
    // GET /api/v1/books/{id} - Get book by ID
    @GetMapping("/{id}")
    public ResponseEntity<BookDTO> getBookById(@PathVariable @Positive Long id) {
        BookDTO book = bookService.findById(id);
        return ResponseEntity.ok(book);
    }
    
    // POST /api/v1/books - Create new book
    @PostMapping
    public ResponseEntity<BookDTO> createBook(
            @Valid @RequestBody CreateBookRequest request,
            HttpServletRequest httpRequest) {
        
        BookDTO createdBook = bookService.createBook(request);
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(createdBook.getId())
            .toUri();
        
        return ResponseEntity.created(location).body(createdBook);
    }
    
    // PUT /api/v1/books/{id} - Update entire book
    @PutMapping("/{id}")
    public ResponseEntity<BookDTO> updateBook(
            @PathVariable @Positive Long id,
            @Valid @RequestBody UpdateBookRequest request) {
        
        BookDTO updatedBook = bookService.updateBook(id, request);
        return ResponseEntity.ok(updatedBook);
    }
    
    // PATCH /api/v1/books/{id} - Partial update
    @PatchMapping("/{id}")
    public ResponseEntity<BookDTO> partialUpdateBook(
            @PathVariable @Positive Long id,
            @RequestBody JsonPatch patch) {
        
        BookDTO updatedBook = bookService.partialUpdateBook(id, patch);
        return ResponseEntity.ok(updatedBook);
    }
    
    // DELETE /api/v1/books/{id} - Delete book
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable @Positive Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }
    
    // GET /api/v1/books/{id}/reviews - Get book reviews (sub-resource)
    @GetMapping("/{id}/reviews")
    public ResponseEntity<List<ReviewDTO>> getBookReviews(@PathVariable @Positive Long id) {
        List<ReviewDTO> reviews = bookService.getBookReviews(id);
        return ResponseEntity.ok(reviews);
    }
    
    // POST /api/v1/books/{id}/reviews - Add review to book
    @PostMapping("/{id}/reviews")
    public ResponseEntity<ReviewDTO> addBookReview(
            @PathVariable @Positive Long id,
            @Valid @RequestBody CreateReviewRequest request) {
        
        ReviewDTO review = bookService.addReview(id, request);
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{reviewId}")
            .buildAndExpand(review.getId())
            .toUri();
        
        return ResponseEntity.created(location).body(review);
    }
    
    // HEAD /api/v1/books/{id} - Check if book exists
    @RequestMapping(value = "/{id}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> checkBookExists(@PathVariable @Positive Long id) {
        boolean exists = bookService.existsById(id);
        return exists ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }
    
    // OPTIONS /api/v1/books - Get allowed methods
    @RequestMapping(method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> getOptions() {
        return ResponseEntity.ok()
            .allow(HttpMethod.GET, HttpMethod.POST, HttpMethod.PUT, 
                   HttpMethod.PATCH, HttpMethod.DELETE, HttpMethod.HEAD, HttpMethod.OPTIONS)
            .build();
    }
}

// 2. Nested Resource Controller
@RestController
@RequestMapping("/api/v1/authors")
public class AuthorController {
    
    private final AuthorService authorService;
    
    public AuthorController(AuthorService authorService) {
        this.authorService = authorService;
    }
    
    // GET /api/v1/authors/{authorId}/books - Get books by author
    @GetMapping("/{authorId}/books")
    public ResponseEntity<List<BookDTO>> getBooksByAuthor(
            @PathVariable Long authorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        List<BookDTO> books = authorService.getBooksByAuthor(authorId, pageable);
        return ResponseEntity.ok(books);
    }
    
    // POST /api/v1/authors/{authorId}/books - Add book to author
    @PostMapping("/{authorId}/books")
    public ResponseEntity<BookDTO> addBookToAuthor(
            @PathVariable Long authorId,
            @Valid @RequestBody CreateBookRequest request) {
        
        BookDTO book = authorService.addBookToAuthor(authorId, request);
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(book.getId())
            .toUri();
        
        return ResponseEntity.created(location).body(book);
    }
}

// 3. Bulk Operations Controller
@RestController
@RequestMapping("/api/v1/books/bulk")
public class BookBulkController {
    
    private final BookService bookService;
    
    public BookBulkController(BookService bookService) {
        this.bookService = bookService;
    }
    
    // POST /api/v1/books/bulk - Create multiple books
    @PostMapping
    public ResponseEntity<BulkOperationResult<BookDTO>> createBooks(
            @Valid @RequestBody List<CreateBookRequest> requests) {
        
        BulkOperationResult<BookDTO> result = bookService.createBooks(requests);
        
        HttpStatus status = result.hasErrors() ? 
            HttpStatus.PARTIAL_CONTENT : HttpStatus.CREATED;
        
        return ResponseEntity.status(status).body(result);
    }
    
    // PUT /api/v1/books/bulk - Update multiple books
    @PutMapping
    public ResponseEntity<BulkOperationResult<BookDTO>> updateBooks(
            @Valid @RequestBody List<UpdateBookRequest> requests) {
        
        BulkOperationResult<BookDTO> result = bookService.updateBooks(requests);
        
        HttpStatus status = result.hasErrors() ? 
            HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
        
        return ResponseEntity.status(status).body(result);
    }
    
    // DELETE /api/v1/books/bulk - Delete multiple books
    @DeleteMapping
    public ResponseEntity<BulkOperationResult<Void>> deleteBooks(
            @RequestBody List<Long> bookIds) {
        
        BulkOperationResult<Void> result = bookService.deleteBooks(bookIds);
        
        HttpStatus status = result.hasErrors() ? 
            HttpStatus.PARTIAL_CONTENT : HttpStatus.NO_CONTENT;
        
        return ResponseEntity.status(status).body(result);
    }
}

// 4. Versioned API Controller
@RestController
@RequestMapping("/api/v2/books")
public class BookV2Controller {
    
    private final BookV2Service bookService;
    
    public BookV2Controller(BookV2Service bookService) {
        this.bookService = bookService;
    }
    
    // Enhanced book response with additional fields
    @GetMapping("/{id}")
    public ResponseEntity<BookV2DTO> getBookById(@PathVariable Long id) {
        BookV2DTO book = bookService.findById(id);
        return ResponseEntity.ok(book);
    }
    
    // Support for both v1 and v2 through content negotiation
    @GetMapping(value = "/{id}", produces = "application/vnd.api.v1+json")
    public ResponseEntity<BookDTO> getBookByIdV1(@PathVariable Long id) {
        BookDTO book = bookService.findByIdV1(id);
        return ResponseEntity.ok(book);
    }
    
    @GetMapping(value = "/{id}", produces = "application/vnd.api.v2+json")
    public ResponseEntity<BookV2DTO> getBookByIdV2(@PathVariable Long id) {
        BookV2DTO book = bookService.findById(id);
        return ResponseEntity.ok(book);
    }
}

// 5. HATEOAS Implementation
@RestController
@RequestMapping("/api/v1/books")
public class BookHateoasController {
    
    private final BookService bookService;
    
    public BookHateoasController(BookService bookService) {
        this.bookService = bookService;
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<BookDTO>> getBookWithLinks(@PathVariable Long id) {
        BookDTO book = bookService.findById(id);
        
        EntityModel<BookDTO> bookModel = EntityModel.of(book);
        
        // Add self link
        bookModel.add(linkTo(methodOn(BookHateoasController.class).getBookWithLinks(id)).withSelfRel());
        
        // Add related links
        bookModel.add(linkTo(methodOn(BookController.class).getBookReviews(id)).withRel("reviews"));
        bookModel.add(linkTo(methodOn(AuthorController.class).getBooksByAuthor(book.getAuthorId(), 0, 20)).withRel("author-books"));
        
        // Conditional links based on book state
        if (book.getStatus().equals("AVAILABLE")) {
            bookModel.add(linkTo(methodOn(BookController.class).updateBook(id, null)).withRel("update"));
            bookModel.add(linkTo(methodOn(BookController.class).deleteBook(id)).withRel("delete"));
        }
        
        return ResponseEntity.ok(bookModel);
    }
    
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<BookDTO>>> getAllBooksWithLinks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<BookDTO> books = bookService.findAll(pageable);
        
        List<EntityModel<BookDTO>> bookModels = books.getContent().stream()
            .map(book -> {
                EntityModel<BookDTO> bookModel = EntityModel.of(book);
                bookModel.add(linkTo(methodOn(BookHateoasController.class)
                    .getBookWithLinks(book.getId())).withSelfRel());
                return bookModel;
            })
            .collect(Collectors.toList());
        
        CollectionModel<EntityModel<BookDTO>> collectionModel = 
            CollectionModel.of(bookModels);
        
        // Add pagination links
        collectionModel.add(linkTo(methodOn(BookHateoasController.class)
            .getAllBooksWithLinks(page, size)).withSelfRel());
        
        if (page > 0) {
            collectionModel.add(linkTo(methodOn(BookHateoasController.class)
                .getAllBooksWithLinks(page - 1, size)).withRel("prev"));
        }
        
        if (page < books.getTotalPages() - 1) {
            collectionModel.add(linkTo(methodOn(BookHateoasController.class)
                .getAllBooksWithLinks(page + 1, size)).withRel("next"));
        }
        
        return ResponseEntity.ok(collectionModel);
    }
}

// 6. Response DTOs and Models
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BookDTO {
    private Long id;
    private String title;
    private String isbn;
    private String description;
    private BigDecimal price;
    private String category;
    private Long authorId;
    private String authorName;
    private String status;
    private Integer stockQuantity;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate publishedDate;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
    
    // Constructors, getters, setters
    public BookDTO() {}
    
    // Builder pattern for easier construction
    public static BookDTOBuilder builder() {
        return new BookDTOBuilder();
    }
    
    public static class BookDTOBuilder {
        private BookDTO book = new BookDTO();
        
        public BookDTOBuilder id(Long id) {
            book.id = id;
            return this;
        }
        
        public BookDTOBuilder title(String title) {
            book.title = title;
            return this;
        }
        
        public BookDTOBuilder isbn(String isbn) {
            book.isbn = isbn;
            return this;
        }
        
        public BookDTOBuilder price(BigDecimal price) {
            book.price = price;
            return this;
        }
        
        public BookDTO build() {
            return book;
        }
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
    
    public LocalDate getPublishedDate() { return publishedDate; }
    public void setPublishedDate(LocalDate publishedDate) { this.publishedDate = publishedDate; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

// Paged Response Wrapper
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PagedResponse<T> {
    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean first;
    private boolean last;
    
    // Builder pattern
    public static <T> PagedResponseBuilder<T> builder() {
        return new PagedResponseBuilder<>();
    }
    
    public static class PagedResponseBuilder<T> {
        private PagedResponse<T> response = new PagedResponse<>();
        
        public PagedResponseBuilder<T> content(List<T> content) {
            response.content = content;
            return this;
        }
        
        public PagedResponseBuilder<T> page(int page) {
            response.page = page;
            return this;
        }
        
        public PagedResponseBuilder<T> size(int size) {
            response.size = size;
            return this;
        }
        
        public PagedResponseBuilder<T> totalElements(long totalElements) {
            response.totalElements = totalElements;
            return this;
        }
        
        public PagedResponseBuilder<T> totalPages(int totalPages) {
            response.totalPages = totalPages;
            return this;
        }
        
        public PagedResponseBuilder<T> first(boolean first) {
            response.first = first;
            return this;
        }
        
        public PagedResponseBuilder<T> last(boolean last) {
            response.last = last;
            return this;
        }
        
        public PagedResponse<T> build() {
            return response;
        }
    }
    
    // Getters and setters
    public List<T> getContent() { return content; }
    public void setContent(List<T> content) { this.content = content; }
    
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
    
    public long getTotalElements() { return totalElements; }
    public void setTotalElements(long totalElements) { this.totalElements = totalElements; }
    
    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
    
    public boolean isFirst() { return first; }
    public void setFirst(boolean first) { this.first = first; }
    
    public boolean isLast() { return last; }
    public void setLast(boolean last) { this.last = last; }
}

// Bulk Operation Result
public class BulkOperationResult<T> {
    private List<T> successful;
    private List<BulkOperationError> errors;
    private int totalProcessed;
    private int successCount;
    private int errorCount;
    
    public BulkOperationResult() {
        this.successful = new ArrayList<>();
        this.errors = new ArrayList<>();
    }
    
    public boolean hasErrors() {
        return !errors.isEmpty();
    }
    
    public void addSuccess(T item) {
        successful.add(item);
        successCount++;
        totalProcessed++;
    }
    
    public void addError(int index, String message, Object item) {
        errors.add(new BulkOperationError(index, message, item));
        errorCount++;
        totalProcessed++;
    }
    
    // Getters and setters
    public List<T> getSuccessful() { return successful; }
    public void setSuccessful(List<T> successful) { this.successful = successful; }
    
    public List<BulkOperationError> getErrors() { return errors; }
    public void setErrors(List<BulkOperationError> errors) { this.errors = errors; }
    
    public int getTotalProcessed() { return totalProcessed; }
    public void setTotalProcessed(int totalProcessed) { this.totalProcessed = totalProcessed; }
    
    public int getSuccessCount() { return successCount; }
    public void setSuccessCount(int successCount) { this.successCount = successCount; }
    
    public int getErrorCount() { return errorCount; }
    public void setErrorCount(int errorCount) { this.errorCount = errorCount; }
    
    public static class BulkOperationError {
        private int index;
        private String message;
        private Object item;
        
        public BulkOperationError(int index, String message, Object item) {
            this.index = index;
            this.message = message;
            this.item = item;
        }
        
        // Getters and setters
        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }
        
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        
        public Object getItem() { return item; }
        public void setItem(Object item) { this.item = item; }
    }
}
```

### REST API Best Practices:

| Principle | Implementation | Example |
|-----------|----------------|---------|
| **Resource-based URLs** | Use nouns, not verbs | `/api/books` not `/api/getBooks` |
| **HTTP Methods** | Use appropriate methods | GET, POST, PUT, PATCH, DELETE |
| **Status Codes** | Return meaningful codes | 200, 201, 400, 404, 500 |
| **Stateless** | No server-side sessions | Use tokens for authentication |
| **Cacheable** | Support HTTP caching | ETags, Cache-Control headers |
| **Layered System** | Support intermediaries | Proxies, load balancers |

### Follow-up Questions:
- How do you implement proper error handling in REST APIs?
- What are the differences between PUT and PATCH methods?
- How do you version REST APIs effectively?

---

## 5.3 Request Mapping and HTTP Methods

### Question:
**How do you handle different HTTP methods and request mappings in Spring Boot? What are the best practices for parameter binding?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot provides comprehensive support for handling HTTP requests through various annotations and parameter binding mechanisms. Understanding these is crucial for building robust web applications.

### Code Example:

```java
// 1. Comprehensive Request Mapping Examples
@RestController
@RequestMapping("/api/v1/products")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ProductRequestMappingController {
    
    private final ProductService productService;
    
    public ProductRequestMappingController(ProductService productService) {
        this.productService = productService;
    }
    
    // Multiple HTTP methods on same endpoint
    @RequestMapping(value = "/{id}", method = {RequestMethod.GET, RequestMethod.HEAD})
    public ResponseEntity<ProductDTO> getProductMultiMethod(@PathVariable Long id) {
        ProductDTO product = productService.findById(id);
        return ResponseEntity.ok(product);
    }
    
    // Path variables with regex patterns
    @GetMapping("/code/{productCode:[A-Z]{2}\\d{4}}")
    public ResponseEntity<ProductDTO> getProductByCode(@PathVariable String productCode) {
        ProductDTO product = productService.findByCode(productCode);
        return ResponseEntity.ok(product);
    }
    
    // Multiple path variables
    @GetMapping("/category/{categoryId}/brand/{brandId}")
    public ResponseEntity<List<ProductDTO>> getProductsByCategoryAndBrand(
            @PathVariable Long categoryId,
            @PathVariable Long brandId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        List<ProductDTO> products = productService.findByCategoryAndBrand(categoryId, brandId, pageable);
        return ResponseEntity.ok(products);
    }
    
    // Optional path variables
    @GetMapping({"/search", "/search/{category}"})
    public ResponseEntity<List<ProductDTO>> searchProducts(
            @PathVariable(required = false) String category,
            @RequestParam String query,
            @RequestParam(defaultValue = "0") BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
            .category(category)
            .query(query)
            .minPrice(minPrice)
            .maxPrice(maxPrice)
            .build();
        
        List<ProductDTO> products = productService.searchProducts(criteria);
        return ResponseEntity.ok(products);
    }
    
    // Request parameters with validation
    @GetMapping("/filter")
    public ResponseEntity<List<ProductDTO>> filterProducts(
            @RequestParam @NotBlank String category,
            @RequestParam @DecimalMin("0.0") BigDecimal minPrice,
            @RequestParam @DecimalMax("10000.0") BigDecimal maxPrice,
            @RequestParam @Min(1) @Max(100) int limit,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") @Pattern(regexp = "asc|desc") String sortDir) {
        
        ProductFilterRequest filter = ProductFilterRequest.builder()
            .category(category)
            .minPrice(minPrice)
            .maxPrice(maxPrice)
            .limit(limit)
            .sortBy(sortBy)
            .sortDirection(sortDir)
            .build();
        
        List<ProductDTO> products = productService.filterProducts(filter);
        return ResponseEntity.ok(products);
    }
    
    // Request parameter collections
    @GetMapping("/bulk")
    public ResponseEntity<List<ProductDTO>> getProductsByIds(
            @RequestParam List<Long> ids,
            @RequestParam(required = false) Set<String> fields) {
        
        List<ProductDTO> products = productService.findByIds(ids);
        
        if (fields != null && !fields.isEmpty()) {
            products = productService.filterFields(products, fields);
        }
        
        return ResponseEntity.ok(products);
    }
    
    // Matrix variables (requires explicit configuration)
    @GetMapping("/matrix/{category}")
    public ResponseEntity<List<ProductDTO>> getProductsWithMatrix(
            @PathVariable String category,
            @MatrixVariable Map<String, String> filters) {
        
        ProductMatrixFilter matrixFilter = ProductMatrixFilter.builder()
            .category(category)
            .filters(filters)
            .build();
        
        List<ProductDTO> products = productService.findWithMatrixFilters(matrixFilter);
        return ResponseEntity.ok(products);
    }
    
    // Request headers
    @GetMapping("/{id}/details")
    public ResponseEntity<ProductDetailDTO> getProductDetails(
            @PathVariable Long id,
            @RequestHeader("Accept-Language") String language,
            @RequestHeader(value = "User-Agent", required = false) String userAgent,
            @RequestHeader Map<String, String> headers) {
        
        ProductDetailDTO product = productService.findDetailById(id, language);
        
        // Log user agent for analytics
        if (userAgent != null) {
            productService.logUserAgent(id, userAgent);
        }
        
        return ResponseEntity.ok(product);
    }
    
    // Cookies
    @GetMapping("/recommendations")
    public ResponseEntity<List<ProductDTO>> getRecommendations(
            @CookieValue(value = "sessionId", required = false) String sessionId,
            @CookieValue(value = "preferences", defaultValue = "{}") String preferences) {
        
        List<ProductDTO> recommendations = productService.getRecommendations(sessionId, preferences);
        return ResponseEntity.ok(recommendations);
    }
    
    // Request body with different content types
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<ProductDTO> createProduct(@Valid @RequestBody CreateProductRequest request) {
        ProductDTO product = productService.createProduct(request);
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(product.getId())
            .toUri();
        
        return ResponseEntity.created(location).body(product);
    }
    
    // Form data handling
    @PostMapping(value = "/form", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<ProductDTO> createProductFromForm(
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam BigDecimal price,
            @RequestParam String category,
            @RequestParam(required = false) MultipartFile image) {
        
        CreateProductRequest request = CreateProductRequest.builder()
            .name(name)
            .description(description)
            .price(price)
            .category(category)
            .build();
        
        ProductDTO product = productService.createProduct(request);
        
        if (image != null && !image.isEmpty()) {
            productService.uploadProductImage(product.getId(), image);
        }
        
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }
}

// 2. Advanced Parameter Binding
@RestController
@RequestMapping("/api/v1/orders")
public class OrderParameterBindingController {
    
    private final OrderService orderService;
    
    public OrderParameterBindingController(OrderService orderService) {
        this.orderService = orderService;
    }
    
    // Custom object parameter binding
    @GetMapping("/search")
    public ResponseEntity<List<OrderDTO>> searchOrders(OrderSearchRequest searchRequest) {
        List<OrderDTO> orders = orderService.searchOrders(searchRequest);
        return ResponseEntity.ok(orders);
    }
    
    // Date and time parameter binding
    @GetMapping("/date-range")
    public ResponseEntity<List<OrderDTO>> getOrdersByDateRange(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) 
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime specificTime) {
        
        List<OrderDTO> orders = orderService.findByDateRange(startDate, endDate, specificTime);
        return ResponseEntity.ok(orders);
    }
    
    // Custom converter for enum parameters
    @GetMapping("/status/{status}")
    public ResponseEntity<List<OrderDTO>> getOrdersByStatus(
            @PathVariable OrderStatus status,
            @RequestParam(required = false) Set<OrderStatus> excludeStatuses) {
        
        List<OrderDTO> orders = orderService.findByStatus(status, excludeStatuses);
        return ResponseEntity.ok(orders);
    }
    
    // Complex nested object binding
    @PostMapping("/complex")
    public ResponseEntity<OrderDTO> createComplexOrder(
            @Valid @RequestBody ComplexOrderRequest request,
            @RequestParam(required = false) String promoCode,
            @RequestHeader(value = "X-Customer-ID", required = false) Long customerId) {
        
        if (customerId != null) {
            request.setCustomerId(customerId);
        }
        
        OrderDTO order = orderService.createComplexOrder(request, promoCode);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }
}

// 3. Custom Parameter Resolvers
@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {
    
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class) &&
               parameter.getParameterType().equals(UserDTO.class);
    }
    
    @Override
    public Object resolveArgument(MethodParameter parameter, 
                                ModelAndViewContainer mavContainer,
                                NativeWebRequest webRequest, 
                                WebDataBinderFactory binderFactory) throws Exception {
        
        String authHeader = webRequest.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return extractUserFromToken(token);
        }
        
        return null;
    }
    
    private UserDTO extractUserFromToken(String token) {
        // Token parsing logic
        return UserDTO.builder()
            .id(1L)
            .username("user")
            .email("user@example.com")
            .build();
    }
}

// Custom annotation for current user
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {
}

// 4. Using Custom Parameter Resolver
@RestController
@RequestMapping("/api/v1/user")
public class UserContextController {
    
    private final UserService userService;
    
    public UserContextController(UserService userService) {
        this.userService = userService;
    }
    
    @GetMapping("/profile")
    public ResponseEntity<UserProfileDTO> getCurrentUserProfile(@CurrentUser UserDTO currentUser) {
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        UserProfileDTO profile = userService.getUserProfile(currentUser.getId());
        return ResponseEntity.ok(profile);
    }
    
    @GetMapping("/orders")
    public ResponseEntity<List<OrderDTO>> getCurrentUserOrders(
            @CurrentUser UserDTO currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        Pageable pageable = PageRequest.of(page, size);
        List<OrderDTO> orders = userService.getUserOrders(currentUser.getId(), pageable);
        return ResponseEntity.ok(orders);
    }
}

// 5. Request/Response DTOs with Validation
public class OrderSearchRequest {
    
    @Size(min = 3, max = 50, message = "Customer name must be between 3 and 50 characters")
    private String customerName;
    
    @Email(message = "Invalid email format")
    private String customerEmail;
    
    @Past(message = "Start date must be in the past")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;
    
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;
    
    @DecimalMin(value = "0.0", message = "Minimum amount must be positive")
    private BigDecimal minAmount;
    
    @DecimalMax(value = "100000.0", message = "Maximum amount cannot exceed 100,000")
    private BigDecimal maxAmount;
    
    private Set<OrderStatus> statuses;
    
    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size cannot exceed 100")
    private Integer pageSize = 20;
    
    @Min(value = 0, message = "Page number must be non-negative")
    private Integer pageNumber = 0;
    
    @Pattern(regexp = "orderDate|customerName|totalAmount", 
             message = "Sort field must be one of: orderDate, customerName, totalAmount")
    private String sortBy = "orderDate";
    
    @Pattern(regexp = "asc|desc", message = "Sort direction must be 'asc' or 'desc'")
    private String sortDirection = "desc";
    
    // Custom validation
    @AssertTrue(message = "End date must be after start date")
    public boolean isValidDateRange() {
        if (startDate == null || endDate == null) {
            return true;
        }
        return endDate.isAfter(startDate) || endDate.isEqual(startDate);
    }
    
    @AssertTrue(message = "Maximum amount must be greater than minimum amount")
    public boolean isValidAmountRange() {
        if (minAmount == null || maxAmount == null) {
            return true;
        }
        return maxAmount.compareTo(minAmount) >= 0;
    }
    
    // Getters and setters
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
    
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public BigDecimal getMinAmount() { return minAmount; }
    public void setMinAmount(BigDecimal minAmount) { this.minAmount = minAmount; }
    
    public BigDecimal getMaxAmount() { return maxAmount; }
    public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }
    
    public Set<OrderStatus> getStatuses() { return statuses; }
    public void setStatuses(Set<OrderStatus> statuses) { this.statuses = statuses; }
    
    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }
    
    public Integer getPageNumber() { return pageNumber; }
    public void setPageNumber(Integer pageNumber) { this.pageNumber = pageNumber; }
    
    public String getSortBy() { return sortBy; }
    public void setSortBy(String sortBy) { this.sortBy = sortBy; }
    
    public String getSortDirection() { return sortDirection; }
    public void setSortDirection(String sortDirection) { this.sortDirection = sortDirection; }
}

// 6. Configuration for Custom Resolvers and Converters
@Configuration
public class WebMvcConfiguration implements WebMvcConfigurer {
    
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CurrentUserArgumentResolver());
    }
    
    @Override
    public void addFormatters(FormatterRegistry registry) {
        // Custom converter for OrderStatus enum
        registry.addConverter(new StringToOrderStatusConverter());
        
        // Custom formatter for BigDecimal
        registry.addFormatter(new CurrencyFormatter());
    }
    
    // Enable matrix variables
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        UrlPathHelper urlPathHelper = new UrlPathHelper();
        urlPathHelper.setRemoveSemicolonContent(false);
        configurer.setUrlPathHelper(urlPathHelper);
    }
}

// Custom Converters
public class StringToOrderStatusConverter implements Converter<String, OrderStatus> {
    
    @Override
    public OrderStatus convert(String source) {
        try {
            return OrderStatus.valueOf(source.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid order status: " + source);
        }
    }
}

public class CurrencyFormatter implements Formatter<BigDecimal> {
    
    @Override
    public BigDecimal parse(String text, Locale locale) throws ParseException {
        NumberFormat format = NumberFormat.getCurrencyInstance(locale);
        Number number = format.parse(text);
        return BigDecimal.valueOf(number.doubleValue());
    }
    
    @Override
    public String print(BigDecimal object, Locale locale) {
        NumberFormat format = NumberFormat.getCurrencyInstance(locale);
        return format.format(object);
    }
}

// 7. HTTP Method Specific Controllers
@RestController
@RequestMapping("/api/v1/resources")
public class HttpMethodController {
    
    // GET - Safe and idempotent
    @GetMapping("/{id}")
    public ResponseEntity<ResourceDTO> getResource(@PathVariable Long id) {
        ResourceDTO resource = resourceService.findById(id);
        return ResponseEntity.ok()
            .eTag(String.valueOf(resource.getVersion()))
            .lastModified(resource.getLastModified())
            .body(resource);
    }
    
    // POST - Not safe, not idempotent
    @PostMapping
    public ResponseEntity<ResourceDTO> createResource(@Valid @RequestBody CreateResourceRequest request) {
        ResourceDTO resource = resourceService.createResource(request);
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(resource.getId())
            .toUri();
        
        return ResponseEntity.created(location).body(resource);
    }
    
    // PUT - Not safe, but idempotent
    @PutMapping("/{id}")
    public ResponseEntity<ResourceDTO> updateResource(
            @PathVariable Long id,
            @Valid @RequestBody UpdateResourceRequest request,
            @RequestHeader(value = "If-Match", required = false) String ifMatch) {
        
        // Optimistic locking with ETag
        if (ifMatch != null) {
            ResourceDTO currentResource = resourceService.findById(id);
            if (!ifMatch.equals(String.valueOf(currentResource.getVersion()))) {
                return ResponseEntity.status(HttpStatus.PRECONDITION_FAILED).build();
            }
        }
        
        ResourceDTO resource = resourceService.updateResource(id, request);
        return ResponseEntity.ok()
            .eTag(String.valueOf(resource.getVersion()))
            .body(resource);
    }
    
    // PATCH - Not safe, not idempotent
    @PatchMapping("/{id}")
    public ResponseEntity<ResourceDTO> partialUpdateResource(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates) {
        
        ResourceDTO resource = resourceService.partialUpdateResource(id, updates);
        return ResponseEntity.ok()
            .eTag(String.valueOf(resource.getVersion()))
            .body(resource);
    }
    
    // DELETE - Not safe, but idempotent
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResource(@PathVariable Long id) {
        resourceService.deleteResource(id);
        return ResponseEntity.noContent().build();
    }
    
    // HEAD - Safe and idempotent (like GET but without body)
    @RequestMapping(value = "/{id}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> checkResourceExists(@PathVariable Long id) {
        ResourceDTO resource = resourceService.findById(id);
        return ResponseEntity.ok()
            .eTag(String.valueOf(resource.getVersion()))
            .lastModified(resource.getLastModified())
            .build();
    }
    
    // OPTIONS - Safe and idempotent
    @RequestMapping(method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> getResourceOptions() {
        return ResponseEntity.ok()
            .allow(HttpMethod.GET, HttpMethod.POST, HttpMethod.PUT, 
                   HttpMethod.PATCH, HttpMethod.DELETE, HttpMethod.HEAD, HttpMethod.OPTIONS)
            .header("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS")
            .build();
    }
}
```

### HTTP Methods Summary:

| Method | Safe | Idempotent | Use Case |
|--------|------|------------|----------|
| **GET** | ✅ | ✅ | Retrieve data |
| **POST** | ❌ | ❌ | Create new resource |
| **PUT** | ❌ | ✅ | Update entire resource |
| **PATCH** | ❌ | ❌ | Partial update |
| **DELETE** | ❌ | ✅ | Remove resource |
| **HEAD** | ✅ | ✅ | Check resource existence |
| **OPTIONS** | ✅ | ✅ | Get allowed methods |

### Follow-up Questions:
- How do you handle complex parameter validation in Spring Boot?
- What are the differences between @RequestParam and @PathVariable?
- How do you implement custom parameter resolvers?

---

## 5.4 Exception Handling Strategies

### Question:
**How do you implement comprehensive exception handling in Spring Boot web applications? What are the different approaches available?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Spring Boot provides multiple ways to handle exceptions in web applications. A well-designed exception handling strategy improves user experience and makes debugging easier.

### Code Example:

```java
// 1. Global Exception Handler with @ControllerAdvice
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    // Handle validation errors
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        log.warn("Validation error: {}", ex.getMessage());
        
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> 
            fieldErrors.put(error.getField(), error.getDefaultMessage()));
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Validation Failed")
            .message("Request validation failed")
            .path(getCurrentPath())
            .fieldErrors(fieldErrors)
            .build();
        
        return ResponseEntity.badRequest().body(errorResponse);
    }
    
    // Handle constraint violation errors
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        log.warn("Constraint violation: {}", ex.getMessage());
        
        Map<String, String> violations = new HashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String propertyPath = violation.getPropertyPath().toString();
            String message = violation.getMessage();
            violations.put(propertyPath, message);
        });
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Constraint Violation")
            .message("Request parameters validation failed")
            .path(getCurrentPath())
            .fieldErrors(violations)
            .build();
        
        return ResponseEntity.badRequest().body(errorResponse);
    }
    
    // Handle custom business exceptions
    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        log.warn("Resource not found: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.NOT_FOUND.value())
            .error("Resource Not Found")
            .message(ex.getMessage())
            .path(getCurrentPath())
            .resourceType(ex.getResourceType())
            .resourceId(ex.getResourceId())
            .build();
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }
    
    // Handle business logic exceptions
    @ExceptionHandler(BusinessLogicException.class)
    public ResponseEntity<ErrorResponse> handleBusinessLogic(BusinessLogicException ex) {
        log.warn("Business logic error: {}", ex.getMessage());
        
        HttpStatus status = determineHttpStatus(ex.getErrorCode());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(status.value())
            .error("Business Logic Error")
            .message(ex.getMessage())
            .path(getCurrentPath())
            .errorCode(ex.getErrorCode())
            .details(ex.getDetails())
            .build();
        
        return ResponseEntity.status(status).body(errorResponse);
    }
    
    // Handle authentication errors
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        log.warn("Authentication error: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.UNAUTHORIZED.value())
            .error("Authentication Failed")
            .message("Authentication is required to access this resource")
            .path(getCurrentPath())
            .build();
        
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
    }
    
    // Handle authorization errors
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.FORBIDDEN.value())
            .error("Access Denied")
            .message("You don't have permission to access this resource")
            .path(getCurrentPath())
            .build();
        
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errorResponse);
    }
    
    // Handle HTTP method not supported
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        log.warn("Method not supported: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.METHOD_NOT_ALLOWED.value())
            .error("Method Not Allowed")
            .message(String.format("HTTP method '%s' is not supported for this endpoint", ex.getMethod()))
            .path(getCurrentPath())
            .supportedMethods(Arrays.asList(ex.getSupportedMethods()))
            .build();
        
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
            .allow(ex.getSupportedHttpMethods().toArray(new HttpMethod[0]))
            .body(errorResponse);
    }
    
    // Handle media type not supported
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        log.warn("Media type not supported: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value())
            .error("Unsupported Media Type")
            .message(String.format("Media type '%s' is not supported", ex.getContentType()))
            .path(getCurrentPath())
            .supportedMediaTypes(ex.getSupportedMediaTypes().stream()
                .map(MediaType::toString)
                .collect(Collectors.toList()))
            .build();
        
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(errorResponse);
    }
    
    // Handle missing request parameters
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        log.warn("Missing request parameter: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Missing Parameter")
            .message(String.format("Required parameter '%s' of type '%s' is missing", 
                ex.getParameterName(), ex.getParameterType()))
            .path(getCurrentPath())
            .build();
        
        return ResponseEntity.badRequest().body(errorResponse);
    }
    
    // Handle type mismatch errors
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Type mismatch error: {}", ex.getMessage());
        
        String message = String.format("Parameter '%s' should be of type '%s'", 
            ex.getName(), ex.getRequiredType().getSimpleName());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Type Mismatch")
            .message(message)
            .path(getCurrentPath())
            .build();
        
        return ResponseEntity.badRequest().body(errorResponse);
    }
    
    // Handle database constraint violations
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.error("Data integrity violation: {}", ex.getMessage());
        
        String message = "Data integrity constraint violation";
        if (ex.getCause() instanceof ConstraintViolationException) {
            message = "Duplicate entry or constraint violation";
        }
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.CONFLICT.value())
            .error("Data Integrity Violation")
            .message(message)
            .path(getCurrentPath())
            .build();
        
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }
    
    // Handle generic exceptions
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
            .error("Internal Server Error")
            .message("An unexpected error occurred")
            .path(getCurrentPath())
            .build();
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }
    
    // Helper methods
    private String getCurrentPath() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes) {
            HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
            return request.getRequestURI();
        }
        return "unknown";
    }
    
    private HttpStatus determineHttpStatus(String errorCode) {
        switch (errorCode) {
            case "INSUFFICIENT_FUNDS":
            case "INVALID_OPERATION":
                return HttpStatus.BAD_REQUEST;
            case "RESOURCE_LOCKED":
                return HttpStatus.LOCKED;
            case "QUOTA_EXCEEDED":
                return HttpStatus.TOO_MANY_REQUESTS;
            default:
                return HttpStatus.BAD_REQUEST;
        }
    }
}

// 2. Custom Exception Classes
public class ResourceNotFoundException extends RuntimeException {
    private final String resourceType;
    private final Object resourceId;
    
    public ResourceNotFoundException(String resourceType, Object resourceId) {
        super(String.format("%s with id '%s' not found", resourceType, resourceId));
        this.resourceType = resourceType;
        this.resourceId = resourceId;
    }
    
    public String getResourceType() { return resourceType; }
    public Object getResourceId() { return resourceId; }
}

public class BusinessLogicException extends RuntimeException {
    private final String errorCode;
    private final Map<String, Object> details;
    
    public BusinessLogicException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
        this.details = new HashMap<>();
    }
    
    public BusinessLogicException(String message, String errorCode, Map<String, Object> details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details != null ? details : new HashMap<>();
    }
    
    public String getErrorCode() { return errorCode; }
    public Map<String, Object> getDetails() { return details; }
}

public class ValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;
    
    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors != null ? fieldErrors : new HashMap<>();
    }
    
    public Map<String, String> getFieldErrors() { return fieldErrors; }
}

// 3. Error Response DTO
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;
    
    private int status;
    private String error;
    private String message;
    private String path;
    private String errorCode;
    private String resourceType;
    private Object resourceId;
    private Map<String, String> fieldErrors;
    private Map<String, Object> details;
    private List<String> supportedMethods;
    private List<String> supportedMediaTypes;
    
    // Builder pattern
    public static ErrorResponseBuilder builder() {
        return new ErrorResponseBuilder();
    }
    
    public static class ErrorResponseBuilder {
        private ErrorResponse errorResponse = new ErrorResponse();
        
        public ErrorResponseBuilder timestamp(LocalDateTime timestamp) {
            errorResponse.timestamp = timestamp;
            return this;
        }
        
        public ErrorResponseBuilder status(int status) {
            errorResponse.status = status;
            return this;
        }
        
        public ErrorResponseBuilder error(String error) {
            errorResponse.error = error;
            return this;
        }
        
        public ErrorResponseBuilder message(String message) {
            errorResponse.message = message;
            return this;
        }
        
        public ErrorResponseBuilder path(String path) {
            errorResponse.path = path;
            return this;
        }
        
        public ErrorResponseBuilder errorCode(String errorCode) {
            errorResponse.errorCode = errorCode;
            return this;
        }
        
        public ErrorResponseBuilder resourceType(String resourceType) {
            errorResponse.resourceType = resourceType;
            return this;
        }
        
        public ErrorResponseBuilder resourceId(Object resourceId) {
            errorResponse.resourceId = resourceId;
            return this;
        }
        
        public ErrorResponseBuilder fieldErrors(Map<String, String> fieldErrors) {
            errorResponse.fieldErrors = fieldErrors;
            return this;
        }
        
        public ErrorResponseBuilder details(Map<String, Object> details) {
            errorResponse.details = details;
            return this;
        }
        
        public ErrorResponseBuilder supportedMethods(List<String> supportedMethods) {
            errorResponse.supportedMethods = supportedMethods;
            return this;
        }
        
        public ErrorResponseBuilder supportedMediaTypes(List<String> supportedMediaTypes) {
            errorResponse.supportedMediaTypes = supportedMediaTypes;
            return this;
        }
        
        public ErrorResponse build() {
            return errorResponse;
        }
    }
    
    // Getters and setters
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
    
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    
    public Object getResourceId() { return resourceId; }
    public void setResourceId(Object resourceId) { this.resourceId = resourceId; }
    
    public Map<String, String> getFieldErrors() { return fieldErrors; }
    public void setFieldErrors(Map<String, String> fieldErrors) { this.fieldErrors = fieldErrors; }
    
    public Map<String, Object> getDetails() { return details; }
    public void setDetails(Map<String, Object> details) { this.details = details; }
    
    public List<String> getSupportedMethods() { return supportedMethods; }
    public void setSupportedMethods(List<String> supportedMethods) { this.supportedMethods = supportedMethods; }
    
    public List<String> getSupportedMediaTypes() { return supportedMediaTypes; }
    public void setSupportedMediaTypes(List<String> supportedMediaTypes) { this.supportedMediaTypes = supportedMediaTypes; }
}

// 4. Controller-Specific Exception Handler
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    
    private final PaymentService paymentService;
    
    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
    
    @PostMapping("/process")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.processPayment(request);
        return ResponseEntity.ok(response);
    }
    
    // Controller-specific exception handler
    @ExceptionHandler(InsufficientFundsException.class)
    @ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
    public ResponseEntity<ErrorResponse> handleInsufficientFunds(InsufficientFundsException ex) {
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.PAYMENT_REQUIRED.value())
            .error("Insufficient Funds")
            .message(ex.getMessage())
            .errorCode("INSUFFICIENT_FUNDS")
            .details(Map.of(
                "availableBalance", ex.getAvailableBalance(),
                "requiredAmount", ex.getRequiredAmount()
            ))
            .build();
        
        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(errorResponse);
    }
    
    @ExceptionHandler(PaymentProcessingException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ResponseEntity<ErrorResponse> handlePaymentProcessing(PaymentProcessingException ex) {
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_GATEWAY.value())
            .error("Payment Processing Error")
            .message("Payment could not be processed at this time")
            .errorCode(ex.getErrorCode())
            .details(ex.getDetails())
            .build();
        
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(errorResponse);
    }
}

// 5. Async Exception Handling
@RestController
@RequestMapping("/api/v1/async")
public class AsyncController {
    
    private final AsyncService asyncService;
    
    public AsyncController(AsyncService asyncService) {
        this.asyncService = asyncService;
    }
    
    @GetMapping("/process/{id}")
    public CompletableFuture<ResponseEntity<ProcessResult>> processAsync(@PathVariable Long id) {
        return asyncService.processAsync(id)
            .thenApply(result -> ResponseEntity.ok(result))
            .exceptionally(throwable -> {
                log.error("Async processing failed for id: {}", id, throwable);
                
                if (throwable.getCause() instanceof ResourceNotFoundException) {
                    return ResponseEntity.notFound().build();
                }
                
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
            });
    }
}

// 6. Custom Error Attributes for Error Pages
@Component
public class CustomErrorAttributes extends DefaultErrorAttributes {
    
    @Override
    public Map<String, Object> getErrorAttributes(WebRequest webRequest, ErrorAttributeOptions options) {
        Map<String, Object> errorAttributes = super.getErrorAttributes(webRequest, options);
        
        // Add custom attributes
        errorAttributes.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        errorAttributes.put("support", "contact support@example.com");
        
        // Add request ID if available
        String requestId = webRequest.getHeader("X-Request-ID");
        if (requestId != null) {
            errorAttributes.put("requestId", requestId);
        }
        
        return errorAttributes;
    }
}

// 7. Exception Handling Configuration
@Configuration
public class ExceptionHandlingConfig {
    
    @Bean
    public ErrorAttributes errorAttributes() {
        return new CustomErrorAttributes();
    }
    
    // Configure async exception handling
    @Bean
    public AsyncUncaughtExceptionHandler asyncUncaughtExceptionHandler() {
        return new SimpleAsyncUncaughtExceptionHandler();
    }
}
```

### Exception Handling Strategies:

| Strategy | Scope | Use Case | Priority |
|----------|-------|----------|----------|
| **@ExceptionHandler** | Controller | Controller-specific errors | Highest |
| **@ControllerAdvice** | Global | Application-wide errors | Medium |
| **HandlerExceptionResolver** | Global | Custom resolution logic | Lowest |
| **@ResponseStatus** | Exception class | Default HTTP status | N/A |

### Follow-up Questions:
- How do you handle exceptions in async methods?
- What is the difference between @ControllerAdvice and @RestControllerAdvice?
- How do you implement custom error pages for different HTTP status codes?

---

## 5.5 Validation and Error Handling

### Question:
**How do you implement comprehensive validation in Spring Boot applications using Bean Validation and custom validators?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot provides excellent support for validation through Bean Validation (JSR-303/JSR-380) and custom validation mechanisms. Proper validation ensures data integrity and provides meaningful feedback to users.

### Code Example:

```java
// 1. Bean Validation with Standard Annotations
public class CreateUserRequest {
    
    @NotBlank(message = "First name is required")
    @Size(min = 2, max = 50, message = "First name must be between 2 and 50 characters")
    @Pattern(regexp = "^[a-zA-Z\\s]+$", message = "First name can only contain letters and spaces")
    private String firstName;
    
    @NotBlank(message = "Last name is required")
    @Size(min = 2, max = 50, message = "Last name must be between 2 and 50 characters")
    @Pattern(regexp = "^[a-zA-Z\\s]+$", message = "Last name can only contain letters and spaces")
    private String lastName;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 100, message = "Email cannot exceed 100 characters")
    private String email;
    
    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$",
             message = "Password must contain at least one lowercase letter, one uppercase letter, one digit, and one special character")
    private String password;
    
    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfBirth;
    
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Phone number must be valid")
    private String phoneNumber;
    
    @Valid
    @NotNull(message = "Address is required")
    private AddressRequest address;
    
    @NotEmpty(message = "At least one interest must be selected")
    @Size(max = 10, message = "Cannot select more than 10 interests")
    private Set<@NotBlank(message = "Interest cannot be blank") String> interests;
    
    @DecimalMin(value = "0.0", message = "Salary must be positive")
    @DecimalMax(value = "1000000.0", message = "Salary cannot exceed 1,000,000")
    @Digits(integer = 7, fraction = 2, message = "Salary must have at most 7 integer digits and 2 decimal places")
    private BigDecimal salary;
    
    @Min(value = 18, message = "Age must be at least 18")
    @Max(value = 120, message = "Age cannot exceed 120")
    private Integer age;
    
    @AssertTrue(message = "Terms and conditions must be accepted")
    private Boolean acceptTerms;
    
    // Custom validation
    @ValidPassword
    private String confirmPassword;
    
    // Cross-field validation
    @AssertTrue(message = "Password and confirm password must match")
    public boolean isPasswordMatching() {
        return password != null && password.equals(confirmPassword);
    }
    
    @AssertTrue(message = "Age must match date of birth")
    public boolean isAgeConsistent() {
        if (dateOfBirth == null || age == null) {
            return true;
        }
        int calculatedAge = Period.between(dateOfBirth, LocalDate.now()).getYears();
        return Math.abs(calculatedAge - age) <= 1;
    }
    
    // Getters and setters
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    
    public AddressRequest getAddress() { return address; }
    public void setAddress(AddressRequest address) { this.address = address; }
    
    public Set<String> getInterests() { return interests; }
    public void setInterests(Set<String> interests) { this.interests = interests; }
    
    public BigDecimal getSalary() { return salary; }
    public void setSalary(BigDecimal salary) { this.salary = salary; }
    
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    
    public Boolean getAcceptTerms() { return acceptTerms; }
    public void setAcceptTerms(Boolean acceptTerms) { this.acceptTerms = acceptTerms; }
    
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}

// Nested validation object
public class AddressRequest {
    
    @NotBlank(message = "Street address is required")
    @Size(max = 200, message = "Street address cannot exceed 200 characters")
    private String streetAddress;
    
    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City cannot exceed 100 characters")
    private String city;
    
    @NotBlank(message = "State is required")
    @Size(min = 2, max = 50, message = "State must be between 2 and 50 characters")
    private String state;
    
    @NotBlank(message = "Postal code is required")
    @Pattern(regexp = "^\\d{5}(-\\d{4})?$", message = "Postal code must be in format 12345 or 12345-6789")
    private String postalCode;
    
    @NotBlank(message = "Country is required")
    @Size(min = 2, max = 2, message = "Country must be a 2-letter code")
    private String country;
    
    // Getters and setters
    public String getStreetAddress() { return streetAddress; }
    public void setStreetAddress(String streetAddress) { this.streetAddress = streetAddress; }
    
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
    
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
}

// 2. Custom Validation Annotations
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordValidator.class)
@Documented
public @interface ValidPassword {
    String message() default "Password does not meet security requirements";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

// Custom validator implementation
public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {
    
    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 128;
    
    @Override
    public void initialize(ValidPassword constraintAnnotation) {
        // Initialization if needed
    }
    
    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return false;
        }
        
        List<String> violations = new ArrayList<>();
        
        // Check length
        if (password.length() < MIN_LENGTH) {
            violations.add("Password must be at least " + MIN_LENGTH + " characters long");
        }
        
        if (password.length() > MAX_LENGTH) {
            violations.add("Password cannot exceed " + MAX_LENGTH + " characters");
        }
        
        // Check for lowercase letter
        if (!password.matches(".*[a-z].*")) {
            violations.add("Password must contain at least one lowercase letter");
        }
        
        // Check for uppercase letter
        if (!password.matches(".*[A-Z].*")) {
            violations.add("Password must contain at least one uppercase letter");
        }
        
        // Check for digit
        if (!password.matches(".*\\d.*")) {
            violations.add("Password must contain at least one digit");
        }
        
        // Check for special character
        if (!password.matches(".*[@$!%*?&].*")) {
            violations.add("Password must contain at least one special character (@$!%*?&)");
        }
        
        // Check for common passwords
        if (isCommonPassword(password)) {
            violations.add("Password is too common");
        }
        
        if (!violations.isEmpty()) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(String.join("; ", violations))
                .addConstraintViolation();
            return false;
        }
        
        return true;
    }
    
    private boolean isCommonPassword(String password) {
        Set<String> commonPasswords = Set.of(
            "password", "123456", "password123", "admin", "qwerty",
            "letmein", "welcome", "monkey", "dragon", "master"
        );
        return commonPasswords.contains(password.toLowerCase());
    }
}

// 3. Cross-Field Validation
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordMatchValidator.class)
@Documented
public @interface PasswordMatch {
    String message() default "Password and confirm password must match";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    
    String password();
    String confirmPassword();
}

public class PasswordMatchValidator implements ConstraintValidator<PasswordMatch, Object> {
    
    private String passwordField;
    private String confirmPasswordField;
    
    @Override
    public void initialize(PasswordMatch constraintAnnotation) {
        this.passwordField = constraintAnnotation.password();
        this.confirmPasswordField = constraintAnnotation.confirmPassword();
    }
    
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        try {
            Object password = getFieldValue(value, passwordField);
            Object confirmPassword = getFieldValue(value, confirmPasswordField);
            
            boolean valid = Objects.equals(password, confirmPassword);
            
            if (!valid) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode(confirmPasswordField)
                    .addConstraintViolation();
            }
            
            return valid;
        } catch (Exception e) {
            return false;
        }
    }
    
    private Object getFieldValue(Object object, String fieldName) throws Exception {
        Field field = object.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(object);
    }
}

// 4. Conditional Validation
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ConditionalValidator.class)
@Documented
public @interface ConditionalValidation {
    String message() default "Conditional validation failed";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    
    String conditionalProperty();
    String[] requiredProperties();
    String conditionalValue() default "true";
}

public class ConditionalValidator implements ConstraintValidator<ConditionalValidation, Object> {
    
    private String conditionalProperty;
    private String[] requiredProperties;
    private String conditionalValue;
    
    @Override
    public void initialize(ConditionalValidation constraintAnnotation) {
        this.conditionalProperty = constraintAnnotation.conditionalProperty();
        this.requiredProperties = constraintAnnotation.requiredProperties();
        this.conditionalValue = constraintAnnotation.conditionalValue();
    }
    
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        try {
            Object conditionalPropertyValue = getFieldValue(value, conditionalProperty);
            
            if (conditionalValue.equals(String.valueOf(conditionalPropertyValue))) {
                for (String requiredProperty : requiredProperties) {
                    Object requiredValue = getFieldValue(value, requiredProperty);
                    if (requiredValue == null || 
                        (requiredValue instanceof String && ((String) requiredValue).trim().isEmpty())) {
                        
                        context.disableDefaultConstraintViolation();
                        context.buildConstraintViolationWithTemplate(
                            requiredProperty + " is required when " + conditionalProperty + " is " + conditionalValue)
                            .addPropertyNode(requiredProperty)
                            .addConstraintViolation();
                        return false;
                    }
                }
            }
            
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    private Object getFieldValue(Object object, String fieldName) throws Exception {
        Field field = object.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(object);
    }
}

// 5. Validation Groups
public interface BasicValidation {}
public interface AdvancedValidation {}
public interface AdminValidation {}

public class UserRegistrationRequest {
    
    @NotBlank(groups = {BasicValidation.class, AdvancedValidation.class})
    private String username;
    
    @NotBlank(groups = {BasicValidation.class, AdvancedValidation.class})
    @Email(groups = {BasicValidation.class, AdvancedValidation.class})
    private String email;
    
    @NotBlank(groups = {BasicValidation.class, AdvancedValidation.class})
    @ValidPassword(groups = {AdvancedValidation.class})
    private String password;
    
    @NotNull(groups = {AdvancedValidation.class})
    @Past(groups = {AdvancedValidation.class})
    private LocalDate dateOfBirth;
    
    @NotBlank(groups = {AdminValidation.class})
    private String adminCode;
    
    // Getters and setters
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    
    public String getAdminCode() { return adminCode; }
    public void setAdminCode(String adminCode) { this.adminCode = adminCode; }
}

// 6. Controller with Validation
@RestController
@RequestMapping("/api/v1/users")
@Validated
public class UserValidationController {
    
    private final UserService userService;
    
    public UserValidationController(UserService userService) {
        this.userService = userService;
    }
    
    // Basic validation
    @PostMapping("/register/basic")
    public ResponseEntity<UserDTO> registerBasic(
            @Validated(BasicValidation.class) @RequestBody UserRegistrationRequest request) {
        UserDTO user = userService.registerUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }
    
    // Advanced validation
    @PostMapping("/register/advanced")
    public ResponseEntity<UserDTO> registerAdvanced(
            @Validated(AdvancedValidation.class) @RequestBody UserRegistrationRequest request) {
        UserDTO user = userService.registerUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }
    
    // Admin registration with all validations
    @PostMapping("/register/admin")
    public ResponseEntity<UserDTO> registerAdmin(
            @Validated({BasicValidation.class, AdvancedValidation.class, AdminValidation.class}) 
            @RequestBody UserRegistrationRequest request) {
        UserDTO user = userService.registerAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }
    
    // Parameter validation
    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUser(
            @PathVariable @Min(value = 1, message = "User ID must be positive") Long id) {
        UserDTO user = userService.findById(id);
        return ResponseEntity.ok(user);
    }
    
    // Request parameter validation
    @GetMapping("/search")
    public ResponseEntity<List<UserDTO>> searchUsers(
            @RequestParam @NotBlank(message = "Search query cannot be blank") String query,
            @RequestParam @Min(value = 0, message = "Page must be non-negative") int page,
            @RequestParam @Min(value = 1, message = "Size must be positive") 
            @Max(value = 100, message = "Size cannot exceed 100") int size) {
        
        List<UserDTO> users = userService.searchUsers(query, page, size);
        return ResponseEntity.ok(users);
    }
    
    // Manual validation
    @PostMapping("/validate")
    public ResponseEntity<ValidationResult> validateUser(@RequestBody CreateUserRequest request) {
        ValidationResult result = userService.validateUser(request);
        return ResponseEntity.ok(result);
    }
}

// 7. Programmatic Validation
@Service
public class ValidationService {
    
    private final Validator validator;
    
    public ValidationService(Validator validator) {
        this.validator = validator;
    }
    
    public <T> ValidationResult validate(T object, Class<?>... groups) {
        Set<ConstraintViolation<T>> violations = validator.validate(object, groups);
        
        ValidationResult result = new ValidationResult();
        result.setValid(violations.isEmpty());
        
        if (!violations.isEmpty()) {
            Map<String, String> errors = new HashMap<>();
            for (ConstraintViolation<T> violation : violations) {
                String propertyPath = violation.getPropertyPath().toString();
                String message = violation.getMessage();
                errors.put(propertyPath, message);
            }
            result.setErrors(errors);
        }
        
        return result;
    }
    
    public <T> void validateAndThrow(T object, Class<?>... groups) {
        Set<ConstraintViolation<T>> violations = validator.validate(object, groups);
        
        if (!violations.isEmpty()) {
            Map<String, String> errors = new HashMap<>();
            for (ConstraintViolation<T> violation : violations) {
                String propertyPath = violation.getPropertyPath().toString();
                String message = violation.getMessage();
                errors.put(propertyPath, message);
            }
            throw new ValidationException("Validation failed", errors);
        }
    }
}

// Validation result DTO
public class ValidationResult {
    private boolean valid;
    private Map<String, String> errors;
    
    public ValidationResult() {
        this.errors = new HashMap<>();
    }
    
    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }
    
    public Map<String, String> getErrors() { return errors; }
    public void setErrors(Map<String, String> errors) { this.errors = errors; }
}

// 8. Custom Validation Configuration
@Configuration
public class ValidationConfig {
    
    @Bean
    public Validator validator() {
        return Validation.buildDefaultValidatorFactory().getValidator();
    }
    
    @Bean
    public MethodValidationPostProcessor methodValidationPostProcessor() {
        MethodValidationPostProcessor processor = new MethodValidationPostProcessor();
        processor.setValidator(validator());
        return processor;
    }
    
    // Custom message interpolator
    @Bean
    public MessageInterpolator messageInterpolator() {
        return new CustomMessageInterpolator();
    }
}

// Custom message interpolator
public class CustomMessageInterpolator implements MessageInterpolator {
    
    private final MessageInterpolator defaultInterpolator;
    
    public CustomMessageInterpolator() {
        this.defaultInterpolator = Validation.buildDefaultValidatorFactory()
            .getMessageInterpolator();
    }
    
    @Override
    public String interpolate(String messageTemplate, Context context) {
        String interpolatedMessage = defaultInterpolator.interpolate(messageTemplate, context);
        
        // Add custom logic for message customization
        if (interpolatedMessage.contains("must not be blank")) {
            return interpolatedMessage.replace("must not be blank", "is required");
        }
        
        return interpolatedMessage;
    }
    
    @Override
    public String interpolate(String messageTemplate, Context context, Locale locale) {
        return defaultInterpolator.interpolate(messageTemplate, context, locale);
    }
}
```

### Validation Annotations Summary:

| Annotation | Use Case | Example |
|------------|----------|---------|
| **@NotNull** | Non-null values | `@NotNull String name` |
| **@NotBlank** | Non-blank strings | `@NotBlank String email` |
| **@NotEmpty** | Non-empty collections | `@NotEmpty List<String> items` |
| **@Size** | String/Collection size | `@Size(min=2, max=50) String name` |
| **@Min/@Max** | Numeric ranges | `@Min(18) Integer age` |
| **@Email** | Email format | `@Email String email` |
| **@Pattern** | Regex validation | `@Pattern(regexp="\\d+") String code` |
| **@Valid** | Nested validation | `@Valid Address address` |

### Follow-up Questions:
- How do you implement custom validation for business rules?
- What is the difference between @Valid and @Validated?
- How do you handle validation in different layers of the application?

---

## 5.6 Content Negotiation

### Question:
**How do you implement content negotiation in Spring Boot to support multiple response formats like JSON, XML, and custom formats?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Content negotiation allows a single endpoint to return different representations of the same resource based on client preferences. Spring Boot provides comprehensive support for content negotiation through various mechanisms.

### Code Example:

```java
// 1. Basic Content Negotiation Controller
@RestController
@RequestMapping("/api/v1/products")
public class ContentNegotiationController {
    
    private final ProductService productService;
    
    public ContentNegotiationController(ProductService productService) {
        this.productService = productService;
    }
    
    // Supports both JSON and XML based on Accept header
    @GetMapping(produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<List<ProductDTO>> getAllProducts() {
        List<ProductDTO> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }
    
    // Specific content type endpoints
    @GetMapping(value = "/json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ProductDTO>> getProductsAsJson() {
        List<ProductDTO> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }
    
    @GetMapping(value = "/xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<List<ProductDTO>> getProductsAsXml() {
        List<ProductDTO> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }
    
    // Custom content type
    @GetMapping(value = "/csv", produces = "text/csv")
    public ResponseEntity<String> getProductsAsCsv() {
        List<ProductDTO> products = productService.getAllProducts();
        String csv = convertToCsv(products);
        
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=products.csv")
            .body(csv);
    }
    
    // Multiple custom formats
    @GetMapping(produces = {"application/vnd.api.v1+json", "application/vnd.api.v2+json"})
    public ResponseEntity<Object> getProductsVersioned(HttpServletRequest request) {
        String acceptHeader = request.getHeader(HttpHeaders.ACCEPT);
        List<ProductDTO> products = productService.getAllProducts();
        
        if (acceptHeader != null && acceptHeader.contains("v2")) {
            // Return enhanced format for v2
            return ResponseEntity.ok(new ProductV2Response(products));
        } else {
            // Return basic format for v1
            return ResponseEntity.ok(products);
        }
    }
    
    // Content negotiation with request body
    @PostMapping(
        consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE},
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE}
    )
    public ResponseEntity<ProductDTO> createProduct(@RequestBody CreateProductRequest request) {
        ProductDTO product = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }
    
    private String convertToCsv(List<ProductDTO> products) {
        StringBuilder csv = new StringBuilder();
        csv.append("ID,Name,Price,Category\n");
        
        for (ProductDTO product : products) {
            csv.append(String.format("%d,%s,%.2f,%s\n",
                product.getId(),
                escapeCsv(product.getName()),
                product.getPrice(),
                escapeCsv(product.getCategory())));
        }
        
        return csv.toString();
    }
    
    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

// 2. Content Negotiation Configuration
@Configuration
public class ContentNegotiationConfig implements WebMvcConfigurer {
    
    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer
            // Enable path extension negotiation (e.g., /products.json)
            .favorPathExtension(false) // Deprecated in Spring 5.3
            
            // Enable parameter-based negotiation (e.g., /products?format=json)
            .favorParameter(true)
            .parameterName("format")
            
            // Use Accept header
            .ignoreAcceptHeader(false)
            
            // Default content type
            .defaultContentType(MediaType.APPLICATION_JSON)
            
            // Media type mappings
            .mediaType("json", MediaType.APPLICATION_JSON)
            .mediaType("xml", MediaType.APPLICATION_XML)
            .mediaType("csv", MediaType.parseMediaType("text/csv"))
            .mediaType("pdf", MediaType.APPLICATION_PDF)
            .mediaType("xlsx", MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }
    
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        // JSON converter (Jackson)
        MappingJackson2HttpMessageConverter jsonConverter = new MappingJackson2HttpMessageConverter();
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        jsonConverter.setObjectMapper(objectMapper);
        converters.add(jsonConverter);
        
        // XML converter (Jackson XML)
        MappingJackson2XmlHttpMessageConverter xmlConverter = new MappingJackson2XmlHttpMessageConverter();
        XmlMapper xmlMapper = new XmlMapper();
        xmlMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        xmlMapper.registerModule(new JavaTimeModule());
        xmlConverter.setObjectMapper(xmlMapper);
        converters.add(xmlConverter);
        
        // CSV converter
        converters.add(new CsvHttpMessageConverter());
        
        // PDF converter
        converters.add(new PdfHttpMessageConverter());
    }
}

// 3. Custom HTTP Message Converter for CSV
public class CsvHttpMessageConverter implements HttpMessageConverter<Object> {
    
    private static final MediaType CSV_MEDIA_TYPE = MediaType.parseMediaType("text/csv");
    
    @Override
    public boolean canRead(Class<?> clazz, MediaType mediaType) {
        return false; // We don't support reading CSV
    }
    
    @Override
    public boolean canWrite(Class<?> clazz, MediaType mediaType) {
        return CSV_MEDIA_TYPE.isCompatibleWith(mediaType);
    }
    
    @Override
    public List<MediaType> getSupportedMediaTypes() {
        return Collections.singletonList(CSV_MEDIA_TYPE);
    }
    
    @Override
    public Object read(Class<?> clazz, HttpInputMessage inputMessage) 
            throws IOException, HttpMessageNotReadableException {
        throw new UnsupportedOperationException("CSV reading not supported");
    }
    
    @Override
    public void write(Object object, MediaType contentType, HttpOutputMessage outputMessage) 
            throws IOException, HttpMessageNotWritableException {
        
        outputMessage.getHeaders().setContentType(CSV_MEDIA_TYPE);
        
        try (PrintWriter writer = new PrintWriter(outputMessage.getBody())) {
            if (object instanceof List) {
                List<?> list = (List<?>) object;
                if (!list.isEmpty()) {
                    writeCsvHeader(writer, list.get(0).getClass());
                    for (Object item : list) {
                        writeCsvRow(writer, item);
                    }
                }
            } else {
                writeCsvHeader(writer, object.getClass());
                writeCsvRow(writer, object);
            }
        }
    }
    
    private void writeCsvHeader(PrintWriter writer, Class<?> clazz) {
        Field[] fields = clazz.getDeclaredFields();
        String header = Arrays.stream(fields)
            .map(Field::getName)
            .collect(Collectors.joining(","));
        writer.println(header);
    }
    
    private void writeCsvRow(PrintWriter writer, Object object) {
        Field[] fields = object.getClass().getDeclaredFields();
        String row = Arrays.stream(fields)
            .map(field -> {
                try {
                    field.setAccessible(true);
                    Object value = field.get(object);
                    return value != null ? escapeCsv(value.toString()) : "";
                } catch (IllegalAccessException e) {
                    return "";
                }
            })
            .collect(Collectors.joining(","));
        writer.println(row);
    }
    
    private String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

// 4. Custom PDF Message Converter
public class PdfHttpMessageConverter implements HttpMessageConverter<Object> {
    
    private static final MediaType PDF_MEDIA_TYPE = MediaType.APPLICATION_PDF;
    
    @Override
    public boolean canRead(Class<?> clazz, MediaType mediaType) {
        return false;
    }
    
    @Override
    public boolean canWrite(Class<?> clazz, MediaType mediaType) {
        return PDF_MEDIA_TYPE.isCompatibleWith(mediaType);
    }
    
    @Override
    public List<MediaType> getSupportedMediaTypes() {
        return Collections.singletonList(PDF_MEDIA_TYPE);
    }
    
    @Override
    public Object read(Class<?> clazz, HttpInputMessage inputMessage) 
            throws IOException, HttpMessageNotReadableException {
        throw new UnsupportedOperationException("PDF reading not supported");
    }
    
    @Override
    public void write(Object object, MediaType contentType, HttpOutputMessage outputMessage) 
            throws IOException, HttpMessageNotWritableException {
        
        outputMessage.getHeaders().setContentType(PDF_MEDIA_TYPE);
        
        // Simple PDF generation (in real application, use libraries like iText or Apache PDFBox)
        try (OutputStream outputStream = outputMessage.getBody()) {
            generatePdf(object, outputStream);
        }
    }
    
    private void generatePdf(Object object, OutputStream outputStream) throws IOException {
        // Simplified PDF generation - in real application use proper PDF library
        String content = "PDF Content for: " + object.toString();
        outputStream.write(content.getBytes());
    }
}

// 5. Advanced Content Negotiation with Custom View Resolver
@Component
public class CustomViewResolver implements ViewResolver {
    
    @Override
    public View resolveViewName(String viewName, Locale locale) throws Exception {
        if ("csvView".equals(viewName)) {
            return new CsvView();
        } else if ("pdfView".equals(viewName)) {
            return new PdfView();
        }
        return null;
    }
}

// Custom CSV View
public class CsvView implements View {
    
    @Override
    public String getContentType() {
        return "text/csv";
    }
    
    @Override
    public void render(Map<String, ?> model, HttpServletRequest request, 
                      HttpServletResponse response) throws Exception {
        
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=data.csv");
        
        try (PrintWriter writer = response.getWriter()) {
            Object data = model.get("data");
            if (data instanceof List) {
                List<?> list = (List<?>) data;
                if (!list.isEmpty()) {
                    // Write CSV content
                    writeCsvContent(writer, list);
                }
            }
        }
    }
    
    private void writeCsvContent(PrintWriter writer, List<?> data) {
        // CSV writing logic
        writer.println("CSV content for: " + data.size() + " items");
    }
}

// 6. Content Negotiation with Request Mapping
@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    
    private final ReportService reportService;
    
    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }
    
    // Different endpoints for different formats
    @GetMapping(value = "/sales", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SalesReportDTO> getSalesReportJson() {
        SalesReportDTO report = reportService.generateSalesReport();
        return ResponseEntity.ok(report);
    }
    
    @GetMapping(value = "/sales", produces = "text/csv")
    public ResponseEntity<String> getSalesReportCsv() {
        SalesReportDTO report = reportService.generateSalesReport();
        String csv = convertReportToCsv(report);
        
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sales-report.csv")
            .body(csv);
    }
    
    @GetMapping(value = "/sales", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> getSalesReportPdf() {
        SalesReportDTO report = reportService.generateSalesReport();
        byte[] pdf = generateReportPdf(report);
        
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sales-report.pdf")
            .body(pdf);
    }
    
    // Single endpoint with content negotiation
    @GetMapping("/inventory")
    public ResponseEntity<Object> getInventoryReport(
            @RequestHeader(value = HttpHeaders.ACCEPT, defaultValue = MediaType.APPLICATION_JSON_VALUE) String acceptHeader) {
        
        InventoryReportDTO report = reportService.generateInventoryReport();
        
        if (acceptHeader.contains("text/csv")) {
            String csv = convertInventoryToCsv(report);
            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventory-report.csv")
                .body(csv);
        } else if (acceptHeader.contains("application/pdf")) {
            byte[] pdf = generateInventoryPdf(report);
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventory-report.pdf")
                .body(pdf);
        } else {
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(report);
        }
    }
    
    private String convertReportToCsv(SalesReportDTO report) {
        // Convert report to CSV format
        return "Sales Report CSV Content";
    }
    
    private byte[] generateReportPdf(SalesReportDTO report) {
        // Generate PDF from report
        return "Sales Report PDF Content".getBytes();
    }
    
    private String convertInventoryToCsv(InventoryReportDTO report) {
        // Convert inventory to CSV format
        return "Inventory Report CSV Content";
    }
    
    private byte[] generateInventoryPdf(InventoryReportDTO report) {
        // Generate PDF from inventory
        return "Inventory Report PDF Content".getBytes();
    }
}

// 7. Content Negotiation with ResponseEntity
@RestController
@RequestMapping("/api/v1/data")
public class DataController {
    
    @GetMapping("/export")
    public ResponseEntity<Object> exportData(
            @RequestParam(defaultValue = "json") String format,
            @RequestParam(required = false) String filename) {
        
        List<DataDTO> data = getExportData();
        
        switch (format.toLowerCase()) {
            case "csv":
                String csv = convertToCsv(data);
                return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/csv"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "attachment; filename=" + (filename != null ? filename : "data.csv"))
                    .body(csv);
                    
            case "xml":
                return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_XML)
                    .body(data);
                    
            case "pdf":
                byte[] pdf = generatePdf(data);
                return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "attachment; filename=" + (filename != null ? filename : "data.pdf"))
                    .body(pdf);
                    
            default:
                return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(data);
        }
    }
    
    private List<DataDTO> getExportData() {
        // Get data for export
        return Arrays.asList(
            new DataDTO(1L, "Item 1", "Description 1"),
            new DataDTO(2L, "Item 2", "Description 2")
        );
    }
    
    private String convertToCsv(List<DataDTO> data) {
        // Convert to CSV
        return "CSV content";
    }
    
    private byte[] generatePdf(List<DataDTO> data) {
        // Generate PDF
        return "PDF content".getBytes();
    }
}

// Supporting DTOs
public class ProductV2Response {
    private List<ProductDTO> products;
    private Map<String, Object> metadata;
    
    public ProductV2Response(List<ProductDTO> products) {
        this.products = products;
        this.metadata = Map.of(
            "version", "2.0",
            "timestamp", LocalDateTime.now(),
            "count", products.size()
        );
    }
    
    // Getters and setters
    public List<ProductDTO> getProducts() { return products; }
    public void setProducts(List<ProductDTO> products) { this.products = products; }
    
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
}

public class DataDTO {
    private Long id;
    private String name;
    private String description;
    
    public DataDTO(Long id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
```

### Content Negotiation Strategies:

| Strategy | Configuration | Example |
|----------|---------------|---------|
| **Accept Header** | Default behavior | `Accept: application/json` |
| **URL Parameter** | `favorParameter(true)` | `/api/data?format=xml` |
| **Path Extension** | `favorPathExtension(true)` | `/api/data.json` |
| **Custom Header** | Custom implementation | `X-Response-Format: csv` |

### Follow-up Questions:
- How do you handle content negotiation with caching?
- What are the security considerations for content negotiation?
- How do you implement custom media types for your API?

---

*This completes additional sections of Chapter 5. The chapter continues with CORS configuration, file upload/download, and WebSocket implementation to reach the full 20 pages.*
## 5.7 CORS Configuration

### Question:
**How do you configure Cross-Origin Resource Sharing (CORS) in Spring Boot to handle requests from different domains?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

CORS (Cross-Origin Resource Sharing) is a security feature that allows or restricts web applications running at one domain to access resources from another domain. Spring Boot provides multiple ways to configure CORS.

### Code Example:

```java
// 1. Global CORS Configuration
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:3000", "https://myapp.com", "https://www.myapp.com")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600); // Cache preflight response for 1 hour
        
        // Different configuration for admin endpoints
        registry.addMapping("/api/admin/**")
            .allowedOrigins("https://admin.myapp.com")
            .allowedMethods("GET", "POST", "PUT", "DELETE")
            .allowedHeaders("Authorization", "Content-Type", "X-Admin-Token")
            .allowCredentials(true)
            .maxAge(1800);
        
        // Public endpoints with more permissive CORS
        registry.addMapping("/api/public/**")
            .allowedOriginPatterns("*")
            .allowedMethods("GET", "POST")
            .allowedHeaders("Content-Type")
            .allowCredentials(false)
            .maxAge(7200);
    }
}

// 2. Controller-Level CORS Configuration
@RestController
@RequestMapping("/api/v1/products")
@CrossOrigin(
    origins = {"http://localhost:3000", "https://myapp.com"},
    methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE},
    allowedHeaders = {"Authorization", "Content-Type", "X-Requested-With"},
    allowCredentials = "true",
    maxAge = 3600
)
public class ProductCorsController {
    
    private final ProductService productService;
    
    public ProductCorsController(ProductService productService) {
        this.productService = productService;
    }
    
    @GetMapping
    public ResponseEntity<List<ProductDTO>> getAllProducts() {
        List<ProductDTO> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }
    
    // Method-specific CORS override
    @PostMapping
    @CrossOrigin(origins = "https://trusted-partner.com")
    public ResponseEntity<ProductDTO> createProduct(@RequestBody CreateProductRequest request) {
        ProductDTO product = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }
    
    // Disable CORS for specific method
    @DeleteMapping("/{id}")
    @CrossOrigin(origins = {})
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}

// 3. Bean-Based CORS Configuration
@Configuration
public class CorsConfigurationBean {
    
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // Allow specific origins
        configuration.setAllowedOrigins(Arrays.asList(
            "http://localhost:3000",
            "http://localhost:8080",
            "https://myapp.com",
            "https://www.myapp.com"
        ));
        
        // Or use patterns for dynamic origins
        configuration.setAllowedOriginPatterns(Arrays.asList(
            "https://*.myapp.com",
            "http://localhost:*"
        ));
        
        configuration.setAllowedMethods(Arrays.asList(
            "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
        ));
        
        configuration.setAllowedHeaders(Arrays.asList(
            "Authorization",
            "Content-Type",
            "X-Requested-With",
            "Accept",
            "Origin",
            "Access-Control-Request-Method",
            "Access-Control-Request-Headers"
        ));
        
        configuration.setExposedHeaders(Arrays.asList(
            "Access-Control-Allow-Origin",
            "Access-Control-Allow-Credentials",
            "X-Total-Count",
            "X-Request-ID"
        ));
        
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        
        return source;
    }
}

// 4. Environment-Specific CORS Configuration
@Configuration
@Profile("development")
public class DevelopmentCorsConfig implements WebMvcConfigurer {
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
            .allowedOriginPatterns("*")
            .allowedMethods("*")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }
}

@Configuration
@Profile("production")
public class ProductionCorsConfig implements WebMvcConfigurer {
    
    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins(allowedOrigins.toArray(new String[0]))
            .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH")
            .allowedHeaders("Authorization", "Content-Type", "X-Requested-With")
            .allowCredentials(true)
            .maxAge(3600);
    }
}

// 5. Custom CORS Filter
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CustomCorsFilter implements Filter {
    
    @Value("${app.cors.allowed-origins:http://localhost:3000}")
    private String allowedOrigins;
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        
        String origin = httpRequest.getHeader("Origin");
        
        // Check if origin is allowed
        if (isOriginAllowed(origin)) {
            httpResponse.setHeader("Access-Control-Allow-Origin", origin);
            httpResponse.setHeader("Access-Control-Allow-Credentials", "true");
            httpResponse.setHeader("Access-Control-Allow-Methods", 
                "GET, POST, PUT, DELETE, PATCH, OPTIONS");
            httpResponse.setHeader("Access-Control-Allow-Headers", 
                "Authorization, Content-Type, X-Requested-With, Accept, Origin");
            httpResponse.setHeader("Access-Control-Expose-Headers", 
                "X-Total-Count, X-Request-ID");
            httpResponse.setHeader("Access-Control-Max-Age", "3600");
        }
        
        // Handle preflight requests
        if ("OPTIONS".equalsIgnoreCase(httpRequest.getMethod())) {
            httpResponse.setStatus(HttpServletResponse.SC_OK);
            return;
        }
        
        chain.doFilter(request, response);
    }
    
    private boolean isOriginAllowed(String origin) {
        if (origin == null) {
            return false;
        }
        
        String[] allowed = allowedOrigins.split(",");
        for (String allowedOrigin : allowed) {
            if (origin.equals(allowedOrigin.trim()) || 
                origin.matches(allowedOrigin.trim().replace("*", ".*"))) {
                return true;
            }
        }
        
        return false;
    }
}
```

### Follow-up Questions:
- How do you handle CORS in microservices architecture?
- What are the security implications of CORS configuration?
- How do you debug CORS issues in production?

---

## 5.8 File Upload and Download

### Question:
**How do you implement secure file upload and download functionality in Spring Boot with proper validation and storage management?**

**Difficulty Level:** 🔴 Advanced

### Answer:

File upload and download are common requirements in web applications. Spring Boot provides comprehensive support for handling multipart files with security considerations and storage options.

### Code Example:

```java
// 1. File Upload Controller
@RestController
@RequestMapping("/api/v1/files")
@Validated
public class FileUploadController {
    
    private final FileStorageService fileStorageService;
    private final FileValidationService fileValidationService;
    
    public FileUploadController(FileStorageService fileStorageService,
                               FileValidationService fileValidationService) {
        this.fileStorageService = fileStorageService;
        this.fileValidationService = fileValidationService;
    }
    
    // Single file upload
    @PostMapping("/upload")
    public ResponseEntity<FileUploadResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String description) {
        
        // Validate file
        fileValidationService.validateFile(file);
        
        // Store file
        StoredFileInfo storedFile = fileStorageService.storeFile(file, category, description);
        
        FileUploadResponse response = FileUploadResponse.builder()
            .fileId(storedFile.getId())
            .fileName(storedFile.getOriginalName())
            .fileSize(storedFile.getSize())
            .contentType(storedFile.getContentType())
            .downloadUrl("/api/v1/files/download/" + storedFile.getId())
            .uploadedAt(storedFile.getUploadedAt())
            .build();
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    // Multiple files upload
    @PostMapping("/upload/multiple")
    public ResponseEntity<List<FileUploadResponse>> uploadMultipleFiles(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(required = false) String category) {
        
        List<FileUploadResponse> responses = new ArrayList<>();
        
        for (MultipartFile file : files) {
            try {
                fileValidationService.validateFile(file);
                StoredFileInfo storedFile = fileStorageService.storeFile(file, category, null);
                
                FileUploadResponse response = FileUploadResponse.builder()
                    .fileId(storedFile.getId())
                    .fileName(storedFile.getOriginalName())
                    .fileSize(storedFile.getSize())
                    .contentType(storedFile.getContentType())
                    .downloadUrl("/api/v1/files/download/" + storedFile.getId())
                    .uploadedAt(storedFile.getUploadedAt())
                    .build();
                
                responses.add(response);
            } catch (Exception e) {
                FileUploadResponse errorResponse = FileUploadResponse.builder()
                    .fileName(file.getOriginalFilename())
                    .error(e.getMessage())
                    .build();
                responses.add(errorResponse);
            }
        }
        
        return ResponseEntity.ok(responses);
    }
    
    // File download
    @GetMapping("/download/{fileId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileId) {
        StoredFileInfo fileInfo = fileStorageService.getFileInfo(fileId);
        Resource resource = fileStorageService.loadFileAsResource(fileId);
        
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(fileInfo.getContentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION, 
                "attachment; filename=\"" + fileInfo.getOriginalName() + "\"")
            .body(resource);
    }
    
    // Stream file download for large files
    @GetMapping("/stream/{fileId}")
    public ResponseEntity<StreamingResponseBody> streamFile(@PathVariable String fileId) {
        StoredFileInfo fileInfo = fileStorageService.getFileInfo(fileId);
        
        StreamingResponseBody stream = outputStream -> {
            try (InputStream inputStream = fileStorageService.getFileInputStream(fileId)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
            }
        };
        
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(fileInfo.getContentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION, 
                "attachment; filename=\"" + fileInfo.getOriginalName() + "\"")
            .body(stream);
    }
    
    // File information
    @GetMapping("/info/{fileId}")
    public ResponseEntity<FileInfoResponse> getFileInfo(@PathVariable String fileId) {
        StoredFileInfo fileInfo = fileStorageService.getFileInfo(fileId);
        
        FileInfoResponse response = FileInfoResponse.builder()
            .fileId(fileInfo.getId())
            .originalName(fileInfo.getOriginalName())
            .size(fileInfo.getSize())
            .contentType(fileInfo.getContentType())
            .category(fileInfo.getCategory())
            .description(fileInfo.getDescription())
            .uploadedAt(fileInfo.getUploadedAt())
            .build();
        
        return ResponseEntity.ok(response);
    }
    
    // Delete file
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> deleteFile(@PathVariable String fileId) {
        fileStorageService.deleteFile(fileId);
        return ResponseEntity.noContent().build();
    }
}

// 2. File Validation Service
@Service
public class FileValidationService {
    
    @Value("${app.file.max-size:10485760}") // 10MB default
    private long maxFileSize;
    
    @Value("${app.file.allowed-types:image/jpeg,image/png,image/gif,application/pdf,text/plain}")
    private Set<String> allowedContentTypes;
    
    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
        "exe", "bat", "cmd", "com", "pif", "scr", "vbs", "js", "jar", "sh"
    );
    
    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }
        
        validateFileSize(file);
        validateContentType(file);
        validateFileName(file);
        validateFileContent(file);
    }
    
    private void validateFileSize(MultipartFile file) {
        if (file.getSize() > maxFileSize) {
            throw new IllegalArgumentException(
                String.format("File size %d exceeds maximum allowed size %d", 
                    file.getSize(), maxFileSize));
        }
    }
    
    private void validateContentType(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !allowedContentTypes.contains(contentType)) {
            throw new IllegalArgumentException(
                String.format("Content type %s is not allowed", contentType));
        }
    }
    
    private void validateFileName(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("File name cannot be empty");
        }
        
        // Check for dangerous file extensions
        String extension = getFileExtension(fileName).toLowerCase();
        if (DANGEROUS_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                String.format("File extension %s is not allowed", extension));
        }
        
        // Check for path traversal attempts
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw new IllegalArgumentException("Invalid file name");
        }
    }
    
    private void validateFileContent(MultipartFile file) {
        try {
            // Validate file signature/magic numbers
            byte[] fileSignature = new byte[8];
            try (InputStream inputStream = file.getInputStream()) {
                int bytesRead = inputStream.read(fileSignature);
                if (bytesRead > 0) {
                    validateFileSignature(fileSignature, file.getContentType());
                }
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Cannot read file content", e);
        }
    }
    
    private void validateFileSignature(byte[] signature, String contentType) {
        // Validate file signatures to prevent file type spoofing
        if ("image/jpeg".equals(contentType)) {
            if (!(signature[0] == (byte) 0xFF && signature[1] == (byte) 0xD8)) {
                throw new IllegalArgumentException("Invalid JPEG file signature");
            }
        } else if ("image/png".equals(contentType)) {
            if (!(signature[0] == (byte) 0x89 && signature[1] == 0x50 && 
                  signature[2] == 0x4E && signature[3] == 0x47)) {
                throw new IllegalArgumentException("Invalid PNG file signature");
            }
        } else if ("application/pdf".equals(contentType)) {
            if (!(signature[0] == 0x25 && signature[1] == 0x50 && 
                  signature[2] == 0x44 && signature[3] == 0x46)) {
                throw new IllegalArgumentException("Invalid PDF file signature");
            }
        }
    }
    
    private String getFileExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        return lastDotIndex > 0 ? fileName.substring(lastDotIndex + 1) : "";
    }
}

// 3. File Storage Service
@Service
public class FileStorageService {
    
    @Value("${app.file.upload-dir:uploads}")
    private String uploadDir;
    
    private final Path fileStorageLocation;
    private final FileMetadataRepository fileMetadataRepository;
    
    public FileStorageService(@Value("${app.file.upload-dir:uploads}") String uploadDir,
                             FileMetadataRepository fileMetadataRepository) {
        this.uploadDir = uploadDir;
        this.fileMetadataRepository = fileMetadataRepository;
        this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        
        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directory", e);
        }
    }
    
    public StoredFileInfo storeFile(MultipartFile file, String category, String description) {
        String originalFileName = file.getOriginalFilename();
        String fileId = UUID.randomUUID().toString();
        String fileExtension = getFileExtension(originalFileName);
        String storedFileName = fileId + (fileExtension.isEmpty() ? "" : "." + fileExtension);
        
        try {
            // Create directory structure by date
            LocalDate today = LocalDate.now();
            Path dateDir = fileStorageLocation.resolve(
                String.format("%d/%02d/%02d", today.getYear(), today.getMonthValue(), today.getDayOfMonth()));
            Files.createDirectories(dateDir);
            
            Path targetLocation = dateDir.resolve(storedFileName);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            
            // Save metadata
            FileMetadata metadata = FileMetadata.builder()
                .id(fileId)
                .originalName(originalFileName)
                .storedName(storedFileName)
                .storedPath(targetLocation.toString())
                .size(file.getSize())
                .contentType(file.getContentType())
                .category(category)
                .description(description)
                .uploadedAt(LocalDateTime.now())
                .build();
            
            fileMetadataRepository.save(metadata);
            
            return StoredFileInfo.builder()
                .id(fileId)
                .originalName(originalFileName)
                .size(file.getSize())
                .contentType(file.getContentType())
                .category(category)
                .description(description)
                .uploadedAt(metadata.getUploadedAt())
                .build();
            
        } catch (IOException e) {
            throw new RuntimeException("Could not store file " + originalFileName, e);
        }
    }
    
    public Resource loadFileAsResource(String fileId) {
        try {
            FileMetadata metadata = fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new FileNotFoundException("File not found: " + fileId));
            
            Path filePath = Paths.get(metadata.getStoredPath()).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new FileNotFoundException("File not found: " + fileId);
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("File not found: " + fileId, e);
        }
    }
    
    public InputStream getFileInputStream(String fileId) {
        try {
            FileMetadata metadata = fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new FileNotFoundException("File not found: " + fileId));
            
            Path filePath = Paths.get(metadata.getStoredPath()).normalize();
            return Files.newInputStream(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Could not read file: " + fileId, e);
        }
    }
    
    public StoredFileInfo getFileInfo(String fileId) {
        FileMetadata metadata = fileMetadataRepository.findById(fileId)
            .orElseThrow(() -> new FileNotFoundException("File not found: " + fileId));
        
        return StoredFileInfo.builder()
            .id(metadata.getId())
            .originalName(metadata.getOriginalName())
            .size(metadata.getSize())
            .contentType(metadata.getContentType())
            .category(metadata.getCategory())
            .description(metadata.getDescription())
            .uploadedAt(metadata.getUploadedAt())
            .build();
    }
    
    public void deleteFile(String fileId) {
        FileMetadata metadata = fileMetadataRepository.findById(fileId)
            .orElseThrow(() -> new FileNotFoundException("File not found: " + fileId));
        
        try {
            Path filePath = Paths.get(metadata.getStoredPath()).normalize();
            Files.deleteIfExists(filePath);
            fileMetadataRepository.deleteById(fileId);
        } catch (IOException e) {
            throw new RuntimeException("Could not delete file: " + fileId, e);
        }
    }
    
    private String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int lastDotIndex = fileName.lastIndexOf('.');
        return lastDotIndex > 0 ? fileName.substring(lastDotIndex + 1) : "";
    }
}
```

### Follow-up Questions:
- How do you implement virus scanning for uploaded files?
- What are the best practices for storing files in cloud storage?
- How do you handle concurrent file uploads and downloads?

---

*This completes Chapter 5 with comprehensive coverage of web development topics in Spring Boot, reaching the full 20 pages with practical, interview-focused content.*