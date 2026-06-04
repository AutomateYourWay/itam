# AGENT.md — Spring Boot Repository Guidelines

Defines the architectural rules, coding standards, and conventions for this codebase. All contributors and AI agents must follow these guidelines.

---

## Table of Contents

1. [Project Structure](#project-structure)
2. [Layered Architecture](#layered-architecture)
3. [Naming Conventions](#naming-conventions)
4. [Code Style](#code-style)
5. [DRY Principle & Code Reuse](#dry-principle--code-reuse)
6. [API Design](#api-design)
7. [DTOs & Validation](#dtos--validation)
8. [Service Layer](#service-layer)
9. [Repository Layer](#repository-layer)
10. [Exception Handling](#exception-handling)
11. [Security](#security)
12. [Configuration & Environment](#configuration--environment)
13. [Logging](#logging)
14. [Testing](#testing)
15. [Database & Migrations](#database--migrations)
16. [Code Comments](#code-comments)
17. [Dependency Management](#dependency-management)
18. [Checklist Before Committing](#checklist-before-committing)

---

## Project Structure

Feature-based packages — group by domain, not by layer.

```
src/
└── main/
    ├── java/com/example/app/
    │   ├── config/              # Security, beans, CORS, OpenAPI config
    │   ├── common/              # Shared utilities, base classes, constants, enums
    │   │   ├── exception/       # Custom exceptions and global error handler
    │   │   ├── response/        # Standardized API response wrapper
    │   │   └── util/            # Generic utility/helper classes
    │   ├── user/                # Example feature module
    │   │   ├── UserController.java
    │   │   ├── UserService.java
    │   │   ├── UserServiceImpl.java
    │   │   ├── UserRepository.java
    │   │   ├── User.java        # JPA Entity
    │   │   ├── UserDto.java     # Request/Response DTOs
    │   │   └── UserMapper.java  # MapStruct mapper
    │   └── product/             # Another feature module (same structure)
    └── resources/
        ├── application.yml
        ├── application-dev.yml
        ├── application-prod.yml
        └── db/migration/        # Flyway migration scripts
```

- Each feature is self-contained. Cross-feature access only through well-defined interfaces.
- Cross-cutting concerns (security, error handling, logging) live in `common/` or `config/`.
- Never place business logic in controllers or entities.

---

## Layered Architecture

```
Controller → Service Interface → Service Impl → Repository → Entity
```

- **Controllers** — HTTP only: parse requests, delegate to service, return responses.
- **Services** — all business logic. Program to the interface, never the implementation.
- **Repositories** — data access only. No business logic beyond filtering/sorting.
- **Entities** — plain JPA-mapped POJOs. No business logic, no HTTP annotations.

---

## Naming Conventions

| Artifact | Convention | Example |
|---|---|---|
| Class | PascalCase | `OrderService` |
| Method / Variable | camelCase | `findActiveOrders()`, `totalAmount` |
| Constant | UPPER_SNAKE_CASE | `MAX_RETRY_COUNT` |
| Package | lowercase | `com.example.app.order` |
| REST endpoints | kebab-case | `/api/v1/order-items` |
| DB tables / columns | snake_case | `order_items`, `created_at` |
| DTOs | `*Request` / `*Response` | `CreateOrderRequest`, `OrderResponse` |
| Exceptions | `*Exception` | `ResourceNotFoundException` |
| Mappers | `*Mapper` | `OrderMapper` |

---

## Code Style

### Formatting
- **Indentation**: 4 spaces. No tabs.
- **Line length**: 120 characters maximum.
- **Encoding**: UTF-8.
- **IDE**: IntelliJ IDEA default Java code style.
- Separate logical blocks with blank lines.

### Language Rules
- No `var` — always use explicit types.
- All method parameters must be `final`.
- Declare local variables as `final` wherever possible.
- No magic numbers or strings — use named constants.
- No `throws` on method signatures — use unchecked exceptions only.
- Always add `@Override` when overriding methods.
- Prefer direct null checks (`x == null`) over `Objects.isNull(x)` for one or two variables.
- Wrap complex multi-condition checks into a descriptively named `boolean` variable.

### Control Flow
- Prefer early returns to reduce nesting.
- Avoid `else` when the `if` block already returns or throws.

```java
// Good — early return, no else
if (user == null) {
    throw new ResourceNotFoundException("User", id);
}

return userMapper.toResponse(user);

// Bad — unnecessary else
if (user != null) {
    return userMapper.toResponse(user);
} else {
    throw new ResourceNotFoundException("User", id);
}
```

### Immutability
- Prefer immutable objects. Never mutate objects inside `forEach` or Stream `forEach()`.
- Use Stream transformations (`map`, `filter`, `collect`) instead of mutation side effects.

```java
// Good — transform, don't mutate
final List<UserResponse> responses = users.stream()
        .map(userMapper::toResponse)
        .toList();

// Bad — mutating a list inside forEach
final List<UserResponse> responses = new ArrayList<>();
users.forEach(user -> responses.add(userMapper.toResponse(user))); // avoid
```

### Null & Empty Checks
- Always check for null or empty before operating on collections or strings.

```java
if (name == null || name.isBlank()) {
    throw new IllegalArgumentException("Name must not be blank");
}

if (items == null || items.isEmpty()) {
    return Collections.emptyList();
}
```

### Lombok Usage
- `@RequiredArgsConstructor` for constructor injection — never `@Autowired`.
- `@Slf4j` for logging — never instantiate a logger manually.
- `@Getter` / `@Setter` for granular field access — never `@Data`.
- `@Builder(setterPrefix = "with")` for complex object construction.

```java
@Getter
@Builder(setterPrefix = "with")
public class OrderSummary {

    private final UUID orderId;
    private final BigDecimal totalAmount;
    private final OrderStatus status;
}

// Usage
final OrderSummary summary = OrderSummary.builder()
        .withOrderId(UUID.randomUUID())
        .withTotalAmount(new BigDecimal("99.99"))
        .withStatus(OrderStatus.PENDING)
        .build();
```

---

## DRY Principle & Code Reuse

Never duplicate logic. Every rule or behaviour must have a single source of truth.

### Base Entity

```java
// Provides audit fields for all entities. Spring Data populates these automatically.
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class BaseEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;
}
```

### Standardized API Response

Never return raw objects from a controller. All endpoints use this wrapper:

```java
// Generic envelope for all API responses — ensures a consistent shape for clients.
@Getter
public class ApiResponse<T> {

    private static final String STATUS_OK = "OK";

    private final boolean success;
    private final String message;
    private final T data;
    private final Instant timestamp = Instant.now();

    private ApiResponse(final boolean success, final String message, final T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    /** Wraps a successful payload. Use for all 2xx responses. */
    public static <T> ApiResponse<T> success(final T data) {
        return new ApiResponse<>(true, STATUS_OK, data);
    }

    /** Wraps an error message. Used exclusively by GlobalExceptionHandler. */
    public static <T> ApiResponse<T> error(final String message) {
        return new ApiResponse<>(false, message, null);
    }
}
```

### Reusable Pagination Helper

```java
// Centralizes PageRequest construction to prevent scattered, inconsistent pagination logic.
public final class PageUtil {

    private static final int MAX_PAGE_SIZE = 100;

    private PageUtil() { /* Utility class — not instantiable */ }

    /**
     * Builds a PageRequest, capping size at MAX_PAGE_SIZE to prevent unbounded queries.
     *
     * @param page      zero-based page index
     * @param size      requested page size (clamped to MAX_PAGE_SIZE)
     * @param sortBy    field name to sort by
     * @param direction ASC or DESC
     */
    public static PageRequest of(final int page, final int size, final String sortBy,
                                 final Sort.Direction direction) {
        final int safeSize = Math.min(size, MAX_PAGE_SIZE);
        return PageRequest.of(page, safeSize, Sort.by(direction, sortBy));
    }
}
```

---

## API Design

- All routes versioned: `/api/v1/...`
- Plural resource nouns: `/users`, `/orders` — not `/getUser`, `/createOrder`
- HTTP verbs: `GET` read · `POST` create · `PUT` full update · `PATCH` partial · `DELETE` remove
- Status codes: `201 Created` for POST, `204 No Content` for DELETE, `404` for missing resources
- Prefer UUIDs or slugs in paths over sequential integer IDs

```java
// Handles HTTP concerns only for /users. All logic is delegated to UserService.
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Validated
@Slf4j
public class UserController {

    private final UserService userService;

    /** Returns a paginated list of users, sorted by createdAt descending. */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getUsers(
            @RequestParam(defaultValue = "0") final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return ResponseEntity.ok(ApiResponse.success(userService.findAll(page, size)));
    }

    /**
     * Creates a new user. Returns 201 with the created resource.
     * Input constraints are defined on CreateUserRequest — not repeated here.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody final CreateUserRequest request) {
        final UserResponse created = userService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(created));
    }
}
```

---

## DTOs & Validation

- **Never expose JPA entities** in API responses.
- Use separate `*Request` / `*Response` records per operation.
- Bean Validation annotations on request DTOs are the single source of input rules — never duplicate them in service code.
- Never include sensitive fields (passwords, tokens) in response DTOs.
- Use **MapStruct** for all entity ↔ DTO mapping. No manual mapping code.

```java
/** Input for creating a new user. Validation rules are defined once here. */
public record CreateUserRequest(

    @NotBlank(message = "First name is required") @Size(max = 50)
    String firstName,

    @NotBlank(message = "Last name is required")
    String lastName,

    @Email @NotBlank(message = "Email is required")
    String email,

    @NotBlank @Size(min = 8, message = "Password must be at least 8 characters")
    String password
) {}

/** Public-facing user data. Never add password or token fields here. */
public record UserResponse(UUID id, String firstName, String lastName, String email, Instant createdAt) {}
```

```java
// MapStruct generates the implementation at compile time — zero boilerplate, zero reflection.
@Mapper(componentModel = "spring")
public interface UserMapper {

    /** Maps entity to its public response DTO. */
    UserResponse toResponse(User user);

    /**
     * Maps a creation request to a new User entity.
     * Password is ignored — encoding is handled in the service layer.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    User toEntity(CreateUserRequest request);
}
```

---

## Service Layer

- Business logic lives here exclusively.
- Define a service interface; implement in `*ServiceImpl`.
- `@Transactional(readOnly = true)` on all read methods.
- Never call a `@Transactional` method of another service — use repositories or domain events.

```java
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private static final String ENTITY_NAME = "User";

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> findAll(final int page, final int size) {
        return userRepository
                .findAll(PageUtil.of(page, size, "createdAt", Sort.Direction.DESC))
                .map(userMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse findById(final UUID id) {
        // orElseThrow enforces the not-found contract — never return null from a service method
        return userRepository.findById(id)
                .map(userMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ENTITY_NAME, id));
    }

    @Override
    public UserResponse create(final CreateUserRequest request) {
        final boolean emailTaken = userRepository.existsByEmail(request.email());

        if (emailTaken) {
            throw new ConflictException("Email already in use: " + request.email());
        }

        final User user = userMapper.toEntity(request);
        // Password encoding belongs in the service — never in the controller or entity
        user.setPassword(passwordEncoder.encode(request.password()));

        final User saved = userRepository.save(user);
        log.info("Created user id={}", saved.getId());
        return userMapper.toResponse(saved);
    }
}
```

---

## Repository Layer

- Extend `JpaRepository<Entity, ID>`.
- Follow Spring Data naming: `findBy*`, `existsBy*`, `deleteBy*`.
- Use `@Query` with JPQL for complex queries; native SQL only when JPQL cannot express it.
- Use `@EntityGraph` to avoid N+1 queries when loading associations.

```java
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    /** Used before creation to prevent duplicate accounts. */
    boolean existsByEmail(String email);

    /** Login lookup. Optional forces null-safety at the call site. */
    Optional<User> findByEmail(String email);

    /**
     * Loads user with roles in a single query, preventing the N+1 problem
     * when role data is needed alongside user data.
     */
    @EntityGraph(attributePaths = {"roles"})
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdWithRoles(@Param("id") UUID id);
}
```

---

## Exception Handling

All exceptions are handled in one place. Never catch-and-swallow in controllers or services.

```java
/** Thrown when a requested entity does not exist. Maps to HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(final String resource, final Object id) {
        super(String.format("%s not found with id: %s", resource, id));
    }
}
```

```java
// Single source of truth for all error responses.
// Register every new exception type here — never scatter error formatting elsewhere.
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(final ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(
            final MethodArgumentNotValidException ex) {
        // Collect field-level messages so clients can display per-field feedback
        final Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage));
        return ResponseEntity.badRequest().body(ApiResponse.error("Validation failed"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(final Exception ex) {
        // Log full trace internally — never expose stack details to the client
        log.error("Unhandled exception", ex);
        return ResponseEntity.internalServerError().body(ApiResponse.error("An unexpected error occurred"));
    }
}
```

---

## Security

- Stateless REST API — Spring Security with JWT. No HTTP sessions.
- All secrets via environment variables or a secrets manager — never in committed config files.
- Hash passwords with **BCrypt strength 12**. Never MD5, SHA-1, or plain text.
- Apply `@PreAuthorize` in service methods for fine-grained access control.
- CORS restricted to known origins — never `*` in production.
- Rate-limit authentication endpoints against brute-force.

```java
// All security rules defined here. Never scatter request matchers across multiple config classes.
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // Stateless — no HTTP session is ever created or used
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/**", "/actuator/health").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /** BCrypt strength 12 — strong without being unreasonably slow. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
```

---

## Configuration & Environment

- Use `application.yml`. Environment-specific overrides in `application-{profile}.yml`.
- Bind related config to `@ConfigurationProperties` records — use `@Value` only for single scalars.
- Never hardcode URLs, credentials, timeouts, or feature flags.
- For local development, keep secrets in an untracked `.env` file and run the backend with:

```bash
set -a; source .env; set +a; ./mvnw spring-boot:run
```

```yaml
# application.yml — no secrets committed here
app:
  jwt:
    secret: ${JWT_SECRET}
    expiration-ms: 86400000             # 24 hours
  cors:
    allowed-origins: ${ALLOWED_ORIGINS:http://localhost:3000}

spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    open-in-view: false                 # Disable OSIV — prevent lazy-load issues outside transactions
    hibernate:
      ddl-auto: validate                # Never use create/update in production; use Flyway
```

```java
// Typed, validated config binding. Autocomplete-friendly and validated at startup.
@ConfigurationProperties(prefix = "app")
@Validated
public record AppProperties(@Valid JwtProperties jwt, @Valid CorsProperties cors) {

    public record JwtProperties(@NotBlank String secret, @Positive long expirationMs) {}

    public record CorsProperties(@NotEmpty List<String> allowedOrigins) {}
}
```

---

## Logging

- Use `@Slf4j` (Lombok) — never instantiate a logger manually or use `System.out.println`.
- Levels: `DEBUG` dev detail · `INFO` significant events · `WARN` recoverable issues · `ERROR` failures.
- Use parameterised statements — never string concatenation.
- Never log passwords, tokens, PII, or full request bodies.

```java
// Good — structured, parameterised, no PII
log.info("User created id={}", userId);
log.warn("Rate limit exceeded ip={} endpoint={}", ip, endpoint);
log.error("Payment failed orderId={}", orderId, exception);

// Bad
System.out.println("User: " + user);
log.info("Password: " + password);
```

---

## Testing

- 80%+ coverage on the service layer.
- Test packages mirror main: `src/test/java/com/example/app/user/UserServiceTest.java`.
- **Unit tests** — JUnit 5 + Mockito, no Spring context loaded.
- **Integration tests** — `@SpringBootTest` + `@Testcontainers` (PostgreSQL).
- **Controller tests** — `@WebMvcTest`, mock the service layer.
- Test naming: `methodName_stateUnderTest_expectedBehavior()`.

```java
// Dependencies are mocked — no Spring context, fast feedback.
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private UserServiceImpl userService;

    @Test
    void create_whenEmailAlreadyExists_throwsConflictException() {
        final CreateUserRequest request =
                new CreateUserRequest("Jane", "Doe", "jane@example.com", "password123");
        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        assertThrows(ConflictException.class, () -> userService.create(request));
        // Service must not persist anything when the email is already taken
        verify(userRepository, never()).save(any());
    }
}
```

---

## Database & Migrations

- Use **Flyway** — DDL never managed by Hibernate (`ddl-auto: validate`).
- Naming: `V{version}__{description}.sql` — e.g., `V1__create_users_table.sql`.
- Migrations are additive. Never edit a committed script — add a new one.
- Index every foreign key and every column used in `WHERE`, `ORDER BY`, or `JOIN`.

```sql
-- V1__create_users_table.sql
-- UUID primary key avoids sequential ID enumeration.
CREATE TABLE users (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name  VARCHAR(50)  NOT NULL,
    last_name   VARCHAR(50)  NOT NULL,
    email       VARCHAR(255) NOT NULL,
    password    VARCHAR(255) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ,
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE INDEX idx_users_email ON users (email);
```

---

## Code Comments

- **Class Javadoc** — describe responsibility, not implementation.
- **Method Javadoc** — `@param`, `@return`, `@throws` on all public methods.
- **Inline comments** — explain *why*, not *what*. Omit when code is self-evident.
- No commented-out code — use version control as history.
- No `// TODO` without a linked ticket.

---

## Dependency Management

Versions managed by Spring Boot BOM. Only add a library if Spring or the JDK cannot do the job.

| Task | Library |
|---|---|
| Object mapping | MapStruct |
| Boilerplate reduction | Lombok |
| DB migrations | Flyway |
| API documentation | SpringDoc OpenAPI |
| Testing | JUnit 5 · Mockito · Testcontainers |
| HTTP client | Spring WebClient |
| Caching | Spring Cache + Caffeine / Redis |

Audit regularly: `mvn dependency:tree`. Monitor CVEs via Dependabot or Snyk.

---

## Checklist Before Committing

- [ ] No business logic in controllers or entities
- [ ] No JPA entities returned from controllers — DTOs only
- [ ] All inputs validated via Bean Validation on the DTO — not duplicated in service code
- [ ] No hardcoded secrets, URLs, or magic numbers
- [ ] New exception types registered in `GlobalExceptionHandler`
- [ ] No duplicated logic — shared code extracted to `common/`
- [ ] All method parameters are `final`; `final` on local variables where possible
- [ ] No `var` — explicit types throughout
- [ ] Early returns used; no unnecessary `else` blocks
- [ ] No mutations inside `forEach` / Stream `forEach()`
- [ ] Null/empty checks in place before operating on collections or strings
- [ ] `@Slf4j` used for logging — no `System.out.println` or manual logger instantiation
- [ ] `@Getter`/`@Setter` used instead of `@Data`; `@Builder(setterPrefix = "with")` for builders
- [ ] All public methods have Javadoc
- [ ] Unit tests added for new service logic
- [ ] `@Transactional(readOnly = true)` on all read-only service methods
- [ ] `open-in-view: false` remains in `application.yml`
- [ ] No committed migration scripts edited — new script added instead
- [ ] `mvn verify` passes locally
