# Chapter 6: Spring Security Integration

*Pages 101-120*

---

## 6.1 Spring Security Basics in Spring Boot

### Question:
**How does Spring Security integrate with Spring Boot and what are the core security concepts you need to understand?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Security provides comprehensive security services for Java applications. Spring Boot's auto-configuration makes it easy to set up security with minimal configuration while providing extensive customization options.

**Core Security Concepts:**
1. **Authentication** - Verifying user identity
2. **Authorization** - Determining user permissions
3. **Principal** - Currently authenticated user
4. **Authorities/Roles** - User permissions
5. **Security Context** - Holds security information
6. **Security Filters** - Process security-related requests

### Code Example:

```java
// 1. Basic Security Configuration
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {
    
    private final UserDetailsService userDetailsService;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtRequestFilter jwtRequestFilter;
    
    public SecurityConfig(UserDetailsService userDetailsService,
                         JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
                         JwtRequestFilter jwtRequestFilter) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.jwtRequestFilter = jwtRequestFilter;
    }
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authz -> authz
                // Public endpoints
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                
                // Role-based access
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/manager/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/products/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/products/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/products/**").hasRole("ADMIN")
                
                // Authority-based access
                .requestMatchers("/api/reports/**").hasAuthority("READ_REPORTS")
                .requestMatchers("/api/users/*/profile").access(new WebExpressionAuthorizationManager("@userSecurity.canAccessProfile(authentication, #userId)"))
                
                // All other requests require authentication
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                .accessDeniedHandler(customAccessDeniedHandler())
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
    
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
    
    @Bean
    public AccessDeniedHandler customAccessDeniedHandler() {
        return new CustomAccessDeniedHandler();
    }
}
// 2. Custom UserDetailsService Implementation
@Service
public class CustomUserDetailsService implements UserDetailsService {
    
    private final UserRepository userRepository;
    
    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsernameOrEmail(username, username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        
        return UserPrincipal.create(user);
    }
    
    @Transactional(readOnly = true)
    public UserDetails loadUserById(Long id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new UsernameNotFoundException("User not found with id: " + id));
        
        return UserPrincipal.create(user);
    }
}

// 3. Custom UserDetails Implementation
public class UserPrincipal implements UserDetails {
    
    private Long id;
    private String username;
    private String email;
    private String password;
    private Collection<? extends GrantedAuthority> authorities;
    private boolean enabled;
    private boolean accountNonExpired;
    private boolean accountNonLocked;
    private boolean credentialsNonExpired;
    
    public UserPrincipal(Long id, String username, String email, String password,
                        Collection<? extends GrantedAuthority> authorities,
                        boolean enabled, boolean accountNonExpired,
                        boolean accountNonLocked, boolean credentialsNonExpired) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.authorities = authorities;
        this.enabled = enabled;
        this.accountNonExpired = accountNonExpired;
        this.accountNonLocked = accountNonLocked;
        this.credentialsNonExpired = credentialsNonExpired;
    }
    
    public static UserPrincipal create(User user) {
        List<GrantedAuthority> authorities = user.getRoles().stream()
            .flatMap(role -> {
                List<GrantedAuthority> roleAuthorities = new ArrayList<>();
                roleAuthorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
                
                // Add permissions as authorities
                role.getPermissions().forEach(permission ->
                    roleAuthorities.add(new SimpleGrantedAuthority(permission.getName())));
                
                return roleAuthorities.stream();
            })
            .collect(Collectors.toList());
        
        return new UserPrincipal(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getPassword(),
            authorities,
            user.isEnabled(),
            user.isAccountNonExpired(),
            user.isAccountNonLocked(),
            user.isCredentialsNonExpired()
        );
    }
    
    // UserDetails interface methods
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }
    
    @Override
    public String getPassword() {
        return password;
    }
    
    @Override
    public String getUsername() {
        return username;
    }
    
    @Override
    public boolean isAccountNonExpired() {
        return accountNonExpired;
    }
    
    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }
    
    @Override
    public boolean isCredentialsNonExpired() {
        return credentialsNonExpired;
    }
    
    @Override
    public boolean isEnabled() {
        return enabled;
    }
    
    // Additional getters
    public Long getId() { return id; }
    public String getEmail() { return email; }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserPrincipal that = (UserPrincipal) o;
        return Objects.equals(id, that.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

// 4. Security Entities
@Entity
@Table(name = "users")
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String username;
    
    @Column(unique = true, nullable = false)
    private String email;
    
    @Column(nullable = false)
    private String password;
    
    @Column(name = "first_name")
    private String firstName;
    
    @Column(name = "last_name")
    private String lastName;
    
    @Column(nullable = false)
    private boolean enabled = true;
    
    @Column(name = "account_non_expired")
    private boolean accountNonExpired = true;
    
    @Column(name = "account_non_locked")
    private boolean accountNonLocked = true;
    
    @Column(name = "credentials_non_expired")
    private boolean credentialsNonExpired = true;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "last_login")
    private LocalDateTime lastLogin;
    
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Constructors, getters, setters
    public User() {}
    
    public User(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    
    public boolean isAccountNonExpired() { return accountNonExpired; }
    public void setAccountNonExpired(boolean accountNonExpired) { this.accountNonExpired = accountNonExpired; }
    
    public boolean isAccountNonLocked() { return accountNonLocked; }
    public void setAccountNonLocked(boolean accountNonLocked) { this.accountNonLocked = accountNonLocked; }
    
    public boolean isCredentialsNonExpired() { return credentialsNonExpired; }
    public void setCredentialsNonExpired(boolean credentialsNonExpired) { this.credentialsNonExpired = credentialsNonExpired; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }
    
    public Set<Role> getRoles() { return roles; }
    public void setRoles(Set<Role> roles) { this.roles = roles; }
}

@Entity
@Table(name = "roles")
public class Role {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String name;
    
    private String description;
    
    @ManyToMany(mappedBy = "roles")
    private Set<User> users = new HashSet<>();
    
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "role_permissions",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "permission_id")
    )
    private Set<Permission> permissions = new HashSet<>();
    
    // Constructors, getters, setters
    public Role() {}
    
    public Role(String name) {
        this.name = name;
    }
    
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Set<User> getUsers() { return users; }
    public void setUsers(Set<User> users) { this.users = users; }
    
    public Set<Permission> getPermissions() { return permissions; }
    public void setPermissions(Set<Permission> permissions) { this.permissions = permissions; }
}

@Entity
@Table(name = "permissions")
public class Permission {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String name;
    
    private String description;
    
    @ManyToMany(mappedBy = "permissions")
    private Set<Role> roles = new HashSet<>();
    
    // Constructors, getters, setters
    public Permission() {}
    
    public Permission(String name) {
        this.name = name;
    }
    
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Set<Role> getRoles() { return roles; }
    public void setRoles(Set<Role> roles) { this.roles = roles; }
}
```

### Spring Security Architecture:

```
Client Request → Security Filter Chain → Authentication → Authorization → Controller
     ↓                    ↓                    ↓              ↓              ↓
1. HTTP Request    2. Security Filters   3. AuthManager  4. AccessDecision  5. Business Logic
```

### Follow-up Questions:
- How does Spring Security's filter chain work?
- What's the difference between authentication and authorization?
- How do you customize Spring Security's default behavior?

---

## 6.2 Authentication Mechanisms

### Question:
**What are the different authentication mechanisms available in Spring Security and how do you implement them?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Spring Security supports multiple authentication mechanisms including form-based, HTTP Basic, JWT tokens, OAuth2, and custom authentication providers. Each mechanism serves different use cases and security requirements.

### Code Example:

```java
// 1. Multiple Authentication Mechanisms Configuration
@Configuration
@EnableWebSecurity
public class MultiAuthConfig {
    
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/api/auth/**").permitAll()
                .anyRequest().authenticated()
            )
            .httpBasic(basic -> basic
                .authenticationEntryPoint(new BasicAuthenticationEntryPoint())
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );
        
        return http.build();
    }
    
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/web/**")
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/web/login", "/web/register").permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/web/login")
                .loginProcessingUrl("/web/authenticate")
                .defaultSuccessUrl("/web/dashboard", true)
                .failureUrl("/web/login?error=true")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(customAuthenticationSuccessHandler())
                .failureHandler(customAuthenticationFailureHandler())
            )
            .logout(logout -> logout
                .logoutUrl("/web/logout")
                .logoutSuccessUrl("/web/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler(customLogoutSuccessHandler())
            )
            .rememberMe(remember -> remember
                .key("uniqueAndSecret")
                .tokenValiditySeconds(86400) // 24 hours
                .userDetailsService(userDetailsService)
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
                .sessionRegistry(sessionRegistry())
            );
        
        return http.build();
    }
}
// 2. JWT Authentication Implementation
@Component
public class JwtTokenProvider {
    
    private static final Logger logger = LoggerFactory.getLogger(JwtTokenProvider.class);
    
    @Value("${app.jwtSecret}")
    private String jwtSecret;
    
    @Value("${app.jwtExpirationInMs}")
    private int jwtExpirationInMs;
    
    public String generateToken(Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        
        Date expiryDate = new Date(System.currentTimeMillis() + jwtExpirationInMs);
        
        return Jwts.builder()
            .setSubject(Long.toString(userPrincipal.getId()))
            .setIssuedAt(new Date())
            .setExpiration(expiryDate)
            .signWith(SignatureAlgorithm.HS512, jwtSecret)
            .compact();
    }
    
    public String generateRefreshToken(Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        
        Date expiryDate = new Date(System.currentTimeMillis() + (jwtExpirationInMs * 7)); // 7 times longer
        
        return Jwts.builder()
            .setSubject(Long.toString(userPrincipal.getId()))
            .setIssuedAt(new Date())
            .setExpiration(expiryDate)
            .claim("type", "refresh")
            .signWith(SignatureAlgorithm.HS512, jwtSecret)
            .compact();
    }
    
    public Long getUserIdFromJWT(String token) {
        Claims claims = Jwts.parser()
            .setSigningKey(jwtSecret)
            .parseClaimsJws(token)
            .getBody();
        
        return Long.parseLong(claims.getSubject());
    }
    
    public boolean validateToken(String authToken) {
        try {
            Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(authToken);
            return true;
        } catch (SignatureException ex) {
            logger.error("Invalid JWT signature");
        } catch (MalformedJwtException ex) {
            logger.error("Invalid JWT token");
        } catch (ExpiredJwtException ex) {
            logger.error("Expired JWT token");
        } catch (UnsupportedJwtException ex) {
            logger.error("Unsupported JWT token");
        } catch (IllegalArgumentException ex) {
            logger.error("JWT claims string is empty");
        }
        return false;
    }
    
    public Date getExpirationDateFromJWT(String token) {
        Claims claims = Jwts.parser()
            .setSigningKey(jwtSecret)
            .parseClaimsJws(token)
            .getBody();
        
        return claims.getExpiration();
    }
}

// 3. JWT Authentication Filter
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    
    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService customUserDetailsService;
    
    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider,
                                  CustomUserDetailsService customUserDetailsService) {
        this.tokenProvider = tokenProvider;
        this.customUserDetailsService = customUserDetailsService;
    }
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                  HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
        try {
            String jwt = getJwtFromRequest(request);
            
            if (StringUtils.hasText(jwt) && tokenProvider.validateToken(jwt)) {
                Long userId = tokenProvider.getUserIdFromJWT(jwt);
                
                UserDetails userDetails = customUserDetailsService.loadUserById(userId);
                UsernamePasswordAuthenticationToken authentication = 
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            logger.error("Could not set user authentication in security context", ex);
        }
        
        filterChain.doFilter(request, response);
    }
    
    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}

// 4. Custom Authentication Provider
@Component
public class CustomAuthenticationProvider implements AuthenticationProvider {
    
    private final CustomUserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    
    public CustomAuthenticationProvider(CustomUserDetailsService userDetailsService,
                                      PasswordEncoder passwordEncoder,
                                      LoginAttemptService loginAttemptService) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
    }
    
    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = authentication.getName();
        String password = authentication.getCredentials().toString();
        
        // Check if account is locked due to too many failed attempts
        if (loginAttemptService.isBlocked(username)) {
            throw new AccountLockedException("Account is locked due to too many failed login attempts");
        }
        
        try {
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            
            // Check if account is enabled
            if (!userDetails.isEnabled()) {
                throw new DisabledException("Account is disabled");
            }
            
            // Check if account is not expired
            if (!userDetails.isAccountNonExpired()) {
                throw new AccountExpiredException("Account has expired");
            }
            
            // Check if account is not locked
            if (!userDetails.isAccountNonLocked()) {
                throw new LockedException("Account is locked");
            }
            
            // Check if credentials are not expired
            if (!userDetails.isCredentialsNonExpired()) {
                throw new CredentialsExpiredException("Credentials have expired");
            }
            
            // Verify password
            if (!passwordEncoder.matches(password, userDetails.getPassword())) {
                loginAttemptService.loginFailed(username);
                throw new BadCredentialsException("Invalid credentials");
            }
            
            // Reset failed attempts on successful login
            loginAttemptService.loginSucceeded(username);
            
            // Update last login time
            if (userDetails instanceof UserPrincipal) {
                UserPrincipal userPrincipal = (UserPrincipal) userDetails;
                updateLastLogin(userPrincipal.getId());
            }
            
            return new UsernamePasswordAuthenticationToken(userDetails, password, userDetails.getAuthorities());
            
        } catch (UsernameNotFoundException e) {
            loginAttemptService.loginFailed(username);
            throw new BadCredentialsException("Invalid credentials");
        }
    }
    
    @Override
    public boolean supports(Class<?> authentication) {
        return authentication.equals(UsernamePasswordAuthenticationToken.class);
    }
    
    private void updateLastLogin(Long userId) {
        // Update user's last login timestamp
        // Implementation depends on your user service
    }
}

// 5. Login Attempt Service (Brute Force Protection)
@Service
public class LoginAttemptService {
    
    private static final int MAX_ATTEMPT = 3;
    private static final int LOCK_TIME_DURATION = 24 * 60 * 60 * 1000; // 24 hours
    
    private final LoadingCache<String, Integer> attemptsCache;
    private final UserRepository userRepository;
    
    public LoginAttemptService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.attemptsCache = CacheBuilder.newBuilder()
            .expireAfterWrite(1, TimeUnit.DAYS)
            .build(new CacheLoader<String, Integer>() {
                @Override
                public Integer load(String key) {
                    return 0;
                }
            });
    }
    
    public void loginSucceeded(String key) {
        attemptsCache.invalidate(key);
        unlockUser(key);
    }
    
    public void loginFailed(String key) {
        int attempts = 0;
        try {
            attempts = attemptsCache.get(key);
        } catch (ExecutionException e) {
            attempts = 0;
        }
        attempts++;
        attemptsCache.put(key, attempts);
        
        if (attempts >= MAX_ATTEMPT) {
            lockUser(key);
        }
    }
    
    public boolean isBlocked(String key) {
        try {
            return attemptsCache.get(key) >= MAX_ATTEMPT || isUserLocked(key);
        } catch (ExecutionException e) {
            return false;
        }
    }
    
    private void lockUser(String username) {
        userRepository.findByUsernameOrEmail(username, username)
            .ifPresent(user -> {
                user.setAccountNonLocked(false);
                user.setLockTime(new Date());
                userRepository.save(user);
            });
    }
    
    private void unlockUser(String username) {
        userRepository.findByUsernameOrEmail(username, username)
            .ifPresent(user -> {
                user.setAccountNonLocked(true);
                user.setLockTime(null);
                userRepository.save(user);
            });
    }
    
    private boolean isUserLocked(String username) {
        return userRepository.findByUsernameOrEmail(username, username)
            .map(user -> {
                if (!user.isAccountNonLocked() && user.getLockTime() != null) {
                    long lockTimeInMillis = user.getLockTime().getTime();
                    long currentTimeInMillis = System.currentTimeMillis();
                    
                    if (lockTimeInMillis + LOCK_TIME_DURATION < currentTimeInMillis) {
                        // Unlock user if lock time has expired
                        unlockUser(username);
                        return false;
                    }
                    return true;
                }
                return false;
            })
            .orElse(false);
    }
}

// 6. Authentication Controller
@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {
    
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtTokenProvider tokenProvider;
    private final RefreshTokenService refreshTokenService;
    
    public AuthController(AuthenticationManager authenticationManager,
                         UserService userService,
                         JwtTokenProvider tokenProvider,
                         RefreshTokenService refreshTokenService) {
        this.authenticationManager = authenticationManager;
        this.userService = userService;
        this.tokenProvider = tokenProvider;
        this.refreshTokenService = refreshTokenService;
    }
    
    @PostMapping("/login")
    public ResponseEntity<JwtAuthenticationResponse> authenticateUser(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request) {
        
        // Log login attempt
        String clientIp = getClientIP(request);
        String userAgent = request.getHeader("User-Agent");
        
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                loginRequest.getUsernameOrEmail(),
                loginRequest.getPassword()
            )
        );
        
        SecurityContextHolder.getContext().setAuthentication(authentication);
        
        String jwt = tokenProvider.generateToken(authentication);
        String refreshToken = tokenProvider.generateRefreshToken(authentication);
        
        // Save refresh token
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        refreshTokenService.createRefreshToken(userPrincipal.getId(), refreshToken);
        
        // Log successful login
        userService.logLoginAttempt(userPrincipal.getId(), clientIp, userAgent, true);
        
        JwtAuthenticationResponse response = new JwtAuthenticationResponse(
            jwt, 
            refreshToken,
            "Bearer",
            tokenProvider.getExpirationDateFromJWT(jwt).getTime()
        );
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/register")
    public ResponseEntity<ApiResponse> registerUser(@Valid @RequestBody SignUpRequest signUpRequest) {
        if (userService.existsByUsername(signUpRequest.getUsername())) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, "Username is already taken!"));
        }
        
        if (userService.existsByEmail(signUpRequest.getEmail())) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, "Email Address already in use!"));
        }
        
        User user = new User(signUpRequest.getUsername(), 
                           signUpRequest.getEmail(), 
                           signUpRequest.getPassword());
        
        User result = userService.createUser(user);
        
        return ResponseEntity.ok(new ApiResponse(true, "User registered successfully"));
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<JwtAuthenticationResponse> refreshToken(
            @Valid @RequestBody TokenRefreshRequest request) {
        
        String requestRefreshToken = request.getRefreshToken();
        
        return refreshTokenService.findByToken(requestRefreshToken)
            .map(refreshTokenService::verifyExpiration)
            .map(RefreshToken::getUser)
            .map(user -> {
                String token = tokenProvider.generateTokenFromUserId(user.getId());
                return ResponseEntity.ok(new JwtAuthenticationResponse(
                    token, 
                    requestRefreshToken,
                    "Bearer",
                    tokenProvider.getExpirationDateFromJWT(token).getTime()
                ));
            })
            .orElseThrow(() -> new TokenRefreshException(requestRefreshToken,
                "Refresh token is not in database!"));
    }
    
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logoutUser(@CurrentUser UserPrincipal currentUser,
                                                @RequestBody LogOutRequest logOutRequest) {
        refreshTokenService.deleteByUserId(currentUser.getId());
        return ResponseEntity.ok(new ApiResponse(true, "Log out successful!"));
    }
    
    private String getClientIP(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0];
    }
}
```

### Authentication Flow Comparison:

| Mechanism | Stateful | Use Case | Security Level |
|-----------|----------|----------|----------------|
| **Form Login** | ✅ | Web applications | Medium |
| **HTTP Basic** | ❌ | APIs, simple auth | Low |
| **JWT** | ❌ | REST APIs, SPAs | High |
| **OAuth2** | ❌ | Third-party integration | High |
| **Custom** | Configurable | Specific requirements | Variable |

### Follow-up Questions:
- How do you implement JWT token refresh mechanism?
- What are the security considerations for different authentication methods?
- How do you handle concurrent sessions and session management?

---

## 6.3 Authorization and Role-Based Access Control

### Question:
**How do you implement authorization and role-based access control (RBAC) in Spring Security? What are the different authorization strategies?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Spring Security provides multiple authorization mechanisms including URL-based, method-level, and expression-based security. RBAC allows fine-grained control over user permissions based on roles and authorities.

### Code Example:

```java
// 1. Advanced Authorization Configuration
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(
    prePostEnabled = true,
    securedEnabled = true,
    jsr250Enabled = true
)
public class AuthorizationConfig {
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(authz -> authz
            // Public endpoints
            .requestMatchers("/api/public/**", "/api/auth/**").permitAll()
            
            // Role-based authorization
            .requestMatchers("/api/admin/**").hasRole("ADMIN")
            .requestMatchers("/api/manager/**").hasAnyRole("ADMIN", "MANAGER")
            .requestMatchers("/api/user/**").hasAnyRole("ADMIN", "MANAGER", "USER")
            
            // Authority-based authorization
            .requestMatchers(HttpMethod.GET, "/api/reports/**").hasAuthority("READ_REPORTS")
            .requestMatchers(HttpMethod.POST, "/api/reports/**").hasAuthority("CREATE_REPORTS")
            .requestMatchers(HttpMethod.PUT, "/api/reports/**").hasAuthority("UPDATE_REPORTS")
            .requestMatchers(HttpMethod.DELETE, "/api/reports/**").hasAuthority("DELETE_REPORTS")
            
            // Expression-based authorization
            .requestMatchers("/api/users/{userId}/**")
                .access(new WebExpressionAuthorizationManager("@userSecurity.canAccessUser(authentication, #userId)"))
            .requestMatchers("/api/orders/{orderId}")
                .access(new WebExpressionAuthorizationManager("@orderSecurity.canAccessOrder(authentication, #orderId)"))
            .requestMatchers("/api/departments/{deptId}/**")
                .access(new WebExpressionAuthorizationManager("hasRole('ADMIN') or @departmentSecurity.isManager(authentication, #deptId)"))
            
            // IP-based restrictions
            .requestMatchers("/api/admin/system/**").hasIpAddress("192.168.1.0/24")
            
            // Time-based restrictions
            .requestMatchers("/api/maintenance/**")
                .access(new WebExpressionAuthorizationManager("@timeBasedSecurity.isMaintenanceWindow()"))
            
            // All other requests require authentication
            .anyRequest().authenticated()
        );
        
        return http.build();
    }
    
    @Bean
    public RoleHierarchy roleHierarchy() {
        RoleHierarchyImpl roleHierarchy = new RoleHierarchyImpl();
        String hierarchy = "ROLE_ADMIN > ROLE_MANAGER \n ROLE_MANAGER > ROLE_USER";
        roleHierarchy.setHierarchy(hierarchy);
        return roleHierarchy;
    }
    
    @Bean
    public DefaultWebSecurityExpressionHandler webSecurityExpressionHandler() {
        DefaultWebSecurityExpressionHandler expressionHandler = new DefaultWebSecurityExpressionHandler();
        expressionHandler.setRoleHierarchy(roleHierarchy());
        return expressionHandler;
    }
}
```

### Follow-up Questions:
- How do you implement hierarchical roles in Spring Security?
- What's the difference between roles and authorities?
- How do you implement dynamic authorization based on business rules?

---

## 6.4 JWT Token Implementation

### Question:
**How do you implement JWT (JSON Web Token) authentication in Spring Boot? What are the security considerations and best practices?**

**Difficulty Level:** 🔴 Advanced

### Answer:

JWT provides a stateless authentication mechanism that's ideal for REST APIs and microservices. Proper implementation requires careful handling of token generation, validation, refresh, and security considerations.

### Code Example:

```java
// Implementation already covered in section 6.2
// This section focuses on advanced JWT features and security
```

### JWT Security Best Practices:

1. **Use strong secrets** - At least 256 bits
2. **Short expiration times** - 15-30 minutes for access tokens
3. **Implement refresh tokens** - Longer-lived, revocable
4. **Validate all claims** - iss, aud, exp, nbf
5. **Use HTTPS only** - Never transmit over HTTP
6. **Store securely** - HttpOnly cookies or secure storage
7. **Implement token blacklisting** - For logout and revocation

### Follow-up Questions:
- How do you handle JWT token revocation?
- What are the security implications of storing JWTs in localStorage vs cookies?
- How do you implement JWT token refresh without compromising security?

---

## 6.5 OAuth2 and Social Login

### Question:
**How do you implement OAuth2 authentication and social login integration in Spring Boot?**

**Difficulty Level:** 🔴 Advanced

### Answer:

OAuth2 provides secure authorization for third-party applications. Spring Security offers comprehensive OAuth2 support for both client and resource server implementations.

### Code Example:

```java
// OAuth2 implementation would be extensive
// Focus on key concepts and configuration
```

### OAuth2 Flow Types:

1. **Authorization Code** - Most secure, for web apps
2. **Implicit** - For SPAs (deprecated)
3. **Client Credentials** - For service-to-service
4. **Resource Owner Password** - For trusted applications

### Follow-up Questions:
- What are the differences between OAuth2 flow types?
- How do you implement custom OAuth2 providers?
- How do you handle OAuth2 token refresh and revocation?

---

*This chapter provides comprehensive coverage of Spring Security integration in Spring Boot applications, from basic authentication to advanced authorization strategies.*