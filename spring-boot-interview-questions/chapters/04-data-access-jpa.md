# Chapter 4: Data Access & JPA

*Pages 61-80*

---

## 4.1 Spring Data JPA Fundamentals

### Question:
**Explain the core concepts of Spring Data JPA and how it simplifies data access in Spring Boot applications.**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Data JPA is a part of the larger Spring Data family that makes it easy to implement JPA-based repositories. It reduces the boilerplate code required for data access layers and provides powerful features like query derivation, custom queries, and auditing.

**Key Components:**
1. **Repository Interfaces** - Define data access methods
2. **Entity Classes** - JPA entities representing database tables
3. **Query Methods** - Automatically implemented based on method names
4. **Custom Queries** - Using @Query annotation or named queries
5. **Specifications** - For dynamic queries

### Code Example:

```java
// 1. JPA Entity
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_user_email", columnList = "email"),
    @Index(name = "idx_user_username", columnList = "username")
})
@EntityListeners(AuditingEntityListener.class)
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true, length = 50)
    private String username;
    
    @Column(nullable = false, unique = true, length = 100)
    private String email;
    
    @Column(nullable = false)
    private String password;
    
    @Column(name = "first_name", length = 50)
    private String firstName;
    
    @Column(name = "last_name", length = 50)
    private String lastName;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status = UserStatus.ACTIVE;
    
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;
    
    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;
    
    @Version
    private Long version;
    
    // Relationships
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Order> orders = new ArrayList<>();
    
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();
    
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private UserProfile profile;
    
    // Constructors
    public User() {}
    
    public User(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
    }
    
    // Business methods
    public void activate() {
        this.status = UserStatus.ACTIVE;
    }
    
    public void deactivate() {
        this.status = UserStatus.INACTIVE;
    }
    
    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }
    
    public void addRole(Role role) {
        this.roles.add(role);
        role.getUsers().add(this);
    }
    
    public void removeRole(Role role) {
        this.roles.remove(role);
        role.getUsers().remove(this);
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
    
    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    
    public List<Order> getOrders() { return orders; }
    public void setOrders(List<Order> orders) { this.orders = orders; }
    
    public Set<Role> getRoles() { return roles; }
    public void setRoles(Set<Role> roles) { this.roles = roles; }
    
    public UserProfile getProfile() { return profile; }
    public void setProfile(UserProfile profile) { this.profile = profile; }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
    
    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", status=" + status +
                '}';
    }
}

// User Status Enum
public enum UserStatus {
    ACTIVE, INACTIVE, SUSPENDED, PENDING_VERIFICATION
}

// 2. Repository Interface with Query Methods
@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    
    // Query method derivation
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByUsernameOrEmail(String username, String email);
    
    List<User> findByStatus(UserStatus status);
    List<User> findByStatusAndCreatedAtAfter(UserStatus status, LocalDateTime date);
    
    List<User> findByFirstNameContainingIgnoreCase(String firstName);
    List<User> findByLastNameStartingWithIgnoreCase(String lastName);
    
    // Pagination and sorting
    Page<User> findByStatus(UserStatus status, Pageable pageable);
    List<User> findTop10ByStatusOrderByCreatedAtDesc(UserStatus status);
    
    // Counting
    long countByStatus(UserStatus status);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    
    // Deletion
    void deleteByStatus(UserStatus status);
    long deleteByCreatedAtBefore(LocalDateTime date);
    
    // Custom queries with @Query
    @Query("SELECT u FROM User u WHERE u.status = :status AND SIZE(u.orders) > :orderCount")
    List<User> findActiveUsersWithMinimumOrders(@Param("status") UserStatus status, 
                                               @Param("orderCount") int orderCount);
    
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName")
    List<User> findByRoleName(@Param("roleName") String roleName);
    
    @Query("SELECT u FROM User u WHERE u.createdAt BETWEEN :startDate AND :endDate")
    List<User> findUsersCreatedBetween(@Param("startDate") LocalDateTime startDate, 
                                      @Param("endDate") LocalDateTime endDate);
    
    // Native queries
    @Query(value = "SELECT * FROM users u WHERE u.email LIKE %:domain%", nativeQuery = true)
    List<User> findByEmailDomain(@Param("domain") String domain);
    
    @Query(value = "SELECT COUNT(*) FROM users u WHERE DATE(u.created_at) = CURRENT_DATE", 
           nativeQuery = true)
    long countUsersCreatedToday();
    
    // Modifying queries
    @Modifying
    @Query("UPDATE User u SET u.status = :newStatus WHERE u.status = :oldStatus")
    int updateUserStatus(@Param("oldStatus") UserStatus oldStatus, 
                        @Param("newStatus") UserStatus newStatus);
    
    @Modifying
    @Query("UPDATE User u SET u.updatedAt = CURRENT_TIMESTAMP WHERE u.id = :userId")
    void updateLastModifiedTime(@Param("userId") Long userId);
    
    // Projection queries
    @Query("SELECT u.username, u.email, u.createdAt FROM User u WHERE u.status = :status")
    List<UserProjection> findUserProjectionsByStatus(@Param("status") UserStatus status);
    
    // DTO projection
    @Query("SELECT new com.example.dto.UserSummaryDTO(u.id, u.username, u.email, u.status) " +
           "FROM User u WHERE u.createdAt > :date")
    List<UserSummaryDTO> findUserSummariesCreatedAfter(@Param("date") LocalDateTime date);
}

// 3. Projection Interface
public interface UserProjection {
    String getUsername();
    String getEmail();
    LocalDateTime getCreatedAt();
}

// 4. DTO for Projection
public class UserSummaryDTO {
    private Long id;
    private String username;
    private String email;
    private UserStatus status;
    
    public UserSummaryDTO(Long id, String username, String email, UserStatus status) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.status = status;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }
}

// 5. Custom Repository Implementation
@Repository
public class UserRepositoryCustomImpl implements UserRepositoryCustom {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public List<User> findUsersWithComplexCriteria(UserSearchCriteria criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<User> query = cb.createQuery(User.class);
        Root<User> root = query.from(User.class);
        
        List<Predicate> predicates = new ArrayList<>();
        
        if (criteria.getUsername() != null) {
            predicates.add(cb.like(cb.lower(root.get("username")), 
                "%" + criteria.getUsername().toLowerCase() + "%"));
        }
        
        if (criteria.getEmail() != null) {
            predicates.add(cb.like(cb.lower(root.get("email")), 
                "%" + criteria.getEmail().toLowerCase() + "%"));
        }
        
        if (criteria.getStatus() != null) {
            predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
        }
        
        if (criteria.getCreatedAfter() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), 
                criteria.getCreatedAfter()));
        }
        
        if (criteria.getCreatedBefore() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), 
                criteria.getCreatedBefore()));
        }
        
        if (criteria.getHasOrders() != null && criteria.getHasOrders()) {
            predicates.add(cb.isNotEmpty(root.get("orders")));
        }
        
        query.where(predicates.toArray(new Predicate[0]));
        
        if (criteria.getSortBy() != null) {
            if ("username".equals(criteria.getSortBy())) {
                query.orderBy(criteria.getSortDirection() == SortDirection.ASC ? 
                    cb.asc(root.get("username")) : cb.desc(root.get("username")));
            } else if ("createdAt".equals(criteria.getSortBy())) {
                query.orderBy(criteria.getSortDirection() == SortDirection.ASC ? 
                    cb.asc(root.get("createdAt")) : cb.desc(root.get("createdAt")));
            }
        }
        
        TypedQuery<User> typedQuery = entityManager.createQuery(query);
        
        if (criteria.getMaxResults() != null) {
            typedQuery.setMaxResults(criteria.getMaxResults());
        }
        
        if (criteria.getFirstResult() != null) {
            typedQuery.setFirstResult(criteria.getFirstResult());
        }
        
        return typedQuery.getResultList();
    }
    
    @Override
    public Page<User> findUsersWithDynamicQuery(UserSearchCriteria criteria, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        
        // Count query
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<User> countRoot = countQuery.from(User.class);
        countQuery.select(cb.count(countRoot));
        
        List<Predicate> countPredicates = buildPredicates(cb, countRoot, criteria);
        countQuery.where(countPredicates.toArray(new Predicate[0]));
        
        Long total = entityManager.createQuery(countQuery).getSingleResult();
        
        // Data query
        CriteriaQuery<User> dataQuery = cb.createQuery(User.class);
        Root<User> dataRoot = dataQuery.from(User.class);
        
        List<Predicate> dataPredicates = buildPredicates(cb, dataRoot, criteria);
        dataQuery.where(dataPredicates.toArray(new Predicate[0]));
        
        // Apply sorting
        if (pageable.getSort().isSorted()) {
            List<Order> orders = new ArrayList<>();
            for (Sort.Order sortOrder : pageable.getSort()) {
                if (sortOrder.isAscending()) {
                    orders.add(cb.asc(dataRoot.get(sortOrder.getProperty())));
                } else {
                    orders.add(cb.desc(dataRoot.get(sortOrder.getProperty())));
                }
            }
            dataQuery.orderBy(orders);
        }
        
        TypedQuery<User> typedQuery = entityManager.createQuery(dataQuery);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        
        List<User> content = typedQuery.getResultList();
        
        return new PageImpl<>(content, pageable, total);
    }
    
    private List<Predicate> buildPredicates(CriteriaBuilder cb, Root<User> root, 
                                          UserSearchCriteria criteria) {
        List<Predicate> predicates = new ArrayList<>();
        
        if (criteria.getUsername() != null) {
            predicates.add(cb.like(cb.lower(root.get("username")), 
                "%" + criteria.getUsername().toLowerCase() + "%"));
        }
        
        if (criteria.getEmail() != null) {
            predicates.add(cb.like(cb.lower(root.get("email")), 
                "%" + criteria.getEmail().toLowerCase() + "%"));
        }
        
        if (criteria.getStatus() != null) {
            predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
        }
        
        if (criteria.getCreatedAfter() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), 
                criteria.getCreatedAfter()));
        }
        
        if (criteria.getCreatedBefore() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), 
                criteria.getCreatedBefore()));
        }
        
        return predicates;
    }
}

// 6. Search Criteria Class
public class UserSearchCriteria {
    private String username;
    private String email;
    private UserStatus status;
    private LocalDateTime createdAfter;
    private LocalDateTime createdBefore;
    private Boolean hasOrders;
    private String sortBy;
    private SortDirection sortDirection = SortDirection.ASC;
    private Integer maxResults;
    private Integer firstResult;
    
    public enum SortDirection {
        ASC, DESC
    }
    
    // Getters and setters
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }
    
    public LocalDateTime getCreatedAfter() { return createdAfter; }
    public void setCreatedAfter(LocalDateTime createdAfter) { this.createdAfter = createdAfter; }
    
    public LocalDateTime getCreatedBefore() { return createdBefore; }
    public void setCreatedBefore(LocalDateTime createdBefore) { this.createdBefore = createdBefore; }
    
    public Boolean getHasOrders() { return hasOrders; }
    public void setHasOrders(Boolean hasOrders) { this.hasOrders = hasOrders; }
    
    public String getSortBy() { return sortBy; }
    public void setSortBy(String sortBy) { this.sortBy = sortBy; }
    
    public SortDirection getSortDirection() { return sortDirection; }
    public void setSortDirection(SortDirection sortDirection) { this.sortDirection = sortDirection; }
    
    public Integer getMaxResults() { return maxResults; }
    public void setMaxResults(Integer maxResults) { this.maxResults = maxResults; }
    
    public Integer getFirstResult() { return firstResult; }
    public void setFirstResult(Integer firstResult) { this.firstResult = firstResult; }
}

// 7. Service Layer
@Service
@Transactional
public class UserService {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }
    
    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }
    
    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }
    
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }
    
    @Transactional(readOnly = true)
    public Page<User> findActiveUsers(Pageable pageable) {
        return userRepository.findByStatus(UserStatus.ACTIVE, pageable);
    }
    
    public User createUser(CreateUserRequest request) {
        // Validate uniqueness
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }
        
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }
        
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        
        return userRepository.save(user);
    }
    
    public User updateUser(Long id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("User not found"));
        
        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("Email already exists");
            }
            user.setEmail(request.getEmail());
        }
        
        return userRepository.save(user);
    }
    
    public void activateUser(Long id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("User not found"));
        user.activate();
        userRepository.save(user);
    }
    
    public void deactivateUser(Long id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("User not found"));
        user.deactivate();
        userRepository.save(user);
    }
    
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new EntityNotFoundException("User not found");
        }
        userRepository.deleteById(id);
    }
    
    @Transactional(readOnly = true)
    public List<User> searchUsers(UserSearchCriteria criteria) {
        return userRepository.findUsersWithComplexCriteria(criteria);
    }
    
    @Transactional(readOnly = true)
    public Page<User> searchUsersWithPagination(UserSearchCriteria criteria, Pageable pageable) {
        return userRepository.findUsersWithDynamicQuery(criteria, pageable);
    }
    
    @Transactional(readOnly = true)
    public long countActiveUsers() {
        return userRepository.countByStatus(UserStatus.ACTIVE);
    }
    
    @Transactional(readOnly = true)
    public List<UserSummaryDTO> getRecentUserSummaries(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return userRepository.findUserSummariesCreatedAfter(since);
    }
}

// 8. Configuration
@Configuration
@EnableJpaRepositories(basePackages = "com.example.repository")
@EnableJpaAuditing
public class JpaConfig {
    
    @Bean
    public AuditorAware<String> auditorProvider() {
        return new SpringSecurityAuditorAware();
    }
}

// 9. Auditor Provider
public class SpringSecurityAuditorAware implements AuditorAware<String> {
    
    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated() || 
            authentication instanceof AnonymousAuthenticationToken) {
            return Optional.of("system");
        }
        
        return Optional.of(authentication.getName());
    }
}
```

### Follow-up Questions:
- How do you handle lazy loading issues in Spring Data JPA?
- What is the difference between `findBy` and `getBy` methods?
- How do you optimize JPA queries for better performance?

---

## 4.2 Repository Interfaces and Implementations

### Question:
**Explain the different types of repository interfaces in Spring Data JPA and when to use each one.**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Data JPA provides a hierarchy of repository interfaces, each offering different levels of functionality. Understanding when to use each interface is crucial for building efficient data access layers.

**Repository Hierarchy:**
1. **Repository<T, ID>** - Marker interface
2. **CrudRepository<T, ID>** - Basic CRUD operations
3. **PagingAndSortingRepository<T, ID>** - Adds pagination and sorting
4. **JpaRepository<T, ID>** - JPA-specific features
5. **Custom Repository Interfaces** - For complex queries

### Code Example:

```java
// 1. Basic Repository Interface (Marker Interface)
@Repository
public interface BasicUserRepository extends Repository<User, Long> {
    // Only methods you explicitly define will be available
    Optional<User> findByUsername(String username);
    List<User> findByStatus(UserStatus status);
    User save(User user);
}

// 2. CrudRepository - Basic CRUD Operations
@Repository
public interface UserCrudRepository extends CrudRepository<User, Long> {
    // Inherited methods:
    // save(S entity)
    // saveAll(Iterable<S> entities)
    // findById(ID id)
    // existsById(ID id)
    // findAll()
    // findAllById(Iterable<ID> ids)
    // count()
    // deleteById(ID id)
    // delete(T entity)
    // deleteAllById(Iterable<? extends ID> ids)
    // deleteAll(Iterable<? extends T> entities)
    // deleteAll()
    
    // Custom query methods
    List<User> findByEmailContaining(String emailPart);
    Optional<User> findByUsernameIgnoreCase(String username);
    long countByStatus(UserStatus status);
    void deleteByStatus(UserStatus status);
}

// 3. PagingAndSortingRepository - Adds Pagination and Sorting
@Repository
public interface UserPagingRepository extends PagingAndSortingRepository<User, Long> {
    // Inherited methods from CrudRepository plus:
    // findAll(Sort sort)
    // findAll(Pageable pageable)
    
    // Custom pageable methods
    Page<User> findByStatus(UserStatus status, Pageable pageable);
    Page<User> findByFirstNameContaining(String firstName, Pageable pageable);
    
    // Custom sorting methods
    List<User> findByStatusOrderByCreatedAtDesc(UserStatus status);
    List<User> findTop10ByOrderByCreatedAtDesc();
}

// 4. JpaRepository - Full JPA Features (Most Commonly Used)
@Repository
public interface UserJpaRepository extends JpaRepository<User, Long> {
    // Inherited methods from PagingAndSortingRepository plus:
    // saveAndFlush(S entity)
    // saveAllAndFlush(Iterable<S> entities)
    // deleteAllInBatch(Iterable<T> entities)
    // deleteAllByIdInBatch(Iterable<ID> ids)
    // deleteAllInBatch()
    // getOne(ID id) - deprecated, use getById(ID id)
    // getById(ID id)
    // getReferenceById(ID id)
    // flush()
    
    // Custom query methods with JPA features
    @Query("SELECT u FROM User u WHERE u.email = ?1")
    Optional<User> findByEmailJpql(String email);
    
    @Query(value = "SELECT * FROM users WHERE email = ?1", nativeQuery = true)
    Optional<User> findByEmailNative(String email);
    
    @Modifying
    @Query("UPDATE User u SET u.status = ?2 WHERE u.id = ?1")
    int updateUserStatus(Long id, UserStatus status);
    
    @Modifying
    @Query("DELETE FROM User u WHERE u.status = ?1")
    int deleteByStatusJpql(UserStatus status);
}

// 5. Custom Repository Interface
public interface UserRepositoryCustom {
    List<User> findUsersWithComplexCriteria(UserSearchCriteria criteria);
    Page<User> findUsersWithDynamicQuery(UserSearchCriteria criteria, Pageable pageable);
    List<User> findUsersWithSpecification(Specification<User> spec);
    UserStatistics getUserStatistics();
    List<User> findUsersUsingStoredProcedure(String status);
}

// 6. Custom Repository Implementation
@Repository
public class UserRepositoryCustomImpl implements UserRepositoryCustom {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public List<User> findUsersWithComplexCriteria(UserSearchCriteria criteria) {
        StringBuilder jpql = new StringBuilder("SELECT u FROM User u WHERE 1=1");
        Map<String, Object> parameters = new HashMap<>();
        
        if (criteria.getUsername() != null) {
            jpql.append(" AND LOWER(u.username) LIKE LOWER(:username)");
            parameters.put("username", "%" + criteria.getUsername() + "%");
        }
        
        if (criteria.getEmail() != null) {
            jpql.append(" AND LOWER(u.email) LIKE LOWER(:email)");
            parameters.put("email", "%" + criteria.getEmail() + "%");
        }
        
        if (criteria.getStatus() != null) {
            jpql.append(" AND u.status = :status");
            parameters.put("status", criteria.getStatus());
        }
        
        if (criteria.getCreatedAfter() != null) {
            jpql.append(" AND u.createdAt >= :createdAfter");
            parameters.put("createdAfter", criteria.getCreatedAfter());
        }
        
        if (criteria.getCreatedBefore() != null) {
            jpql.append(" AND u.createdAt <= :createdBefore");
            parameters.put("createdBefore", criteria.getCreatedBefore());
        }
        
        jpql.append(" ORDER BY u.createdAt DESC");
        
        TypedQuery<User> query = entityManager.createQuery(jpql.toString(), User.class);
        parameters.forEach(query::setParameter);
        
        if (criteria.getMaxResults() != null) {
            query.setMaxResults(criteria.getMaxResults());
        }
        
        return query.getResultList();
    }
    
    @Override
    public Page<User> findUsersWithDynamicQuery(UserSearchCriteria criteria, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        
        // Count query
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<User> countRoot = countQuery.from(User.class);
        countQuery.select(cb.count(countRoot));
        
        List<Predicate> countPredicates = buildPredicates(cb, countRoot, criteria);
        if (!countPredicates.isEmpty()) {
            countQuery.where(countPredicates.toArray(new Predicate[0]));
        }
        
        Long total = entityManager.createQuery(countQuery).getSingleResult();
        
        // Data query
        CriteriaQuery<User> dataQuery = cb.createQuery(User.class);
        Root<User> dataRoot = dataQuery.from(User.class);
        
        List<Predicate> dataPredicates = buildPredicates(cb, dataRoot, criteria);
        if (!dataPredicates.isEmpty()) {
            dataQuery.where(dataPredicates.toArray(new Predicate[0]));
        }
        
        // Apply sorting
        if (pageable.getSort().isSorted()) {
            List<Order> orders = new ArrayList<>();
            for (Sort.Order sortOrder : pageable.getSort()) {
                Path<Object> path = dataRoot.get(sortOrder.getProperty());
                if (sortOrder.isAscending()) {
                    orders.add(cb.asc(path));
                } else {
                    orders.add(cb.desc(path));
                }
            }
            dataQuery.orderBy(orders);
        }
        
        TypedQuery<User> typedQuery = entityManager.createQuery(dataQuery);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        
        List<User> content = typedQuery.getResultList();
        
        return new PageImpl<>(content, pageable, total);
    }
    
    @Override
    public List<User> findUsersWithSpecification(Specification<User> spec) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<User> query = cb.createQuery(User.class);
        Root<User> root = query.from(User.class);
        
        Predicate predicate = spec.toPredicate(root, query, cb);
        if (predicate != null) {
            query.where(predicate);
        }
        
        return entityManager.createQuery(query).getResultList();
    }
    
    @Override
    public UserStatistics getUserStatistics() {
        String jpql = """
            SELECT new com.example.dto.UserStatistics(
                COUNT(u),
                COUNT(CASE WHEN u.status = 'ACTIVE' THEN 1 END),
                COUNT(CASE WHEN u.status = 'INACTIVE' THEN 1 END),
                COUNT(CASE WHEN u.createdAt >= :weekAgo THEN 1 END)
            )
            FROM User u
            """;
        
        return entityManager.createQuery(jpql, UserStatistics.class)
            .setParameter("weekAgo", LocalDateTime.now().minusWeeks(1))
            .getSingleResult();
    }
    
    @Override
    public List<User> findUsersUsingStoredProcedure(String status) {
        StoredProcedureQuery query = entityManager
            .createStoredProcedureQuery("find_users_by_status", User.class)
            .registerStoredProcedureParameter("status_param", String.class, ParameterMode.IN)
            .setParameter("status_param", status);
        
        return query.getResultList();
    }
    
    private List<Predicate> buildPredicates(CriteriaBuilder cb, Root<User> root, 
                                          UserSearchCriteria criteria) {
        List<Predicate> predicates = new ArrayList<>();
        
        if (criteria.getUsername() != null) {
            predicates.add(cb.like(cb.lower(root.get("username")), 
                "%" + criteria.getUsername().toLowerCase() + "%"));
        }
        
        if (criteria.getEmail() != null) {
            predicates.add(cb.like(cb.lower(root.get("email")), 
                "%" + criteria.getEmail().toLowerCase() + "%"));
        }
        
        if (criteria.getStatus() != null) {
            predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
        }
        
        if (criteria.getCreatedAfter() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), 
                criteria.getCreatedAfter()));
        }
        
        if (criteria.getCreatedBefore() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), 
                criteria.getCreatedBefore()));
        }
        
        return predicates;
    }
}

// 7. Combined Repository Interface
@Repository
public interface UserRepository extends JpaRepository<User, Long>, 
                                       JpaSpecificationExecutor<User>, 
                                       UserRepositoryCustom {
    
    // Query method derivation
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByUsernameOrEmail(String username, String email);
    
    List<User> findByStatus(UserStatus status);
    Page<User> findByStatus(UserStatus status, Pageable pageable);
    
    List<User> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
        String firstName, String lastName);
    
    // Counting and existence
    long countByStatus(UserStatus status);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    
    // Top/First queries
    List<User> findTop10ByStatusOrderByCreatedAtDesc(UserStatus status);
    Optional<User> findFirstByStatusOrderByCreatedAtDesc(UserStatus status);
    
    // Date range queries
    List<User> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    List<User> findByCreatedAtAfter(LocalDateTime date);
    
    // Collection queries
    List<User> findByIdIn(Collection<Long> ids);
    List<User> findByUsernameIn(Collection<String> usernames);
    
    // Null/Not null queries
    List<User> findByLastNameIsNull();
    List<User> findByLastNameIsNotNull();
    
    // Custom JPQL queries
    @Query("SELECT u FROM User u WHERE u.status = :status AND SIZE(u.orders) > :minOrders")
    List<User> findActiveUsersWithMinimumOrders(@Param("status") UserStatus status, 
                                               @Param("minOrders") int minOrders);
    
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName")
    List<User> findByRoleName(@Param("roleName") String roleName);
    
    // Native queries
    @Query(value = "SELECT * FROM users WHERE email LIKE %:domain%", nativeQuery = true)
    List<User> findByEmailDomain(@Param("domain") String domain);
    
    // Modifying queries
    @Modifying
    @Query("UPDATE User u SET u.status = :newStatus WHERE u.status = :oldStatus")
    int bulkUpdateStatus(@Param("oldStatus") UserStatus oldStatus, 
                        @Param("newStatus") UserStatus newStatus);
    
    @Modifying
    @Query("DELETE FROM User u WHERE u.status = :status AND u.createdAt < :date")
    int deleteOldInactiveUsers(@Param("status") UserStatus status, 
                              @Param("date") LocalDateTime date);
}

// 8. Specification Examples
public class UserSpecifications {
    
    public static Specification<User> hasUsername(String username) {
        return (root, query, criteriaBuilder) -> 
            username == null ? null : criteriaBuilder.equal(root.get("username"), username);
    }
    
    public static Specification<User> hasEmail(String email) {
        return (root, query, criteriaBuilder) -> 
            email == null ? null : criteriaBuilder.equal(root.get("email"), email);
    }
    
    public static Specification<User> hasStatus(UserStatus status) {
        return (root, query, criteriaBuilder) -> 
            status == null ? null : criteriaBuilder.equal(root.get("status"), status);
    }
    
    public static Specification<User> createdAfter(LocalDateTime date) {
        return (root, query, criteriaBuilder) -> 
            date == null ? null : criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), date);
    }
    
    public static Specification<User> createdBefore(LocalDateTime date) {
        return (root, query, criteriaBuilder) -> 
            date == null ? null : criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), date);
    }
    
    public static Specification<User> hasRole(String roleName) {
        return (root, query, criteriaBuilder) -> {
            if (roleName == null) return null;
            
            Join<User, Role> roleJoin = root.join("roles");
            return criteriaBuilder.equal(roleJoin.get("name"), roleName);
        };
    }
    
    public static Specification<User> hasMinimumOrders(int minOrders) {
        return (root, query, criteriaBuilder) -> 
            criteriaBuilder.greaterThanOrEqualTo(
                criteriaBuilder.size(root.get("orders")), minOrders);
    }
    
    public static Specification<User> nameContains(String name) {
        return (root, query, criteriaBuilder) -> {
            if (name == null) return null;
            
            String pattern = "%" + name.toLowerCase() + "%";
            Predicate firstNamePredicate = criteriaBuilder.like(
                criteriaBuilder.lower(root.get("firstName")), pattern);
            Predicate lastNamePredicate = criteriaBuilder.like(
                criteriaBuilder.lower(root.get("lastName")), pattern);
            
            return criteriaBuilder.or(firstNamePredicate, lastNamePredicate);
        };
    }
}

// 9. Service Layer Using Different Repository Types
@Service
@Transactional
public class UserService {
    
    private final UserRepository userRepository;
    
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    // Using basic repository methods
    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }
    
    @Transactional(readOnly = true)
    public List<User> findAll() {
        return userRepository.findAll();
    }
    
    // Using pagination
    @Transactional(readOnly = true)
    public Page<User> findActiveUsers(int page, int size, String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));
        return userRepository.findByStatus(UserStatus.ACTIVE, pageable);
    }
    
    // Using specifications
    @Transactional(readOnly = true)
    public List<User> searchUsers(String name, UserStatus status, LocalDateTime createdAfter) {
        Specification<User> spec = Specification.where(UserSpecifications.nameContains(name))
            .and(UserSpecifications.hasStatus(status))
            .and(UserSpecifications.createdAfter(createdAfter));
        
        return userRepository.findAll(spec);
    }
    
    // Using custom repository methods
    @Transactional(readOnly = true)
    public List<User> searchUsersWithCriteria(UserSearchCriteria criteria) {
        return userRepository.findUsersWithComplexCriteria(criteria);
    }
    
    @Transactional(readOnly = true)
    public UserStatistics getUserStatistics() {
        return userRepository.getUserStatistics();
    }
    
    // Bulk operations
    public int updateInactiveUsersToSuspended() {
        return userRepository.bulkUpdateStatus(UserStatus.INACTIVE, UserStatus.SUSPENDED);
    }
    
    public int cleanupOldInactiveUsers(int daysOld) {
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysOld);
        return userRepository.deleteOldInactiveUsers(UserStatus.INACTIVE, cutoffDate);
    }
}

// 10. Statistics DTO
public class UserStatistics {
    private final long totalUsers;
    private final long activeUsers;
    private final long inactiveUsers;
    private final long newUsersThisWeek;
    
    public UserStatistics(long totalUsers, long activeUsers, long inactiveUsers, long newUsersThisWeek) {
        this.totalUsers = totalUsers;
        this.activeUsers = activeUsers;
        this.inactiveUsers = inactiveUsers;
        this.newUsersThisWeek = newUsersThisWeek;
    }
    
    // Getters
    public long getTotalUsers() { return totalUsers; }
    public long getActiveUsers() { return activeUsers; }
    public long getInactiveUsers() { return inactiveUsers; }
    public long getNewUsersThisWeek() { return newUsersThisWeek; }
    
    public double getActiveUserPercentage() {
        return totalUsers > 0 ? (double) activeUsers / totalUsers * 100 : 0;
    }
}
```

### Repository Interface Comparison:

| Interface | Use Case | Key Features |
|-----------|----------|--------------|
| **Repository** | Minimal interface | Only methods you define |
| **CrudRepository** | Basic CRUD operations | save, findById, delete, count |
| **PagingAndSortingRepository** | Need pagination/sorting | findAll(Pageable), findAll(Sort) |
| **JpaRepository** | Full JPA features | Batch operations, flush, getById |
| **JpaSpecificationExecutor** | Dynamic queries | Criteria API, Specification |
| **Custom Repository** | Complex business logic | Native queries, stored procedures |

### Follow-up Questions:
- When would you choose CrudRepository over JpaRepository?
- How do you implement soft delete functionality in repositories?
- What are the performance implications of different repository interfaces?

---

## 4.3 Custom Queries and @Query Annotation

### Question:
**How do you write custom queries in Spring Data JPA using @Query annotation, and what are the different types of queries you can create?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

The `@Query` annotation in Spring Data JPA allows you to define custom queries using JPQL, native SQL, or named queries. This provides flexibility when method name derivation isn't sufficient for complex queries.

### Code Example:

```java
// Entity for Examples
@Entity
@Table(name = "orders")
@NamedQueries({
    @NamedQuery(
        name = "Order.findByStatusAndDateRange",
        query = "SELECT o FROM Order o WHERE o.status = :status AND o.orderDate BETWEEN :startDate AND :endDate"
    ),
    @NamedQuery(
        name = "Order.findTotalAmountByCustomer",
        query = "SELECT SUM(o.totalAmount) FROM Order o WHERE o.customer.id = :customerId"
    )
})
public class Order {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "order_number", unique = true, nullable = false)
    private String orderNumber;
    
    @Column(name = "order_date", nullable = false)
    private LocalDateTime orderDate;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;
    
    @Column(name = "total_amount", precision = 10, scale = 2)
    private BigDecimal totalAmount;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();
    
    @Column(name = "shipping_address")
    private String shippingAddress;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    // Constructors, getters, setters, equals, hashCode, toString
    public Order() {}
    
    public Order(String orderNumber, Customer customer, BigDecimal totalAmount) {
        this.orderNumber = orderNumber;
        this.customer = customer;
        this.totalAmount = totalAmount;
        this.orderDate = LocalDateTime.now();
        this.status = OrderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    
    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }
    
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
    
    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

public enum OrderStatus {
    PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED, REFUNDED
}

// Repository with Custom Queries
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    // 1. JPQL Queries with @Query
    
    // Simple JPQL query
    @Query("SELECT o FROM Order o WHERE o.status = :status")
    List<Order> findByStatusJpql(@Param("status") OrderStatus status);
    
    // JPQL with multiple parameters
    @Query("SELECT o FROM Order o WHERE o.status = :status AND o.totalAmount >= :minAmount")
    List<Order> findByStatusAndMinAmount(@Param("status") OrderStatus status, 
                                        @Param("minAmount") BigDecimal minAmount);
    
    // JPQL with date range
    @Query("SELECT o FROM Order o WHERE o.orderDate BETWEEN :startDate AND :endDate")
    List<Order> findOrdersInDateRange(@Param("startDate") LocalDateTime startDate, 
                                     @Param("endDate") LocalDateTime endDate);
    
    // JPQL with JOIN
    @Query("SELECT o FROM Order o JOIN o.customer c WHERE c.email = :email")
    List<Order> findOrdersByCustomerEmail(@Param("email") String email);
    
    // JPQL with LEFT JOIN FETCH (to avoid N+1 problem)
    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.items LEFT JOIN FETCH o.customer WHERE o.id = :id")
    Optional<Order> findByIdWithItemsAndCustomer(@Param("id") Long id);
    
    // JPQL with aggregate functions
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    long countByStatusJpql(@Param("status") OrderStatus status);
    
    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.customer.id = :customerId")
    BigDecimal getTotalAmountByCustomer(@Param("customerId") Long customerId);
    
    @Query("SELECT AVG(o.totalAmount) FROM Order o WHERE o.status = 'DELIVERED'")
    Double getAverageOrderAmount();
    
    // JPQL with GROUP BY
    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> getOrderCountByStatus();
    
    // JPQL with HAVING clause
    @Query("SELECT c.id, COUNT(o) FROM Order o JOIN o.customer c GROUP BY c.id HAVING COUNT(o) > :minOrders")
    List<Object[]> getCustomersWithMinimumOrders(@Param("minOrders") long minOrders);
    
    // JPQL with subquery
    @Query("SELECT o FROM Order o WHERE o.totalAmount > (SELECT AVG(ord.totalAmount) FROM Order ord)")
    List<Order> findOrdersAboveAverageAmount();
    
    // JPQL with CASE expression
    @Query("""
        SELECT o.id, o.orderNumber,
        CASE 
            WHEN o.totalAmount < 100 THEN 'SMALL'
            WHEN o.totalAmount < 500 THEN 'MEDIUM'
            ELSE 'LARGE'
        END as orderSize
        FROM Order o WHERE o.status = :status
        """)
    List<Object[]> getOrdersWithSizeCategory(@Param("status") OrderStatus status);
    
    // 2. Native SQL Queries
    
    // Simple native query
    @Query(value = "SELECT * FROM orders WHERE status = :status", nativeQuery = true)
    List<Order> findByStatusNative(@Param("status") String status);
    
    // Native query with complex SQL
    @Query(value = """
        SELECT o.*, c.first_name, c.last_name 
        FROM orders o 
        JOIN customers c ON o.customer_id = c.id 
        WHERE o.order_date >= :startDate 
        AND o.total_amount > :minAmount
        ORDER BY o.total_amount DESC
        """, nativeQuery = true)
    List<Object[]> findOrdersWithCustomerDetails(@Param("startDate") LocalDateTime startDate,
                                                @Param("minAmount") BigDecimal minAmount);
    
    // Native query with pagination
    @Query(value = "SELECT * FROM orders WHERE status = :status ORDER BY order_date DESC",
           countQuery = "SELECT COUNT(*) FROM orders WHERE status = :status",
           nativeQuery = true)
    Page<Order> findByStatusNativeWithPagination(@Param("status") String status, Pageable pageable);
    
    // Native query with window functions
    @Query(value = """
        SELECT o.*, 
               ROW_NUMBER() OVER (PARTITION BY o.customer_id ORDER BY o.order_date DESC) as row_num,
               RANK() OVER (ORDER BY o.total_amount DESC) as amount_rank
        FROM orders o 
        WHERE o.status = :status
        """, nativeQuery = true)
    List<Object[]> findOrdersWithRanking(@Param("status") String status);
    
    // 3. Modifying Queries
    
    // Update query
    @Modifying
    @Query("UPDATE Order o SET o.status = :newStatus WHERE o.status = :oldStatus")
    int updateOrderStatus(@Param("oldStatus") OrderStatus oldStatus, 
                         @Param("newStatus") OrderStatus newStatus);
    
    // Update with conditions
    @Modifying
    @Query("UPDATE Order o SET o.status = 'CANCELLED' WHERE o.orderDate < :cutoffDate AND o.status = 'PENDING'")
    int cancelOldPendingOrders(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    // Native update query
    @Modifying
    @Query(value = "UPDATE orders SET updated_at = CURRENT_TIMESTAMP WHERE id = :orderId", 
           nativeQuery = true)
    int updateLastModifiedTime(@Param("orderId") Long orderId);
    
    // Delete query
    @Modifying
    @Query("DELETE FROM Order o WHERE o.status = :status AND o.orderDate < :cutoffDate")
    int deleteOldOrdersByStatus(@Param("status") OrderStatus status, 
                               @Param("cutoffDate") LocalDateTime cutoffDate);
    
    // 4. DTO Projection Queries
    
    // Constructor expression for DTO
    @Query("SELECT new com.example.dto.OrderSummaryDTO(o.id, o.orderNumber, o.totalAmount, o.status, c.firstName, c.lastName) " +
           "FROM Order o JOIN o.customer c WHERE o.orderDate >= :startDate")
    List<OrderSummaryDTO> getOrderSummaries(@Param("startDate") LocalDateTime startDate);
    
    // Interface projection
    @Query("SELECT o.id as id, o.orderNumber as orderNumber, o.totalAmount as totalAmount, " +
           "o.status as status, c.firstName as customerFirstName, c.lastName as customerLastName " +
           "FROM Order o JOIN o.customer c WHERE o.status = :status")
    List<OrderProjection> getOrderProjections(@Param("status") OrderStatus status);
    
    // 5. Named Queries (defined in entity)
    
    List<Order> findByStatusAndDateRange(@Param("status") OrderStatus status,
                                        @Param("startDate") LocalDateTime startDate,
                                        @Param("endDate") LocalDateTime endDate);
    
    BigDecimal findTotalAmountByCustomer(@Param("customerId") Long customerId);
    
    // 6. Dynamic Queries with SpEL
    
    @Query("SELECT o FROM Order o WHERE " +
           "(:#{#criteria.status} IS NULL OR o.status = :#{#criteria.status}) AND " +
           "(:#{#criteria.minAmount} IS NULL OR o.totalAmount >= :#{#criteria.minAmount}) AND " +
           "(:#{#criteria.maxAmount} IS NULL OR o.totalAmount <= :#{#criteria.maxAmount})")
    List<Order> findOrdersByCriteria(@Param("criteria") OrderSearchCriteria criteria);
    
    // 7. Queries with Custom Result Processing
    
    @Query("SELECT o.status, COUNT(o), SUM(o.totalAmount), AVG(o.totalAmount) " +
           "FROM Order o GROUP BY o.status")
    List<Object[]> getOrderStatisticsByStatus();
    
    // 8. Queries with Collection Parameters
    
    @Query("SELECT o FROM Order o WHERE o.status IN :statuses")
    List<Order> findByStatusIn(@Param("statuses") Collection<OrderStatus> statuses);
    
    @Query("SELECT o FROM Order o WHERE o.customer.id IN :customerIds AND o.orderDate >= :startDate")
    List<Order> findByCustomerIdsAndDateAfter(@Param("customerIds") List<Long> customerIds,
                                             @Param("startDate") LocalDateTime startDate);
    
    // 9. Queries with Optional Parameters
    
    @Query("SELECT o FROM Order o WHERE " +
           "(:status IS NULL OR o.status = :status) AND " +
           "(:customerId IS NULL OR o.customer.id = :customerId) AND " +
           "(:startDate IS NULL OR o.orderDate >= :startDate)")
    List<Order> findOrdersWithOptionalFilters(@Param("status") OrderStatus status,
                                             @Param("customerId") Long customerId,
                                             @Param("startDate") LocalDateTime startDate);
    
    // 10. Complex Analytical Queries
    
    @Query(value = """
        WITH monthly_stats AS (
            SELECT 
                DATE_TRUNC('month', order_date) as month,
                COUNT(*) as order_count,
                SUM(total_amount) as total_revenue,
                AVG(total_amount) as avg_order_value
            FROM orders 
            WHERE order_date >= :startDate
            GROUP BY DATE_TRUNC('month', order_date)
        )
        SELECT 
            month,
            order_count,
            total_revenue,
            avg_order_value,
            LAG(total_revenue) OVER (ORDER BY month) as prev_month_revenue,
            (total_revenue - LAG(total_revenue) OVER (ORDER BY month)) / 
                LAG(total_revenue) OVER (ORDER BY month) * 100 as growth_rate
        FROM monthly_stats
        ORDER BY month
        """, nativeQuery = true)
    List<Object[]> getMonthlyOrderStatistics(@Param("startDate") LocalDateTime startDate);
}

// DTO Classes for Projections
public class OrderSummaryDTO {
    private Long id;
    private String orderNumber;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private String customerFirstName;
    private String customerLastName;
    
    public OrderSummaryDTO(Long id, String orderNumber, BigDecimal totalAmount, 
                          OrderStatus status, String customerFirstName, String customerLastName) {
        this.id = id;
        this.orderNumber = orderNumber;
        this.totalAmount = totalAmount;
        this.status = status;
        this.customerFirstName = customerFirstName;
        this.customerLastName = customerLastName;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    
    public String getCustomerFirstName() { return customerFirstName; }
    public void setCustomerFirstName(String customerFirstName) { this.customerFirstName = customerFirstName; }
    
    public String getCustomerLastName() { return customerLastName; }
    public void setCustomerLastName(String customerLastName) { this.customerLastName = customerLastName; }
}

// Interface Projection
public interface OrderProjection {
    Long getId();
    String getOrderNumber();
    BigDecimal getTotalAmount();
    OrderStatus getStatus();
    String getCustomerFirstName();
    String getCustomerLastName();
}

// Search Criteria Class
public class OrderSearchCriteria {
    private OrderStatus status;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Long customerId;
    
    // Getters and setters
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    
    public BigDecimal getMinAmount() { return minAmount; }
    public void setMinAmount(BigDecimal minAmount) { this.minAmount = minAmount; }
    
    public BigDecimal getMaxAmount() { return maxAmount; }
    public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }
    
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }
    
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }
    
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
}

// Service Layer Using Custom Queries
@Service
@Transactional
public class OrderService {
    
    private final OrderRepository orderRepository;
    
    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }
    
    @Transactional(readOnly = true)
    public List<Order> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatusJpql(status);
    }
    
    @Transactional(readOnly = true)
    public List<Order> getHighValueOrders(OrderStatus status, BigDecimal minAmount) {
        return orderRepository.findByStatusAndMinAmount(status, minAmount);
    }
    
    @Transactional(readOnly = true)
    public Optional<Order> getOrderWithDetails(Long orderId) {
        return orderRepository.findByIdWithItemsAndCustomer(orderId);
    }
    
    @Transactional(readOnly = true)
    public List<OrderSummaryDTO> getOrderSummariesSince(LocalDateTime startDate) {
        return orderRepository.getOrderSummaries(startDate);
    }
    
    @Transactional(readOnly = true)
    public BigDecimal getCustomerTotalSpending(Long customerId) {
        return orderRepository.getTotalAmountByCustomer(customerId);
    }
    
    public int cancelOldPendingOrders(int daysOld) {
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysOld);
        return orderRepository.cancelOldPendingOrders(cutoffDate);
    }
    
    public int updateOrderStatusBulk(OrderStatus oldStatus, OrderStatus newStatus) {
        return orderRepository.updateOrderStatus(oldStatus, newStatus);
    }
    
    @Transactional(readOnly = true)
    public List<Order> searchOrders(OrderSearchCriteria criteria) {
        return orderRepository.findOrdersByCriteria(criteria);
    }
    
    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> getOrderCountsByStatus() {
        List<Object[]> results = orderRepository.getOrderCountByStatus();
        return results.stream()
            .collect(Collectors.toMap(
                row -> (OrderStatus) row[0],
                row -> (Long) row[1]
            ));
    }
}
```

### Query Types Summary:

| Query Type | Use Case | Performance | Flexibility |
|------------|----------|-------------|-------------|
| **JPQL** | Object-oriented queries | Good | High |
| **Native SQL** | Database-specific features | Excellent | Very High |
| **Named Queries** | Reusable queries | Good | Medium |
| **Method Derivation** | Simple queries | Good | Low |
| **Criteria API** | Dynamic queries | Good | Very High |

### Follow-up Questions:
- How do you handle complex joins and subqueries in JPQL?
- What are the performance differences between JPQL and native queries?
- How do you implement dynamic queries when @Query isn't flexible enough?

---

## 4.4 Entity Relationships and Mappings

### Question:
**Explain the different types of JPA entity relationships and how to properly map them with examples of best practices.**

**Difficulty Level:** 🔴 Advanced

### Answer:

JPA entity relationships define how entities are associated with each other in the database. Proper mapping is crucial for data integrity, performance, and avoiding common pitfalls like N+1 queries.

### Code Example:

```java
// 1. One-to-One Relationship

// User Entity (Owning Side)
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
    
    // One-to-One relationship (owning side)
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", referencedColumnName = "id")
    private UserProfile profile;
    
    // Constructors, getters, setters
    public User() {}
    
    public User(String username, String email) {
        this.username = username;
        this.email = email;
    }
    
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public UserProfile getProfile() { return profile; }
    public void setProfile(UserProfile profile) { 
        this.profile = profile;
        if (profile != null) {
            profile.setUser(this);
        }
    }
}

// UserProfile Entity (Non-owning Side)
@Entity
@Table(name = "user_profiles")
public class UserProfile {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "first_name")
    private String firstName;
    
    @Column(name = "last_name")
    private String lastName;
    
    @Column(name = "phone_number")
    private String phoneNumber;
    
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;
    
    @Lob
    private String bio;
    
    // One-to-One relationship (non-owning side)
    @OneToOne(mappedBy = "profile", fetch = FetchType.LAZY)
    private User user;
    
    // Constructors, getters, setters
    public UserProfile() {}
    
    public UserProfile(String firstName, String lastName) {
        this.firstName = firstName;
        this.lastName = lastName;
    }
    
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}

// 2. One-to-Many / Many-to-One Relationship

// Customer Entity (One Side)
@Entity
@Table(name = "customers")
public class Customer {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "first_name", nullable = false)
    private String firstName;
    
    @Column(name = "last_name", nullable = false)
    private String lastName;
    
    @Column(unique = true, nullable = false)
    private String email;
    
    // One-to-Many relationship
    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Order> orders = new ArrayList<>();
    
    // One-to-Many with join table
    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id") // Foreign key in addresses table
    private List<Address> addresses = new ArrayList<>();
    
    // Constructors, getters, setters
    public Customer() {}
    
    public Customer(String firstName, String lastName, String email) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
    }
    
    // Helper methods for bidirectional relationships
    public void addOrder(Order order) {
        orders.add(order);
        order.setCustomer(this);
    }
    
    public void removeOrder(Order order) {
        orders.remove(order);
        order.setCustomer(null);
    }
    
    public void addAddress(Address address) {
        addresses.add(address);
    }
    
    public void removeAddress(Address address) {
        addresses.remove(address);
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
    
    public List<Order> getOrders() { return orders; }
    public void setOrders(List<Order> orders) { this.orders = orders; }
    
    public List<Address> getAddresses() { return addresses; }
    public void setAddresses(List<Address> addresses) { this.addresses = addresses; }
}

// Order Entity (Many Side)
@Entity
@Table(name = "orders")
public class Order {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "order_number", unique = true, nullable = false)
    private String orderNumber;
    
    @Column(name = "order_date", nullable = false)
    private LocalDateTime orderDate;
    
    @Column(name = "total_amount", precision = 10, scale = 2)
    private BigDecimal totalAmount;
    
    @Enumerated(EnumType.STRING)
    private OrderStatus status;
    
    // Many-to-One relationship
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
    
    // One-to-Many relationship with OrderItem
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();
    
    // Constructors, getters, setters
    public Order() {}
    
    public Order(String orderNumber, Customer customer) {
        this.orderNumber = orderNumber;
        this.customer = customer;
        this.orderDate = LocalDateTime.now();
        this.status = OrderStatus.PENDING;
    }
    
    // Helper methods
    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
        calculateTotalAmount();
    }
    
    public void removeItem(OrderItem item) {
        items.remove(item);
        item.setOrder(null);
        calculateTotalAmount();
    }
    
    private void calculateTotalAmount() {
        this.totalAmount = items.stream()
            .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    
    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }
    
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
}

// 3. Many-to-Many Relationship

// Product Entity
@Entity
@Table(name = "products")
public class Product {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(precision = 10, scale = 2)
    private BigDecimal price;
    
    @Column(name = "stock_quantity")
    private Integer stockQuantity;
    
    // Many-to-Many relationship with Category
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "product_categories",
        joinColumns = @JoinColumn(name = "product_id"),
        inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();
    
    // Many-to-Many relationship with Tag (using Set for better performance)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "product_tags",
        joinColumns = @JoinColumn(name = "product_id"),
        inverseJoinColumns = @JoinColumn(name = "tag_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "tag_id"})
    )
    private Set<Tag> tags = new HashSet<>();
    
    // Constructors, getters, setters
    public Product() {}
    
    public Product(String name, String description, BigDecimal price) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.stockQuantity = 0;
    }
    
    // Helper methods for Many-to-Many relationships
    public void addCategory(Category category) {
        categories.add(category);
        category.getProducts().add(this);
    }
    
    public void removeCategory(Category category) {
        categories.remove(category);
        category.getProducts().remove(this);
    }
    
    public void addTag(Tag tag) {
        tags.add(tag);
        tag.getProducts().add(this);
    }
    
    public void removeTag(Tag tag) {
        tags.remove(tag);
        tag.getProducts().remove(this);
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    
    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
    
    public Set<Category> getCategories() { return categories; }
    public void setCategories(Set<Category> categories) { this.categories = categories; }
    
    public Set<Tag> getTags() { return tags; }
    public void setTags(Set<Tag> tags) { this.tags = tags; }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Product product = (Product) o;
        return Objects.equals(id, product.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

// Category Entity
@Entity
@Table(name = "categories")
public class Category {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String name;
    
    private String description;
    
    // Many-to-Many relationship (non-owning side)
    @ManyToMany(mappedBy = "categories", fetch = FetchType.LAZY)
    private Set<Product> products = new HashSet<>();
    
    // Self-referencing relationship for category hierarchy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;
    
    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Set<Category> children = new HashSet<>();
    
    // Constructors, getters, setters
    public Category() {}
    
    public Category(String name, String description) {
        this.name = name;
        this.description = description;
    }
    
    // Helper methods
    public void addChild(Category child) {
        children.add(child);
        child.setParent(this);
    }
    
    public void removeChild(Category child) {
        children.remove(child);
        child.setParent(null);
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Set<Product> getProducts() { return products; }
    public void setProducts(Set<Product> products) { this.products = products; }
    
    public Category getParent() { return parent; }
    public void setParent(Category parent) { this.parent = parent; }
    
    public Set<Category> getChildren() { return children; }
    public void setChildren(Set<Category> children) { this.children = children; }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Category category = (Category) o;
        return Objects.equals(id, category.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

// 4. Complex Relationship with Join Entity

// OrderItem Entity (Join Entity with additional attributes)
@Entity
@Table(name = "order_items")
public class OrderItem {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    
    @Column(nullable = false)
    private Integer quantity;
    
    @Column(name = "unit_price", precision = 10, scale = 2, nullable = false)
    private BigDecimal price;
    
    @Column(name = "discount_percentage", precision = 5, scale = 2)
    private BigDecimal discountPercentage = BigDecimal.ZERO;
    
    // Constructors, getters, setters
    public OrderItem() {}
    
    public OrderItem(Order order, Product product, Integer quantity, BigDecimal price) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.price = price;
    }
    
    // Business methods
    public BigDecimal getSubtotal() {
        BigDecimal subtotal = price.multiply(BigDecimal.valueOf(quantity));
        if (discountPercentage != null && discountPercentage.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discount = subtotal.multiply(discountPercentage).divide(BigDecimal.valueOf(100));
            subtotal = subtotal.subtract(discount);
        }
        return subtotal;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    
    public BigDecimal getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; }
}

// 5. Inheritance Mapping

// Base Entity with Table Per Class Strategy
@Entity
@Inheritance(strategy = InheritanceType.TABLE_PER_CLASS)
@Table(name = "persons")
public abstract class Person {
    
    @Id
    @GeneratedValue(strategy = GenerationType.TABLE)
    private Long id;
    
    @Column(name = "first_name", nullable = false)
    private String firstName;
    
    @Column(name = "last_name", nullable = false)
    private String lastName;
    
    @Column(unique = true, nullable = false)
    private String email;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    // Constructors, getters, setters
    public Person() {
        this.createdAt = LocalDateTime.now();
    }
    
    public Person(String firstName, String lastName, String email) {
        this();
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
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
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

// Employee Entity (extends Person)
@Entity
@Table(name = "employees")
public class Employee extends Person {
    
    @Column(name = "employee_id", unique = true)
    private String employeeId;
    
    @Column(name = "department")
    private String department;
    
    @Column(name = "salary", precision = 10, scale = 2)
    private BigDecimal salary;
    
    @Column(name = "hire_date")
    private LocalDate hireDate;
    
    // Constructors, getters, setters
    public Employee() {}
    
    public Employee(String firstName, String lastName, String email, 
                   String employeeId, String department) {
        super(firstName, lastName, email);
        this.employeeId = employeeId;
        this.department = department;
        this.hireDate = LocalDate.now();
    }
    
    // Getters and setters
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    
    public BigDecimal getSalary() { return salary; }
    public void setSalary(BigDecimal salary) { this.salary = salary; }
    
    public LocalDate getHireDate() { return hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
}

// Supporting Entities
@Entity
@Table(name = "addresses")
public class Address {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "street_address")
    private String streetAddress;
    
    private String city;
    private String state;
    
    @Column(name = "postal_code")
    private String postalCode;
    
    private String country;
    
    @Enumerated(EnumType.STRING)
    private AddressType type;
    
    // Constructors, getters, setters
    public Address() {}
    
    public Address(String streetAddress, String city, String state, 
                  String postalCode, String country, AddressType type) {
        this.streetAddress = streetAddress;
        this.city = city;
        this.state = state;
        this.postalCode = postalCode;
        this.country = country;
        this.type = type;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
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
    
    public AddressType getType() { return type; }
    public void setType(AddressType type) { this.type = type; }
}

@Entity
@Table(name = "tags")
public class Tag {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String name;
    
    private String color;
    
    @ManyToMany(mappedBy = "tags", fetch = FetchType.LAZY)
    private Set<Product> products = new HashSet<>();
    
    // Constructors, getters, setters
    public Tag() {}
    
    public Tag(String name, String color) {
        this.name = name;
        this.color = color;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    
    public Set<Product> getProducts() { return products; }
    public void setProducts(Set<Product> products) { this.products = products; }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tag tag = (Tag) o;
        return Objects.equals(id, tag.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

// Enums
public enum AddressType {
    HOME, WORK, BILLING, SHIPPING
}
```

### Relationship Mapping Best Practices:

| Relationship | Owning Side | Fetch Type | Cascade | Best Practices |
|--------------|-------------|------------|---------|----------------|
| **@OneToOne** | Entity with FK | LAZY | ALL/PERSIST | Use @JoinColumn on owning side |
| **@OneToMany** | Many side | LAZY | ALL | Use mappedBy, avoid @JoinColumn |
| **@ManyToOne** | Many side | LAZY | PERSIST/MERGE | Always on owning side |
| **@ManyToMany** | Either side | LAZY | PERSIST/MERGE | Use Set instead of List |

### Follow-up Questions:
- How do you handle bidirectional relationships without causing infinite loops?
- What are the performance implications of different fetch strategies?
- How do you implement soft deletes with entity relationships?

---

*This completes additional sections of Chapter 4. The chapter continues with transaction management, database initialization, multiple data sources, JPA auditing, pagination and sorting, and performance optimization techniques.*