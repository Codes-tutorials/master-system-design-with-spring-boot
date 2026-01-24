# Chapter 3: Auto-Configuration Deep Dive

*Pages 41-60*

---

## 3.1 How Auto-Configuration Works

### Question:
**Explain how Spring Boot's auto-configuration mechanism works internally. What happens when the application starts up?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Spring Boot's auto-configuration is a sophisticated mechanism that automatically configures your Spring application based on the dependencies present in the classpath. It uses a combination of conditional annotations, configuration classes, and metadata to make intelligent decisions about what to configure.

**Auto-Configuration Process:**

1. **Classpath Scanning**: Spring Boot scans for `spring.factories` files
2. **Condition Evaluation**: Evaluates `@Conditional` annotations
3. **Bean Registration**: Registers beans based on conditions
4. **Configuration Application**: Applies configurations in the correct order

### Code Example:

```java
// Auto-Configuration Class Example
@Configuration
@ConditionalOnClass({DataSource.class, JdbcTemplate.class})
@ConditionalOnSingleCandidate(DataSource.class)
@EnableConfigurationProperties(JdbcProperties.class)
@Import({JdbcTemplateConfiguration.class, NamedParameterJdbcTemplateConfiguration.class})
public class JdbcTemplateAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnMissingBean(JdbcOperations.class)
    static class JdbcTemplateConfiguration {

        @Bean
        @Primary
        JdbcTemplate jdbcTemplate(DataSource dataSource, JdbcProperties properties) {
            JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
            JdbcProperties.Template template = properties.getTemplate();
            jdbcTemplate.setFetchSize(template.getFetchSize());
            jdbcTemplate.setMaxRows(template.getMaxRows());
            if (template.getQueryTimeout() != null) {
                jdbcTemplate.setQueryTimeout((int) template.getQueryTimeout().getSeconds());
            }
            return jdbcTemplate;
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnMissingBean(NamedParameterJdbcOperations.class)
    static class NamedParameterJdbcTemplateConfiguration {

        @Bean
        @Primary
        NamedParameterJdbcTemplate namedParameterJdbcTemplate(JdbcTemplate jdbcTemplate) {
            return new NamedParameterJdbcTemplate(jdbcTemplate);
        }
    }
}

// Custom Auto-Configuration Example
@Configuration
@ConditionalOnClass(RedisTemplate.class)
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(RedisConfigurationProperties.class)
public class CustomRedisAutoConfiguration {

    private final RedisConfigurationProperties properties;

    public CustomRedisAutoConfiguration(RedisConfigurationProperties properties) {
        this.properties = properties;
    }

    @Bean
    @ConditionalOnMissingBean
    public LettuceConnectionFactory redisConnectionFactory() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(properties.getHost());
        config.setPort(properties.getPort());
        config.setPassword(properties.getPassword());
        config.setDatabase(properties.getDatabase());

        LettuceClientConfiguration clientConfig = LettuceClientConfiguration.builder()
            .commandTimeout(Duration.ofSeconds(properties.getTimeout()))
            .shutdownTimeout(Duration.ofSeconds(properties.getShutdownTimeout()))
            .build();

        return new LettuceConnectionFactory(config, clientConfig);
    }

    @Bean
    @ConditionalOnMissingBean(name = "redisTemplate")
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        
        // Configure serializers
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(Object.class);
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        objectMapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance, 
            ObjectMapper.DefaultTyping.NON_FINAL);
        serializer.setObjectMapper(objectMapper);

        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(serializer);
        template.setHashValueSerializer(serializer);
        template.afterPropertiesSet();
        
        return template;
    }

    @Bean
    @ConditionalOnMissingBean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        StringRedisTemplate template = new StringRedisTemplate();
        template.setConnectionFactory(connectionFactory);
        return template;
    }

    @Bean
    @ConditionalOnMissingBean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(properties.getCache().getTtl()))
            .serializeKeysWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer()));

        return RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(config)
            .build();
    }
}

// Configuration Properties
@ConfigurationProperties(prefix = "app.redis")
public class RedisConfigurationProperties {
    
    private String host = "localhost";
    private int port = 6379;
    private String password;
    private int database = 0;
    private int timeout = 2000;
    private int shutdownTimeout = 100;
    private Cache cache = new Cache();

    public static class Cache {
        private int ttl = 60; // minutes
        
        public int getTtl() { return ttl; }
        public void setTtl(int ttl) { this.ttl = ttl; }
    }

    // Getters and setters
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public int getDatabase() { return database; }
    public void setDatabase(int database) { this.database = database; }

    public int getTimeout() { return timeout; }
    public void setTimeout(int timeout) { this.timeout = timeout; }

    public int getShutdownTimeout() { return shutdownTimeout; }
    public void setShutdownTimeout(int shutdownTimeout) { this.shutdownTimeout = shutdownTimeout; }

    public Cache getCache() { return cache; }
    public void setCache(Cache cache) { this.cache = cache; }
}

// Auto-Configuration Registration
// META-INF/spring.factories
/*
org.springframework.boot.autoconfigure.EnableAutoConfiguration=\
com.example.autoconfigure.CustomRedisAutoConfiguration
*/

// Conditional Auto-Configuration
@Configuration
@ConditionalOnClass(name = "org.springframework.security.config.annotation.web.configuration.EnableWebSecurity")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(name = "app.security.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(SecurityConfigurationProperties.class)
public class CustomSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Configuration
    @ConditionalOnProperty(name = "app.security.jwt.enabled", havingValue = "true")
    static class JwtConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint() {
            return new JwtAuthenticationEntryPoint();
        }

        @Bean
        @ConditionalOnMissingBean
        public JwtRequestFilter jwtRequestFilter() {
            return new JwtRequestFilter();
        }
    }
}

// Auto-Configuration Ordering
@Configuration
@AutoConfigureAfter(DataSourceAutoConfiguration.class)
@AutoConfigureBefore(JpaRepositoriesAutoConfiguration.class)
@ConditionalOnClass({LocalContainerEntityManagerFactoryBean.class, EntityManager.class})
@ConditionalOnBean(DataSource.class)
@ConditionalOnMissingBean(type = "javax.persistence.EntityManagerFactory")
public class CustomJpaAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(
            DataSource dataSource, JpaProperties jpaProperties) {
        
        LocalContainerEntityManagerFactoryBean factory = 
            new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(dataSource);
        factory.setPackagesToScan("com.example.entity");
        
        HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        vendorAdapter.setGenerateDdl(jpaProperties.isGenerateDdl());
        vendorAdapter.setShowSql(jpaProperties.isShowSql());
        factory.setJpaVendorAdapter(vendorAdapter);
        
        return factory;
    }

    @Bean
    @ConditionalOnMissingBean
    public PlatformTransactionManager transactionManager(EntityManagerFactory emf) {
        return new JpaTransactionManager(emf);
    }
}

// Failure Analysis
public class CustomFailureAnalyzer extends AbstractFailureAnalyzer<CustomException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, CustomException cause) {
        return new FailureAnalysis(
            "Custom configuration failed: " + cause.getMessage(),
            "Check your configuration properties and ensure all required dependencies are available",
            cause
        );
    }
}

// Auto-Configuration Import Selector
public class CustomImportSelector implements ImportSelector {

    @Override
    public String[] selectImports(AnnotationMetadata importingClassMetadata) {
        List<String> imports = new ArrayList<>();
        
        if (ClassUtils.isPresent("org.springframework.data.redis.core.RedisTemplate", 
                getClass().getClassLoader())) {
            imports.add("com.example.autoconfigure.RedisAutoConfiguration");
        }
        
        if (ClassUtils.isPresent("org.springframework.security.core.Authentication", 
                getClass().getClassLoader())) {
            imports.add("com.example.autoconfigure.SecurityAutoConfiguration");
        }
        
        return imports.toArray(new String[0]);
    }
}

// Using Import Selector
@Configuration
@Import(CustomImportSelector.class)
public class CustomAutoConfigurationImport {
}

// Auto-Configuration Metadata
// META-INF/spring-configuration-metadata.json
/*
{
  "groups": [
    {
      "name": "app.redis",
      "type": "com.example.RedisConfigurationProperties",
      "sourceType": "com.example.RedisConfigurationProperties"
    }
  ],
  "properties": [
    {
      "name": "app.redis.host",
      "type": "java.lang.String",
      "description": "Redis server host",
      "defaultValue": "localhost"
    },
    {
      "name": "app.redis.port",
      "type": "java.lang.Integer",
      "description": "Redis server port",
      "defaultValue": 6379
    }
  ]
}
*/
```

### Auto-Configuration Debug:

```java
// Auto-Configuration Report Service
@Component
public class AutoConfigurationReportService {

    @Autowired
    private ConfigurableApplicationContext applicationContext;

    public void printAutoConfigurationReport() {
        ConditionEvaluationReport report = ConditionEvaluationReport
            .get(applicationContext.getBeanFactory());

        System.out.println("=== AUTO-CONFIGURATION REPORT ===");
        
        // Positive matches
        System.out.println("\nPositive matches:");
        report.getConditionAndOutcomesBySource().entrySet().stream()
            .filter(entry -> entry.getValue().isFullMatch())
            .forEach(entry -> {
                System.out.println("   " + entry.getKey());
                entry.getValue().forEach(outcome -> 
                    System.out.println("      - " + outcome.getOutcome()));
            });

        // Negative matches
        System.out.println("\nNegative matches:");
        report.getConditionAndOutcomesBySource().entrySet().stream()
            .filter(entry -> !entry.getValue().isFullMatch())
            .forEach(entry -> {
                System.out.println("   " + entry.getKey());
                entry.getValue().forEach(outcome -> 
                    System.out.println("      - " + outcome.getOutcome()));
            });

        // Exclusions
        System.out.println("\nExclusions:");
        report.getExclusions().forEach(exclusion -> 
            System.out.println("   " + exclusion));
    }
}

// Application Event Listener for Auto-Configuration
@Component
public class AutoConfigurationEventListener {

    @EventListener
    public void handleAutoConfigurationImportEvent(AutoConfigurationImportEvent event) {
        System.out.println("Auto-configuration classes being imported:");
        event.getCandidateConfigurations().forEach(config -> 
            System.out.println("  - " + config));
    }
}
```

### Follow-up Questions:
- How does Spring Boot determine the order of auto-configuration classes?
- What happens when multiple auto-configuration classes try to create the same bean?
- How can you debug auto-configuration issues?

---

## 3.2 @EnableAutoConfiguration Explained

### Question:
**What is the role of @EnableAutoConfiguration annotation and how does it differ from @SpringBootApplication?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

`@EnableAutoConfiguration` is the core annotation that enables Spring Boot's auto-configuration mechanism. It tells Spring Boot to automatically configure your application based on the dependencies you have added to the classpath.

**@SpringBootApplication is a composite annotation that includes:**
- `@Configuration`
- `@EnableAutoConfiguration`
- `@ComponentScan`

### Code Example:

```java
// Manual Configuration (without @SpringBootApplication)
@Configuration
@EnableAutoConfiguration
@ComponentScan(basePackages = "com.example")
public class ManualApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(ManualApplication.class, args);
    }
}

// Equivalent to @SpringBootApplication
@SpringBootApplication
public class AutoApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(AutoApplication.class, args);
    }
}

// Custom @EnableAutoConfiguration with Exclusions
@Configuration
@EnableAutoConfiguration(exclude = {
    DataSourceAutoConfiguration.class,
    HibernateJpaAutoConfiguration.class,
    SecurityAutoConfiguration.class
})
@ComponentScan
public class CustomAutoConfigApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(CustomAutoConfigApplication.class, args);
    }
}

// Selective Auto-Configuration
@Configuration
@EnableAutoConfiguration(excludeName = {
    "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration",
    "org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration"
})
@ComponentScan
public class SelectiveAutoConfigApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(SelectiveAutoConfigApplication.class, args);
    }
}

// Understanding @EnableAutoConfiguration Internals
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@AutoConfigurationPackage
@Import(AutoConfigurationImportSelector.class)
public @interface EnableAutoConfiguration {
    
    String ENABLED_OVERRIDE_PROPERTY = "spring.boot.enableautoconfiguration";
    
    Class<?>[] exclude() default {};
    
    String[] excludeName() default {};
}

// Custom Auto-Configuration Import Selector
public class CustomAutoConfigurationImportSelector implements ImportSelector, 
        DeferredImportSelector, BeanClassLoaderAware, ResourceLoaderAware, 
        BeanFactoryAware, EnvironmentAware, Ordered {

    private ClassLoader beanClassLoader;
    private ResourceLoader resourceLoader;
    private ConfigurableListableBeanFactory beanFactory;
    private Environment environment;

    @Override
    public String[] selectImports(AnnotationMetadata annotationMetadata) {
        if (!isEnabled(annotationMetadata)) {
            return NO_IMPORTS;
        }
        
        AutoConfigurationEntry autoConfigurationEntry = 
            getAutoConfigurationEntry(annotationMetadata);
        return StringUtils.toStringArray(autoConfigurationEntry.getConfigurations());
    }

    protected AutoConfigurationEntry getAutoConfigurationEntry(
            AnnotationMetadata annotationMetadata) {
        
        if (!isEnabled(annotationMetadata)) {
            return EMPTY_ENTRY;
        }
        
        AnnotationAttributes attributes = getAttributes(annotationMetadata);
        List<String> configurations = getCandidateConfigurations(annotationMetadata, attributes);
        configurations = removeDuplicates(configurations);
        Set<String> exclusions = getExclusions(annotationMetadata, attributes);
        checkExcludedClasses(configurations, exclusions);
        configurations.removeAll(exclusions);
        configurations = getConfigurationClassFilter().filter(configurations);
        fireAutoConfigurationImportEvents(configurations, exclusions);
        
        return new AutoConfigurationEntry(configurations, exclusions);
    }

    protected List<String> getCandidateConfigurations(AnnotationMetadata metadata,
            AnnotationAttributes attributes) {
        List<String> configurations = SpringFactoriesLoader.loadFactoryNames(
            getSpringFactoriesLoaderFactoryClass(), getBeanClassLoader());
        
        Assert.notEmpty(configurations, 
            "No auto configuration classes found in META-INF/spring.factories");
        return configurations;
    }

    protected Class<?> getSpringFactoriesLoaderFactoryClass() {
        return EnableAutoConfiguration.class;
    }

    // Other methods...
    
    @Override
    public void setBeanClassLoader(ClassLoader classLoader) {
        this.beanClassLoader = classLoader;
    }

    @Override
    public void setResourceLoader(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        this.beanFactory = (ConfigurableListableBeanFactory) beanFactory;
    }

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE - 1;
    }
}

// Auto-Configuration Package Registration
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@Import(AutoConfigurationPackages.Registrar.class)
public @interface AutoConfigurationPackage {
    
    String[] basePackages() default {};
    
    Class<?>[] basePackageClasses() default {};
}

// Package Registrar
static class Registrar implements ImportBeanDefinitionRegistrar, DeterminableImports {

    @Override
    public void registerBeanDefinitions(AnnotationMetadata metadata,
            BeanDefinitionRegistry registry) {
        register(registry, new PackageImports(metadata).getPackageNames().toArray(new String[0]));
    }

    @Override
    public Set<Object> determineImports(AnnotationMetadata metadata) {
        return Collections.singleton(new PackageImports(metadata));
    }
}

// Conditional Auto-Configuration Example
@Configuration
@ConditionalOnClass(RedisOperations.class)
@EnableConfigurationProperties(RedisProperties.class)
@Import({LettuceConnectionConfiguration.class, JedisConnectionConfiguration.class})
public class RedisAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "redisTemplate")
    @ConditionalOnSingleCandidate(RedisConnectionFactory.class)
    public RedisTemplate<Object, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
        RedisTemplate<Object, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(redisConnectionFactory);
        return template;
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnSingleCandidate(RedisConnectionFactory.class)
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory redisConnectionFactory) {
        return new StringRedisTemplate(redisConnectionFactory);
    }
}

// Auto-Configuration Testing
@TestConfiguration
public class TestAutoConfiguration {

    @Bean
    @Primary
    public DataSource testDataSource() {
        return new EmbeddedDatabaseBuilder()
            .setType(EmbeddedDatabaseType.H2)
            .build();
    }

    @Bean
    @Primary
    public EmailService mockEmailService() {
        return Mockito.mock(EmailService.class);
    }
}

// Auto-Configuration Properties
@ConfigurationProperties(prefix = "spring.redis")
public class RedisProperties {

    private String host = "localhost";
    private int port = 6379;
    private String password;
    private int database = 0;
    private String url;
    private Duration timeout;
    private Duration connectTimeout;
    private String clientName;
    private ClientType clientType = ClientType.LETTUCE;
    
    private final Sentinel sentinel = new Sentinel();
    private final Cluster cluster = new Cluster();
    private final Jedis jedis = new Jedis();
    private final Lettuce lettuce = new Lettuce();

    public enum ClientType {
        LETTUCE, JEDIS
    }

    public static class Sentinel {
        private String master;
        private List<String> nodes = new ArrayList<>();
        private String password;
        
        // Getters and setters
    }

    public static class Cluster {
        private List<String> nodes = new ArrayList<>();
        private Integer maxRedirects;
        
        // Getters and setters
    }

    public static class Jedis {
        private final Pool pool = new Pool();
        
        public static class Pool {
            private Boolean enabled = true;
            private int maxIdle = 8;
            private int minIdle = 0;
            private int maxActive = 8;
            private Duration maxWait = Duration.ofMillis(-1);
            private Duration timeBetweenEvictionRuns;
            
            // Getters and setters
        }
        
        // Getters and setters
    }

    public static class Lettuce {
        private Duration shutdownTimeout = Duration.ofMillis(100);
        private final Pool pool = new Pool();
        private final Cluster cluster = new Cluster();
        
        public static class Pool {
            private Boolean enabled = true;
            private int maxIdle = 8;
            private int minIdle = 0;
            private int maxActive = 8;
            private Duration maxWait = Duration.ofMillis(-1);
            private Duration timeBetweenEvictionRuns;
            
            // Getters and setters
        }
        
        public static class Cluster {
            private final Refresh refresh = new Refresh();
            
            public static class Refresh {
                private Duration period;
                private boolean adaptive;
                
                // Getters and setters
            }
            
            // Getters and setters
        }
        
        // Getters and setters
    }

    // Main class getters and setters
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    // ... other getters and setters
}

// Auto-Configuration Report
@Component
public class AutoConfigurationAnalyzer {

    @Autowired
    private ApplicationContext applicationContext;

    @EventListener
    public void onApplicationReady(ApplicationReadyEvent event) {
        analyzeAutoConfiguration();
    }

    private void analyzeAutoConfiguration() {
        ConfigurableApplicationContext configurableContext = 
            (ConfigurableApplicationContext) applicationContext;
        
        ConditionEvaluationReport report = ConditionEvaluationReport
            .get(configurableContext.getBeanFactory());

        System.out.println("\n=== AUTO-CONFIGURATION ANALYSIS ===");
        
        Map<String, ConditionAndOutcomes> conditionAndOutcomesBySource = 
            report.getConditionAndOutcomesBySource();

        long positiveMatches = conditionAndOutcomesBySource.values().stream()
            .mapToLong(outcomes -> outcomes.isFullMatch() ? 1 : 0)
            .sum();

        long negativeMatches = conditionAndOutcomesBySource.size() - positiveMatches;

        System.out.println("Total auto-configuration classes evaluated: " + 
            conditionAndOutcomesBySource.size());
        System.out.println("Positive matches: " + positiveMatches);
        System.out.println("Negative matches: " + negativeMatches);
        System.out.println("Exclusions: " + report.getExclusions().size());

        // Print some examples
        System.out.println("\nSample positive matches:");
        conditionAndOutcomesBySource.entrySet().stream()
            .filter(entry -> entry.getValue().isFullMatch())
            .limit(5)
            .forEach(entry -> System.out.println("  - " + 
                entry.getKey().substring(entry.getKey().lastIndexOf('.') + 1)));
    }
}
```

### Follow-up Questions:
- How do you create a custom auto-configuration that runs before/after specific configurations?
- What is the difference between @Import and @EnableAutoConfiguration?
- How does Spring Boot handle circular dependencies in auto-configuration?

---

## 3.3 Creating Custom Auto-Configuration

### Question:
**How do you create a custom auto-configuration class? Walk through the complete process including registration and testing.**

**Difficulty Level:** 🔴 Advanced

### Answer:

Creating custom auto-configuration allows you to provide automatic configuration for your own libraries or common patterns in your organization. The process involves creating configuration classes, defining conditions, and registering them properly.

### Complete Custom Auto-Configuration Example:

```java
// 1. Configuration Properties
@ConfigurationProperties(prefix = "app.notification")
public class NotificationProperties {
    
    private boolean enabled = true;
    private String defaultSender = "noreply@example.com";
    private Email email = new Email();
    private Sms sms = new Sms();
    private Slack slack = new Slack();
    
    public static class Email {
        private boolean enabled = true;
        private String host = "localhost";
        private int port = 587;
        private String username;
        private String password;
        private boolean startTls = true;
        private int connectionTimeout = 5000;
        private int readTimeout = 5000;
        
        // Getters and setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        
        public boolean isStartTls() { return startTls; }
        public void setStartTls(boolean startTls) { this.startTls = startTls; }
        
        public int getConnectionTimeout() { return connectionTimeout; }
        public void setConnectionTimeout(int connectionTimeout) { this.connectionTimeout = connectionTimeout; }
        
        public int getReadTimeout() { return readTimeout; }
        public void setReadTimeout(int readTimeout) { this.readTimeout = readTimeout; }
    }
    
    public static class Sms {
        private boolean enabled = false;
        private String provider = "twilio";
        private String accountSid;
        private String authToken;
        private String fromNumber;
        
        // Getters and setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        
        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        
        public String getAccountSid() { return accountSid; }
        public void setAccountSid(String accountSid) { this.accountSid = accountSid; }
        
        public String getAuthToken() { return authToken; }
        public void setAuthToken(String authToken) { this.authToken = authToken; }
        
        public String getFromNumber() { return fromNumber; }
        public void setFromNumber(String fromNumber) { this.fromNumber = fromNumber; }
    }
    
    public static class Slack {
        private boolean enabled = false;
        private String webhookUrl;
        private String channel = "#general";
        private String username = "notification-bot";
        
        // Getters and setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        
        public String getWebhookUrl() { return webhookUrl; }
        public void setWebhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; }
        
        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
    }
    
    // Main class getters and setters
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    
    public String getDefaultSender() { return defaultSender; }
    public void setDefaultSender(String defaultSender) { this.defaultSender = defaultSender; }
    
    public Email getEmail() { return email; }
    public void setEmail(Email email) { this.email = email; }
    
    public Sms getSms() { return sms; }
    public void setSms(Sms sms) { this.sms = sms; }
    
    public Slack getSlack() { return slack; }
    public void setSlack(Slack slack) { this.slack = slack; }
}

// 2. Service Interfaces and Implementations
public interface NotificationService {
    void sendNotification(String recipient, String subject, String message);
    boolean isEnabled();
}

@Component
public class EmailNotificationService implements NotificationService {
    
    private final JavaMailSender mailSender;
    private final NotificationProperties.Email emailProperties;
    private final String defaultSender;
    
    public EmailNotificationService(JavaMailSender mailSender, 
                                  NotificationProperties properties) {
        this.mailSender = mailSender;
        this.emailProperties = properties.getEmail();
        this.defaultSender = properties.getDefaultSender();
    }
    
    @Override
    public void sendNotification(String recipient, String subject, String message) {
        if (!isEnabled()) {
            throw new IllegalStateException("Email notifications are disabled");
        }
        
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            
            helper.setFrom(defaultSender);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(message, true);
            
            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email notification", e);
        }
    }
    
    @Override
    public boolean isEnabled() {
        return emailProperties.isEnabled();
    }
}

@Component
public class SmsNotificationService implements NotificationService {
    
    private final NotificationProperties.Sms smsProperties;
    
    public SmsNotificationService(NotificationProperties properties) {
        this.smsProperties = properties.getSms();
    }
    
    @Override
    public void sendNotification(String recipient, String subject, String message) {
        if (!isEnabled()) {
            throw new IllegalStateException("SMS notifications are disabled");
        }
        
        // Simulate SMS sending (in real implementation, use Twilio, AWS SNS, etc.)
        System.out.println("Sending SMS to " + recipient + ": " + message);
    }
    
    @Override
    public boolean isEnabled() {
        return smsProperties.isEnabled();
    }
}

@Component
public class SlackNotificationService implements NotificationService {
    
    private final NotificationProperties.Slack slackProperties;
    private final RestTemplate restTemplate;
    
    public SlackNotificationService(NotificationProperties properties, RestTemplate restTemplate) {
        this.slackProperties = properties.getSlack();
        this.restTemplate = restTemplate;
    }
    
    @Override
    public void sendNotification(String recipient, String subject, String message) {
        if (!isEnabled()) {
            throw new IllegalStateException("Slack notifications are disabled");
        }
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("channel", slackProperties.getChannel());
        payload.put("username", slackProperties.getUsername());
        payload.put("text", subject + ": " + message);
        
        try {
            restTemplate.postForEntity(slackProperties.getWebhookUrl(), payload, String.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send Slack notification", e);
        }
    }
    
    @Override
    public boolean isEnabled() {
        return slackProperties.isEnabled() && 
               slackProperties.getWebhookUrl() != null && 
               !slackProperties.getWebhookUrl().isEmpty();
    }
}

// 3. Composite Notification Service
@Component
public class CompositeNotificationService {
    
    private final List<NotificationService> notificationServices;
    
    public CompositeNotificationService(List<NotificationService> notificationServices) {
        this.notificationServices = notificationServices;
    }
    
    public void sendNotification(String recipient, String subject, String message) {
        notificationServices.stream()
            .filter(NotificationService::isEnabled)
            .forEach(service -> {
                try {
                    service.sendNotification(recipient, subject, message);
                } catch (Exception e) {
                    // Log error but continue with other services
                    System.err.println("Failed to send notification via " + 
                        service.getClass().getSimpleName() + ": " + e.getMessage());
                }
            });
    }
    
    public void sendNotificationAsync(String recipient, String subject, String message) {
        CompletableFuture.runAsync(() -> sendNotification(recipient, subject, message));
    }
}

// 4. Custom Conditions
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnNotificationEnabledCondition.class)
public @interface ConditionalOnNotificationEnabled {
    String value() default "";
}

public class OnNotificationEnabledCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Environment environment = context.getEnvironment();
        
        // Check if notifications are globally enabled
        boolean globallyEnabled = environment.getProperty(
            "app.notification.enabled", Boolean.class, true);
        
        if (!globallyEnabled) {
            return false;
        }
        
        // Check specific notification type if specified
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnNotificationEnabled.class.getName());
        
        if (attributes != null) {
            String notificationType = (String) attributes.get("value");
            if (StringUtils.hasText(notificationType)) {
                return environment.getProperty(
                    "app.notification." + notificationType + ".enabled", 
                    Boolean.class, false);
            }
        }
        
        return true;
    }
}

// 5. Main Auto-Configuration Class
@Configuration
@ConditionalOnProperty(name = "app.notification.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(NotificationProperties.class)
@AutoConfigureAfter(MailSenderAutoConfiguration.class)
public class NotificationAutoConfiguration {
    
    private final NotificationProperties properties;
    
    public NotificationAutoConfiguration(NotificationProperties properties) {
        this.properties = properties;
    }
    
    @Configuration
    @ConditionalOnClass(JavaMailSender.class)
    @ConditionalOnProperty(name = "app.notification.email.enabled", havingValue = "true", matchIfMissing = true)
    static class EmailNotificationConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public JavaMailSender javaMailSender(NotificationProperties properties) {
            JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
            NotificationProperties.Email emailProps = properties.getEmail();
            
            mailSender.setHost(emailProps.getHost());
            mailSender.setPort(emailProps.getPort());
            mailSender.setUsername(emailProps.getUsername());
            mailSender.setPassword(emailProps.getPassword());
            
            Properties props = mailSender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", emailProps.isStartTls());
            props.put("mail.smtp.connectiontimeout", emailProps.getConnectionTimeout());
            props.put("mail.smtp.timeout", emailProps.getReadTimeout());
            
            return mailSender;
        }
        
        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnBean(JavaMailSender.class)
        public EmailNotificationService emailNotificationService(
                JavaMailSender mailSender, NotificationProperties properties) {
            return new EmailNotificationService(mailSender, properties);
        }
    }
    
    @Configuration
    @ConditionalOnProperty(name = "app.notification.sms.enabled", havingValue = "true")
    static class SmsNotificationConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public SmsNotificationService smsNotificationService(NotificationProperties properties) {
            return new SmsNotificationService(properties);
        }
    }
    
    @Configuration
    @ConditionalOnClass(RestTemplate.class)
    @ConditionalOnProperty(name = "app.notification.slack.enabled", havingValue = "true")
    static class SlackNotificationConfiguration {
        
        @Bean
        @ConditionalOnMissingBean(name = "notificationRestTemplate")
        public RestTemplate notificationRestTemplate() {
            RestTemplate restTemplate = new RestTemplate();
            restTemplate.setRequestFactory(new HttpComponentsClientHttpRequestFactory());
            return restTemplate;
        }
        
        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnBean(RestTemplate.class)
        public SlackNotificationService slackNotificationService(
                NotificationProperties properties, 
                @Qualifier("notificationRestTemplate") RestTemplate restTemplate) {
            return new SlackNotificationService(properties, restTemplate);
        }
    }
    
    @Bean
    @ConditionalOnMissingBean
    public CompositeNotificationService compositeNotificationService(
            List<NotificationService> notificationServices) {
        return new CompositeNotificationService(notificationServices);
    }
    
    @Bean
    @ConditionalOnMissingBean
    public NotificationHealthIndicator notificationHealthIndicator(
            List<NotificationService> notificationServices) {
        return new NotificationHealthIndicator(notificationServices);
    }
}

// 6. Health Indicator
@Component
public class NotificationHealthIndicator implements HealthIndicator {
    
    private final List<NotificationService> notificationServices;
    
    public NotificationHealthIndicator(List<NotificationService> notificationServices) {
        this.notificationServices = notificationServices;
    }
    
    @Override
    public Health health() {
        Health.Builder builder = Health.up();
        
        Map<String, Object> details = new HashMap<>();
        
        for (NotificationService service : notificationServices) {
            String serviceName = service.getClass().getSimpleName();
            boolean enabled = service.isEnabled();
            details.put(serviceName, enabled ? "UP" : "DISABLED");
            
            if (!enabled) {
                builder.down();
            }
        }
        
        details.put("totalServices", notificationServices.size());
        details.put("enabledServices", notificationServices.stream()
            .mapToInt(service -> service.isEnabled() ? 1 : 0)
            .sum());
        
        return builder.withDetails(details).build();
    }
}

// 7. Auto-Configuration Registration
// Create META-INF/spring.factories file:
/*
org.springframework.boot.autoconfigure.EnableAutoConfiguration=\
com.example.autoconfigure.NotificationAutoConfiguration

org.springframework.boot.actuate.autoconfigure.health.HealthIndicatorAutoConfiguration=\
com.example.autoconfigure.NotificationHealthIndicator
*/

// 8. Configuration Metadata
// Create META-INF/spring-configuration-metadata.json:
/*
{
  "groups": [
    {
      "name": "app.notification",
      "type": "com.example.NotificationProperties",
      "sourceType": "com.example.NotificationProperties"
    },
    {
      "name": "app.notification.email",
      "type": "com.example.NotificationProperties$Email",
      "sourceType": "com.example.NotificationProperties"
    }
  ],
  "properties": [
    {
      "name": "app.notification.enabled",
      "type": "java.lang.Boolean",
      "description": "Whether notification services are enabled",
      "defaultValue": true
    },
    {
      "name": "app.notification.default-sender",
      "type": "java.lang.String",
      "description": "Default sender email address",
      "defaultValue": "noreply@example.com"
    },
    {
      "name": "app.notification.email.enabled",
      "type": "java.lang.Boolean",
      "description": "Whether email notifications are enabled",
      "defaultValue": true
    },
    {
      "name": "app.notification.email.host",
      "type": "java.lang.String",
      "description": "SMTP server host",
      "defaultValue": "localhost"
    }
  ]
}
*/

// 9. Testing Auto-Configuration
@TestConfiguration
@Import(NotificationAutoConfiguration.class)
public class NotificationAutoConfigurationTest {
    
    @Test
    @DisplayName("Should create email notification service when email is enabled")
    public void shouldCreateEmailNotificationService() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(NotificationAutoConfiguration.class))
            .withPropertyValues(
                "app.notification.email.enabled=true",
                "app.notification.email.host=smtp.example.com",
                "app.notification.email.username=test@example.com",
                "app.notification.email.password=password"
            );
        
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(EmailNotificationService.class);
            assertThat(context).hasSingleBean(JavaMailSender.class);
            
            EmailNotificationService service = context.getBean(EmailNotificationService.class);
            assertThat(service.isEnabled()).isTrue();
        });
    }
    
    @Test
    @DisplayName("Should not create email notification service when email is disabled")
    public void shouldNotCreateEmailNotificationServiceWhenDisabled() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(NotificationAutoConfiguration.class))
            .withPropertyValues("app.notification.email.enabled=false");
        
        contextRunner.run(context -> {
            assertThat(context).doesNotHaveBean(EmailNotificationService.class);
        });
    }
    
    @Test
    @DisplayName("Should create composite notification service")
    public void shouldCreateCompositeNotificationService() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(NotificationAutoConfiguration.class))
            .withPropertyValues("app.notification.enabled=true");
        
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(CompositeNotificationService.class);
        });
    }
}

// 10. Starter Module (Optional)
// Create a separate starter module with pom.xml:
/*
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-mail</artifactId>
        <optional>true</optional>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
        <optional>true</optional>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
        <optional>true</optional>
    </dependency>
</dependencies>
*/
```

### Usage Example:

```properties
# application.properties
app.notification.enabled=true
app.notification.default-sender=noreply@mycompany.com

# Email configuration
app.notification.email.enabled=true
app.notification.email.host=smtp.gmail.com
app.notification.email.port=587
app.notification.email.username=your-email@gmail.com
app.notification.email.password=your-app-password
app.notification.email.start-tls=true

# SMS configuration
app.notification.sms.enabled=true
app.notification.sms.provider=twilio
app.notification.sms.account-sid=your-account-sid
app.notification.sms.auth-token=your-auth-token
app.notification.sms.from-number=+1234567890

# Slack configuration
app.notification.slack.enabled=true
app.notification.slack.webhook-url=https://hooks.slack.com/services/YOUR/WEBHOOK/URL
app.notification.slack.channel=#notifications
app.notification.slack.username=notification-bot
```

### Follow-up Questions:
- How do you handle versioning and backward compatibility in custom auto-configurations?
- What are the best practices for testing auto-configuration classes?
- How do you provide configuration hints and IDE support for your custom properties?

---

## 3.4 Conditional Auto-Configuration

### Question:
**How do you implement conditional logic in auto-configuration classes to make them more flexible and environment-aware?**

**Difficulty Level:** 🔴 Advanced

### Answer:

Conditional auto-configuration allows you to create smart, adaptive configurations that respond to the environment, available dependencies, and user preferences. This makes auto-configurations more flexible and prevents conflicts.

### Code Example:

```java
// Multi-Database Auto-Configuration with Conditions
@Configuration
@ConditionalOnClass(DataSource.class)
@EnableConfigurationProperties(DatabaseProperties.class)
public class DatabaseAutoConfiguration {

    @Configuration
    @ConditionalOnClass(name = "com.mysql.cj.jdbc.Driver")
    @ConditionalOnProperty(name = "app.database.type", havingValue = "mysql")
    static class MySQLConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public DataSource mysqlDataSource(DatabaseProperties properties) {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(properties.getUrl());
            config.setUsername(properties.getUsername());
            config.setPassword(properties.getPassword());
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            
            // MySQL-specific optimizations
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            config.addDataSourceProperty("useServerPrepStmts", "true");
            
            return new HikariDataSource(config);
        }
        
        @Bean
        @ConditionalOnMissingBean
        public PlatformTransactionManager mysqlTransactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }

    @Configuration
    @ConditionalOnClass(name = "org.postgresql.Driver")
    @ConditionalOnProperty(name = "app.database.type", havingValue = "postgresql")
    static class PostgreSQLConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public DataSource postgresqlDataSource(DatabaseProperties properties) {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(properties.getUrl());
            config.setUsername(properties.getUsername());
            config.setPassword(properties.getPassword());
            config.setDriverClassName("org.postgresql.Driver");
            
            // PostgreSQL-specific optimizations
            config.addDataSourceProperty("ApplicationName", "SpringBootApp");
            config.addDataSourceProperty("reWriteBatchedInserts", "true");
            
            return new HikariDataSource(config);
        }
    }

    @Configuration
    @ConditionalOnClass(name = "org.h2.Driver")
    @ConditionalOnProperty(name = "app.database.type", havingValue = "h2", matchIfMissing = true)
    static class H2Configuration {
        
        @Bean
        @ConditionalOnMissingBean
        public DataSource h2DataSource() {
            return new EmbeddedDatabaseBuilder()
                .setType(EmbeddedDatabaseType.H2)
                .setName("testdb")
                .addScript("classpath:schema.sql")
                .build();
        }
    }
}

// Environment-Aware Cache Auto-Configuration
@Configuration
@ConditionalOnClass(CacheManager.class)
@EnableConfigurationProperties(CacheProperties.class)
public class CacheAutoConfiguration {

    @Configuration
    @ConditionalOnClass(RedisTemplate.class)
    @ConditionalOnProperty(name = "app.cache.type", havingValue = "redis")
    @ConditionalOnBean(RedisConnectionFactory.class)
    static class RedisCacheConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public RedisCacheManager redisCacheManager(
                RedisConnectionFactory connectionFactory,
                CacheProperties properties) {
            
            RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(properties.getRedis().getTtl())
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                    .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                    .fromSerializer(new GenericJackson2JsonRedisSerializer()));
            
            if (!properties.getRedis().isCacheNullValues()) {
                config = config.disableCachingNullValues();
            }
            
            return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(config)
                .build();
        }
    }

    @Configuration
    @ConditionalOnClass(name = "com.hazelcast.core.HazelcastInstance")
    @ConditionalOnProperty(name = "app.cache.type", havingValue = "hazelcast")
    static class HazelcastCacheConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public HazelcastInstance hazelcastInstance(CacheProperties properties) {
            Config config = new Config();
            config.setInstanceName("spring-boot-cache");
            
            // Configure network
            NetworkConfig networkConfig = config.getNetworkConfig();
            networkConfig.setPort(properties.getHazelcast().getPort());
            networkConfig.setPortAutoIncrement(true);
            
            return Hazelcast.newHazelcastInstance(config);
        }
        
        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnBean(HazelcastInstance.class)
        public CacheManager hazelcastCacheManager(HazelcastInstance hazelcastInstance) {
            return new HazelcastCacheManager(hazelcastInstance);
        }
    }

    @Configuration
    @ConditionalOnMissingBean(CacheManager.class)
    static class SimpleCacheConfiguration {
        
        @Bean
        public CacheManager simpleCacheManager(CacheProperties properties) {
            SimpleCacheManager cacheManager = new SimpleCacheManager();
            
            List<Cache> caches = properties.getCacheNames().stream()
                .map(name -> new ConcurrentMapCache(name, 
                    CacheBuilder.newBuilder()
                        .maximumSize(properties.getSimple().getMaxSize())
                        .expireAfterWrite(properties.getSimple().getTtl())
                        .build()
                        .asMap(), 
                    false))
                .collect(Collectors.toList());
            
            cacheManager.setCaches(caches);
            return cacheManager;
        }
    }
}

// Profile and Environment Conditional Configuration
@Configuration
@ConditionalOnProperty(name = "app.monitoring.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(MonitoringProperties.class)
public class MonitoringAutoConfiguration {

    @Configuration
    @ConditionalOnProfile("production")
    @ConditionalOnClass(name = "io.micrometer.prometheus.PrometheusConfig")
    static class ProductionMonitoringConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public PrometheusMeterRegistry prometheusMeterRegistry() {
            return new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
        }
        
        @Bean
        @ConditionalOnMissingBean
        public TimedAspect timedAspect(MeterRegistry meterRegistry) {
            return new TimedAspect(meterRegistry);
        }
    }

    @Configuration
    @ConditionalOnProfile({"development", "test"})
    static class DevelopmentMonitoringConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public SimpleMeterRegistry simpleMeterRegistry() {
            return new SimpleMeterRegistry();
        }
        
        @Bean
        @ConditionalOnProperty(name = "app.monitoring.debug", havingValue = "true")
        public LoggingMeterRegistry loggingMeterRegistry() {
            return LoggingMeterRegistry.builder(LoggingRegistryConfig.DEFAULT)
                .loggingSink(System.out::println)
                .build();
        }
    }

    @Configuration
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    static class WebMonitoringConfiguration {
        
        @Bean
        @ConditionalOnMissingBean
        public WebMvcMetricsFilter webMvcMetricsFilter(MeterRegistry meterRegistry) {
            return new WebMvcMetricsFilter(meterRegistry, new DefaultWebMvcTagsProvider());
        }
    }
}

// Custom Conditional Classes
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnCloudPlatformCondition.class)
public @interface ConditionalOnCloudPlatform {
    CloudPlatform value();
    
    enum CloudPlatform {
        AWS, AZURE, GCP, HEROKU, KUBERNETES
    }
}

public class OnCloudPlatformCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnCloudPlatform.class.getName());
        
        if (attributes == null) {
            return false;
        }
        
        ConditionalOnCloudPlatform.CloudPlatform platform = 
            (ConditionalOnCloudPlatform.CloudPlatform) attributes.get("value");
        
        Environment environment = context.getEnvironment();
        
        switch (platform) {
            case AWS:
                return isAwsEnvironment(environment);
            case AZURE:
                return isAzureEnvironment(environment);
            case GCP:
                return isGcpEnvironment(environment);
            case HEROKU:
                return isHerokuEnvironment(environment);
            case KUBERNETES:
                return isKubernetesEnvironment(environment);
            default:
                return false;
        }
    }
    
    private boolean isAwsEnvironment(Environment environment) {
        return environment.getProperty("AWS_REGION") != null ||
               environment.getProperty("aws.region") != null ||
               System.getenv("AWS_EXECUTION_ENV") != null;
    }
    
    private boolean isAzureEnvironment(Environment environment) {
        return environment.getProperty("WEBSITE_SITE_NAME") != null ||
               environment.getProperty("azure.resourcegroup") != null;
    }
    
    private boolean isGcpEnvironment(Environment environment) {
        return environment.getProperty("GOOGLE_CLOUD_PROJECT") != null ||
               environment.getProperty("gcp.project.id") != null;
    }
    
    private boolean isHerokuEnvironment(Environment environment) {
        return environment.getProperty("DYNO") != null ||
               environment.getProperty("PORT") != null;
    }
    
    private boolean isKubernetesEnvironment(Environment environment) {
        return environment.getProperty("KUBERNETES_SERVICE_HOST") != null ||
               new File("/var/run/secrets/kubernetes.io/serviceaccount").exists();
    }
}

// Cloud-Specific Auto-Configuration
@Configuration
@ConditionalOnCloudPlatform(ConditionalOnCloudPlatform.CloudPlatform.AWS)
@EnableConfigurationProperties(AwsProperties.class)
public class AwsAutoConfiguration {
    
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = "aws.s3.enabled", havingValue = "true", matchIfMissing = true)
    public AmazonS3 amazonS3(AwsProperties properties) {
        return AmazonS3ClientBuilder.standard()
            .withRegion(properties.getRegion())
            .withCredentials(new DefaultAWSCredentialsProviderChain())
            .build();
    }
    
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(name = "aws.sns.enabled", havingValue = "true")
    public AmazonSNS amazonSNS(AwsProperties properties) {
        return AmazonSNSClientBuilder.standard()
            .withRegion(properties.getRegion())
            .withCredentials(new DefaultAWSCredentialsProviderChain())
            .build();
    }
    
    @Bean
    @ConditionalOnBean(AmazonS3.class)
    public S3StorageService s3StorageService(AmazonS3 amazonS3, AwsProperties properties) {
        return new S3StorageService(amazonS3, properties.getS3().getDefaultBucket());
    }
}

@Configuration
@ConditionalOnCloudPlatform(ConditionalOnCloudPlatform.CloudPlatform.KUBERNETES)
@EnableConfigurationProperties(KubernetesProperties.class)
public class KubernetesAutoConfiguration {
    
    @Bean
    @ConditionalOnMissingBean
    public KubernetesClient kubernetesClient() {
        return new DefaultKubernetesClient();
    }
    
    @Bean
    @ConditionalOnBean(KubernetesClient.class)
    @ConditionalOnProperty(name = "kubernetes.config-map.enabled", havingValue = "true")
    public ConfigMapPropertySource configMapPropertySource(
            KubernetesClient client, KubernetesProperties properties) {
        return new ConfigMapPropertySource(client, properties.getNamespace());
    }
    
    @Bean
    @ConditionalOnProperty(name = "kubernetes.health-check.enabled", havingValue = "true", matchIfMissing = true)
    public KubernetesHealthIndicator kubernetesHealthIndicator(KubernetesClient client) {
        return new KubernetesHealthIndicator(client);
    }
}

// Feature Flag Conditional Configuration
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnFeatureFlagCondition.class)
public @interface ConditionalOnFeatureFlag {
    String value();
    boolean defaultValue() default false;
    String[] profiles() default {};
}

public class OnFeatureFlagCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnFeatureFlag.class.getName());
        
        if (attributes == null) {
            return false;
        }
        
        String featureName = (String) attributes.get("value");
        boolean defaultValue = (Boolean) attributes.get("defaultValue");
        String[] profiles = (String[]) attributes.get("profiles");
        
        Environment environment = context.getEnvironment();
        
        // Check if specific profiles are required
        if (profiles.length > 0) {
            boolean profileMatches = Arrays.stream(profiles)
                .anyMatch(profile -> environment.acceptsProfiles(Profiles.of(profile)));
            if (!profileMatches) {
                return false;
            }
        }
        
        // Check feature flag
        String propertyName = "app.features." + featureName;
        return environment.getProperty(propertyName, Boolean.class, defaultValue);
    }
}

@Configuration
@ConditionalOnFeatureFlag(value = "advanced-analytics", profiles = {"production", "staging"})
@EnableConfigurationProperties(AnalyticsProperties.class)
public class AdvancedAnalyticsAutoConfiguration {
    
    @Bean
    @ConditionalOnMissingBean
    public AnalyticsEngine analyticsEngine(AnalyticsProperties properties) {
        return new AdvancedAnalyticsEngine(properties);
    }
    
    @Bean
    @ConditionalOnBean(AnalyticsEngine.class)
    @ConditionalOnProperty(name = "app.analytics.real-time.enabled", havingValue = "true")
    public RealTimeAnalyticsProcessor realTimeProcessor(AnalyticsEngine engine) {
        return new RealTimeAnalyticsProcessor(engine);
    }
}

// Resource Availability Conditional Configuration
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnResourceCondition.class)
public @interface ConditionalOnResource {
    String[] resources();
    boolean matchAll() default false;
}

public class OnResourceCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnResource.class.getName());
        
        if (attributes == null) {
            return false;
        }
        
        String[] resources = (String[]) attributes.get("resources");
        boolean matchAll = (Boolean) attributes.get("matchAll");
        
        ResourceLoader resourceLoader = context.getResourceLoader();
        
        if (matchAll) {
            return Arrays.stream(resources)
                .allMatch(resource -> resourceLoader.getResource(resource).exists());
        } else {
            return Arrays.stream(resources)
                .anyMatch(resource -> resourceLoader.getResource(resource).exists());
        }
    }
}

@Configuration
@ConditionalOnResource(resources = {
    "classpath:ssl/keystore.p12",
    "classpath:ssl/truststore.p12"
}, matchAll = true)
public class SslAutoConfiguration {
    
    @Bean
    @ConditionalOnMissingBean
    public SslContextBuilder sslContextBuilder() {
        return new SslContextBuilder()
            .keyStore("classpath:ssl/keystore.p12")
            .trustStore("classpath:ssl/truststore.p12");
    }
}

// Performance-Based Conditional Configuration
@Configuration
@ConditionalOnProperty(name = "app.performance.optimization.enabled", havingValue = "true")
public class PerformanceOptimizationAutoConfiguration {
    
    @Bean
    @ConditionalOnExpression("#{systemProperties['java.version'].startsWith('11') or systemProperties['java.version'].startsWith('17')}")
    public G1GCOptimizer g1GCOptimizer() {
        return new G1GCOptimizer();
    }
    
    @Bean
    @ConditionalOnExpression("#{T(java.lang.Runtime).getRuntime().availableProcessors() >= 4}")
    public ParallelProcessingService parallelProcessingService() {
        return new ParallelProcessingService();
    }
    
    @Bean
    @ConditionalOnExpression("#{T(java.lang.Runtime).getRuntime().maxMemory() >= 1073741824}") // 1GB
    public InMemoryCacheService largeMemoryCacheService() {
        return new InMemoryCacheService(CacheSize.LARGE);
    }
}
```

### Configuration Properties for Conditional Logic:

```properties
# Database configuration
app.database.type=mysql
app.database.url=jdbc:mysql://localhost:3306/myapp
app.database.username=user
app.database.password=pass

# Cache configuration
app.cache.type=redis
app.cache.redis.ttl=PT30M
app.cache.redis.cache-null-values=false

# Feature flags
app.features.advanced-analytics=true
app.features.real-time-processing=false

# Cloud configuration
aws.region=us-east-1
aws.s3.enabled=true
aws.s3.default-bucket=my-app-bucket

# Performance optimization
app.performance.optimization.enabled=true

# Monitoring
app.monitoring.enabled=true
app.monitoring.debug=false
```

### Follow-up Questions:
- How do you test conditional auto-configurations effectively?
- What are the performance implications of complex conditional logic?
- How do you handle conflicts between multiple conditional configurations?

---

## 3.5 Excluding Auto-Configuration

### Question:
**How do you exclude specific auto-configuration classes and what are the different methods available?**

**Difficulty Level:** 🟡 Intermediate

### Answer:

Spring Boot provides several ways to exclude auto-configuration classes when they're not needed or conflict with custom configurations. This gives you fine-grained control over which auto-configurations are applied.

### Code Example:

```java
// Method 1: Using @SpringBootApplication exclude parameter
@SpringBootApplication(exclude = {
    DataSourceAutoConfiguration.class,
    HibernateJpaAutoConfiguration.class,
    SecurityAutoConfiguration.class
})
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}

// Method 2: Using @EnableAutoConfiguration exclude parameter
@Configuration
@EnableAutoConfiguration(exclude = {
    RedisAutoConfiguration.class,
    CacheAutoConfiguration.class
})
@ComponentScan
public class CustomApplication {
    public static void main(String[] args) {
        SpringApplication.run(CustomApplication.class, args);
    }
}

// Method 3: Using excludeName for classes not on classpath
@SpringBootApplication(excludeName = {
    "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration",
    "org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration"
})
public class NoSecurityApplication {
    public static void main(String[] args) {
        SpringApplication.run(NoSecurityApplication.class, args);
    }
}

// Method 4: Programmatic exclusion using SpringApplicationBuilder
public class ProgrammaticExclusionApplication {
    public static void main(String[] args) {
        new SpringApplicationBuilder(ProgrammaticExclusionApplication.class)
            .properties("spring.autoconfigure.exclude=" +
                "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration," +
                "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration")
            .run(args);
    }
}

// Method 5: Conditional exclusion based on profiles
@Configuration
public class ProfileBasedExclusionConfig {
    
    @Bean
    @Profile("test")
    public static BeanFactoryPostProcessor excludeAutoConfigForTest() {
        return beanFactory -> {
            // Exclude auto-configurations for test profile
            String[] exclusions = {
                "org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration",
                "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"
            };
            
            for (String exclusion : exclusions) {
                if (beanFactory.containsBeanDefinition(exclusion)) {
                    beanFactory.removeBeanDefinition(exclusion);
                }
            }
        };
    }
}

// Custom Auto-Configuration with Exclusion Logic
@Configuration
@ConditionalOnProperty(name = "app.custom-database.enabled", havingValue = "true")
@AutoConfigureBefore(DataSourceAutoConfiguration.class)
public class CustomDatabaseAutoConfiguration {
    
    @Bean
    @Primary
    public DataSource customDataSource() {
        // Custom DataSource implementation
        return new CustomDataSource();
    }
    
    // This effectively excludes the default DataSource auto-configuration
    // by providing a @Primary bean before it's created
}

// Exclusion with Custom Conditions
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnExcludeAutoConfigurationCondition.class)
public @interface ConditionalOnExcludeAutoConfiguration {
    Class<?>[] exclude() default {};
    String[] excludeName() default {};
}

public class OnExcludeAutoConfigurationCondition implements Condition {
    
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(
            ConditionalOnExcludeAutoConfiguration.class.getName());
        
        if (attributes == null) {
            return true;
        }
        
        Class<?>[] excludeClasses = (Class<?>[]) attributes.get("exclude");
        String[] excludeNames = (String[]) attributes.get("excludeName");
        
        Environment environment = context.getEnvironment();
        String excludeProperty = environment.getProperty("spring.autoconfigure.exclude", "");
        
        // Check if any of the specified classes are in the exclusion list
        for (Class<?> excludeClass : excludeClasses) {
            if (excludeProperty.contains(excludeClass.getName())) {
                return false;
            }
        }
        
        for (String excludeName : excludeNames) {
            if (excludeProperty.contains(excludeName)) {
                return false;
            }
        }
        
        return true;
    }
}

// Smart Exclusion Configuration
@Configuration
@ConditionalOnExcludeAutoConfiguration(exclude = {DataSourceAutoConfiguration.class})
public class SmartDatabaseConfig {
    
    @Bean
    @ConditionalOnMissingBean
    public DataSource smartDataSource() {
        // Only create if DataSourceAutoConfiguration is excluded
        return new SmartDataSource();
    }
}

// Environment-Based Exclusion
@Configuration
public class EnvironmentBasedExclusionConfig {
    
    @Bean
    public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        PropertySourcesPlaceholderConfigurer configurer = new PropertySourcesPlaceholderConfigurer();
        
        // Add exclusions based on environment
        Properties properties = new Properties();
        String environment = System.getProperty("spring.profiles.active", "default");
        
        switch (environment) {
            case "test":
                properties.setProperty("spring.autoconfigure.exclude",
                    "org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration," +
                    "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration");
                break;
            case "development":
                properties.setProperty("spring.autoconfigure.exclude",
                    "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration");
                break;
            case "production":
                // No exclusions for production
                break;
        }
        
        configurer.setProperties(properties);
        return configurer;
    }
}

// Exclusion Reporting and Debugging
@Component
public class AutoConfigurationExclusionReporter {
    
    @EventListener
    public void handleApplicationReady(ApplicationReadyEvent event) {
        ConfigurableApplicationContext context = event.getApplicationContext();
        reportExclusions(context);
    }
    
    private void reportExclusions(ConfigurableApplicationContext context) {
        ConditionEvaluationReport report = ConditionEvaluationReport
            .get(context.getBeanFactory());
        
        Set<String> exclusions = report.getExclusions();
        
        if (!exclusions.isEmpty()) {
            System.out.println("=== AUTO-CONFIGURATION EXCLUSIONS ===");
            exclusions.forEach(exclusion -> 
                System.out.println("Excluded: " + exclusion));
        }
        
        // Report unconditional classes that were excluded
        Map<String, ConditionAndOutcomes> conditionAndOutcomes = 
            report.getConditionAndOutcomesBySource();
        
        System.out.println("\n=== EXCLUDED AUTO-CONFIGURATIONS ===");
        conditionAndOutcomes.entrySet().stream()
            .filter(entry -> !entry.getValue().isFullMatch())
            .forEach(entry -> {
                System.out.println("Not matched: " + entry.getKey());
                entry.getValue().forEach(outcome -> 
                    System.out.println("  Reason: " + outcome.getOutcome()));
            });
    }
}

// Custom Exclusion Annotation
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ExcludeAutoConfiguration {
    Class<?>[] value() default {};
    String[] names() default {};
}

@Component
public class AutoConfigurationExclusionProcessor implements BeanFactoryPostProcessor {
    
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) 
            throws BeansException {
        
        // Find all classes annotated with @ExcludeAutoConfiguration
        ClassPathScanningCandidateComponentProvider scanner = 
            new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(ExcludeAutoConfiguration.class));
        
        Set<BeanDefinition> candidates = scanner.findCandidateComponents("com.example");
        
        for (BeanDefinition candidate : candidates) {
            try {
                Class<?> clazz = Class.forName(candidate.getBeanClassName());
                ExcludeAutoConfiguration annotation = 
                    clazz.getAnnotation(ExcludeAutoConfiguration.class);
                
                if (annotation != null) {
                    processExclusions(beanFactory, annotation);
                }
            } catch (ClassNotFoundException e) {
                // Handle exception
            }
        }
    }
    
    private void processExclusions(ConfigurableListableBeanFactory beanFactory, 
                                 ExcludeAutoConfiguration annotation) {
        // Process exclusions
        for (Class<?> excludeClass : annotation.value()) {
            String beanName = excludeClass.getName();
            if (beanFactory.containsBeanDefinition(beanName)) {
                beanFactory.removeBeanDefinition(beanName);
            }
        }
        
        for (String excludeName : annotation.names()) {
            if (beanFactory.containsBeanDefinition(excludeName)) {
                beanFactory.removeBeanDefinition(excludeName);
            }
        }
    }
}

// Selective Auto-Configuration Enabler
@Configuration
public class SelectiveAutoConfigurationConfig {
    
    @Bean
    @ConditionalOnProperty(name = "app.autoconfigure.selective.enabled", havingValue = "true")
    public static BeanDefinitionRegistryPostProcessor selectiveAutoConfigurationProcessor() {
        return new BeanDefinitionRegistryPostProcessor() {
            @Override
            public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry) 
                    throws BeansException {
                // Only enable specific auto-configurations
                String[] allowedConfigurations = {
                    "org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration",
                    "org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration",
                    "org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration"
                };
                
                // Remove all other auto-configuration beans
                String[] beanNames = registry.getBeanDefinitionNames();
                for (String beanName : beanNames) {
                    if (beanName.contains("AutoConfiguration") && 
                        !Arrays.asList(allowedConfigurations).contains(beanName)) {
                        registry.removeBeanDefinition(beanName);
                    }
                }
            }
            
            @Override
            public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) 
                    throws BeansException {
                // Additional processing if needed
            }
        };
    }
}
```

### Properties-Based Exclusion:

```properties
# application.properties

# Method 6: Using properties file
spring.autoconfigure.exclude=\
  org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,\
  org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,\
  org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration

# Conditional exclusions based on profiles
spring.profiles.active=development

# Development profile exclusions
---
spring.config.activate.on-profile=development
spring.autoconfigure.exclude=\
  org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration,\
  org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration

# Test profile exclusions  
---
spring.config.activate.on-profile=test
spring.autoconfigure.exclude=\
  org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration,\
  org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,\
  org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration

# Production profile - no exclusions
---
spring.config.activate.on-profile=production
# All auto-configurations enabled for production
```

### YAML Configuration:

```yaml
# application.yml
spring:
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
      - org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration
      - org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration

---
# Development profile
spring:
  config:
    activate:
      on-profile: development
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
      - org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration

---
# Test profile
spring:
  config:
    activate:
      on-profile: test
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration
      - org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration
      - org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
```

### Exclusion Methods Summary:

| Method | Use Case | Pros | Cons |
|--------|----------|------|------|
| `@SpringBootApplication(exclude)` | Simple, compile-time exclusions | Type-safe, IDE support | Static, requires class on classpath |
| `excludeName` | Classes not on classpath | Works with missing classes | String-based, no IDE support |
| Properties file | Environment-specific exclusions | Flexible, profile-based | Runtime configuration |
| Programmatic | Dynamic exclusions | Full control | More complex |
| Conditional | Smart exclusions | Context-aware | Requires custom logic |

### Follow-up Questions:
- How do you debug issues caused by auto-configuration exclusions?
- What happens when you exclude a dependency that other auto-configurations need?
- How do you create a minimal Spring Boot application with most auto-configurations excluded?

---

*This completes additional sections of Chapter 3. The chapter continues with auto-configuration reports, custom starters development, and configuration metadata best practices.*