# B2B-VISTA Backend Architecture

## Overview

Spring Boot 4.1 / Java 21 backend following **Clean Architecture** principles with a three-layer separation: Domain, Application, and Infrastructure.

```mermaid
graph TB
    subgraph Presentation
        catalogue_api["catalogue.api<br/>(controllers)"]
        me_api["me.api"]
        onboarding_api["onboarding.api"]
    end

    subgraph Application
        ports_out["application.port.out<br/>(output ports)"]
        usecases["application.*<br/>(use cases)"]
    end

    subgraph Domain
        models["domain.model<br/>(records)"]
        enums["domain.model.enums"]
    end

    subgraph Infrastructure
        persistence["infrastructure.persistence<br/>(adapters, repos, entities, mappers)"]
        cloudinary["infrastructure.cloudinary"]
        security["infrastructure.security"]
        config["infrastructure.config"]
    end

    catalogue_api --> ports_out
    catalogue_api --> usecases
    me_api --> usecases
    onboarding_api --> usecases
    usecases --> ports_out
    usecases --> models
    ports_out --> models
    persistence --> ports_out
    persistence --> models
    cloudinary -.->|implements| ports_out
```

## Layer Responsibilities

### Domain (`domain.model`, `domain.model.enums`)

Immutable Java `record` types representing core business concepts. Zero framework dependencies (no Spring, JPA, Hibernate). Shared across all modules.

Key models: `Category`, `Product`, `ProductLocalization`, `Organization`, `User`, `Onboarding`.

### Application (`application.*`, `application.port.out`)

- **Use cases**: Annotated `@Service` + `@Transactional`. Coordinate domain logic through output ports.
- **Output ports** (`application.port.out`): Interfaces that the application defines and infrastructure implements. Domain types only (no persistence entities).

Existing ports:
| Port | Purpose |
|---|---|
| `CategoryRepositoryPort` | Category persistence |
| `ProductRepositoryPort` | Product persistence |
| `ProductImageStoragePort` | Provider-neutral image storage |

### Infrastructure (`infrastructure.*`)

- **Persistence adapters**: Implement repository ports, translate between domain models and JPA entities.
- **JPA entities**: `@Entity` classes in `infrastructure.persistence.entity`. Use `*Entity` (newer catalogue) or `*JpaEntity` (older modules).
- **Spring Data repos**: Extend `JpaRepository` in `infrastructure.persistence.repository`.
- **Mappers**: `@Component` classes converting between domain records and entities. Take FK entity references as parameters.
- **External integrations**: Cloudinary (images), Clerk (auth), security config.

### Presentation / API

Feature-based top-level packages (not under a `presentation/` directory):
- `catalogue.api` — catalogue endpoints
- `me.api` — user profile endpoints
- `onboarding.api` — onboarding endpoints

## Dependency Rule

Dependencies flow inward only:

```
Presentation → Application → Domain
Infrastructure → Application → Domain
```

- Domain never depends on Application or Infrastructure.
- Application ports never depend on Infrastructure implementations.
- Infrastructure implements Application ports.

## Naming Conventions

| Layer | Convention |
|---|---|
| Domain models | `Category`, `Product` (Java records) |
| JPA entities | `CategoryEntity` (newer), `OrganizationJpaEntity` (older) |
| Repositories | `CategoryRepository` (Spring Data) |
| Repository ports | `CategoryRepositoryPort` (application port interface) |
| Persistence adapters | `CategoryPersistenceAdapter` (implements port) |
| Mappers | `CategoryMapper` (`@Component`) |
| Use cases | `CompleteOnboardingUseCase` (`@Service`) |

## Soft Delete

All major entities use `@SQLDelete` + `@SQLRestriction("is_deleted = false")` for logical deletion.

## Tenant Isolation

### Tenant Rule

Every Product repository port operation is restricted to the organization stored in `TenantContext`. A user from organization X can never access a Product owned by organization Y, including access by direct Product ID.

### Resolution Chain

```
Clerk JWT (Bearer token)
  → TenantFilter extracts JWT subject (clerkUserId) from Spring Security context
  → internal User lookup by clerkUserId (UserJpaRepository)
  → validates User active and not deleted
  → resolves internal Organization from User relation
  → validates Organization active and not deleted
  → uses persisted organization ID, type, and role (NOT JWT public_metadata)
  → populates TenantContext (ThreadLocal<TenantData> — request-scoped)
  → ProductPersistenceAdapter reads TenantContext on every operation
  → tenant-filtered Spring Data queries (findByIdAndOrganizationId, existsBySlugAndOrganizationId)
```

JWT `public_metadata`, organization type, or role claims are **never** the sole authorization source. All identity data comes from the persisted `User` and `Organization` records.

Key files:
- `infrastructure/security/TenantContext.java` — ThreadLocal holder
- `infrastructure/security/TenantData.java` — immutable record (organizationId, organizationType, role)
- `infrastructure/security/TenantFilter.java` — resolves tenant from persisted User/Organization, populates/clears context. Runs at default servlet filter order (after Spring Security), so SecurityContext is populated before tenant resolution.
- `infrastructure/persistence/adapter/ProductPersistenceAdapter.java` — enforces tenant filtering on all operations

### SUPERADMIN Bypass

- **Trusted role source**: `UserRole.SUPERADMIN` from `TenantData.role()`, originating from the persisted `UserJpaEntity.getRole()` — never from JWT claims
- **Implementation location**: `ProductPersistenceAdapter` checks `tenant.role() == UserRole.SUPERADMIN` before every operation
- **Permitted operations**: All Product reads, writes, and child-resource operations bypass organization filtering
- **Security**: Normal users cannot activate bypass — `TenantData` is immutable and populated only by the `TenantFilter` from persisted User and Organization data. JWT `public_metadata` claims (including role) are ignored. No request parameter or client header can override it.

### Organization Type Authorization

Endpoints can require a specific `OrganizationType` (SUPPLIER or ESTABLISHMENT) using the `@RequireOrganizationType` annotation. This is enforced at the MVC interceptor layer via `TenantInterceptor`.

**How it works:**
1. `@RequireOrganizationType(OrganizationType.SUPPLIER)` placed on a controller class or method
2. `TenantInterceptor` (registered in `WebMvcConfig` for `/api/**`) checks the annotation
3. Reads `TenantContext.getTenantData().organizationType()` (populated by `TenantFilter` from persisted DB records)
4. If the organization type does not match → HTTP 403 Forbidden
5. If `TenantContext` is missing (unauthenticated or user not found) → HTTP 401 Unauthorized
6. No bypass for SUPERADMIN — org-type check is strict regardless of role

**Key files:**
- `infrastructure/security/RequireOrganizationType.java` — annotation (supports TYPE and METHOD targets, accepts array of `OrganizationType`)
- `infrastructure/security/TenantInterceptor.java` — `HandlerInterceptor` that enforces the annotation
- `infrastructure/config/WebMvcConfig.java` — registers the interceptor for `/api/**`

**Example — Supplier-only endpoints:**
```java
@RestController
@RequestMapping("/api/v1/supplier/products")
@RequireOrganizationType(OrganizationType.SUPPLIER)
public class SupplierProductController { ... }
```

Authorization flow: `TenantFilter` → `TenantContext` → `TenantInterceptor` → `SupplierProductController`. ESTABLISHMENT users receive 403; unauthenticated users receive 401.

### Global Categories

Category is global and is **not** tenant-filtered. Two Products from different organizations can reference the same global Category. Category queries (`CategoryRepositoryPort`, `CategoryPersistenceAdapter`, `CategoryRepository`) apply no tenant restrictions.

### Child-Resource Isolation

`ProductLocalization` and `ProductCategory` inherit tenant isolation through their parent Product:
- Reads/writes first verify the owning Product is accessible to the current tenant via `findByIdAndOrganizationId`
- Deletes check the parent Product's `organization_id` before proceeding
- A tenant cannot read, create, update, or delete child records belonging to another tenant's Product

### Implementation Strategy

**Persistence adapter enforcement** — every method in `ProductPersistenceAdapter`:
1. Reads `TenantContext.getTenantData()`
2. Returns empty/list of zero/throws if no tenant context
3. For SUPERADMIN: bypasses all organization filtering
4. For normal users: delegates to tenant-aware Spring Data methods (`findByIdAndOrganizationId`, `existsBySlugAndOrganizationId`)

Trade-offs:
- Explicit and testable — no hidden AOP, no Hibernate global filters
- Slightly more verbose than JPA Specifications
- SUPERADMIN role for cross-org access may need expansion when multi-org administration is implemented
- `TenantContext` is infrastructure-level; the adapter directly references it (acceptable since adapter is also infrastructure)

### Product CRUD Sequence Diagram

The following diagram shows the complete request lifecycle for a supplier Product read operation through the tenant-isolated stack.

```mermaid
sequenceDiagram
    actor Client
    participant Security as Spring Security<br/>(FilterChainProxy)
    participant TenantFilter as TenantFilter
    participant UserRepo as UserJpaRepository
    participant OrgRepo as OrganizationJpaRepository
    participant TenantCtx as TenantContext<br/>(ThreadLocal)
    participant Guard as TenantInterceptor<br/>(@RequireOrganizationType)
    participant Ctrl as SupplierProductController
    participant Port as ProductRepositoryPort
    participant Adapter as ProductPersistenceAdapter
    participant JpaRepo as ProductRepository<br/>(Spring Data)
    participant DB as PostgreSQL

    Client->>Security: GET /api/v1/supplier/products<br/>Authorization: Bearer <JWT>

    alt Missing or invalid JWT
        Security-->>Client: 401 Unauthorized
    else Valid JWT
        Security->>Security: Validate signature, issuer, expiry
        Security->>Security: Set SecurityContext with Jwt principal

        Security->>TenantFilter: filterChain.doFilter()
        TenantFilter->>UserRepo: findByClerkUserId(jwt.subject)

        alt User not found or inactive
            TenantFilter->>TenantFilter: Skip tenant resolution
        else User found and active
            TenantFilter->>OrgRepo: user.getOrganization()
            Note over TenantFilter,OrgRepo: Validates Organization exists, is ACTIVE, not deleted
            TenantFilter->>TenantCtx: setTenantData(organizationId,<br/>organizationType, role)
        end

        TenantFilter->>Guard: preHandle(request, response, handler)

        alt TenantContext is null
            Guard-->>Client: 401 "Missing tenant context metadata"
            Note over TenantFilter: TenantContext.clear() in finally
        else Organization type does not match @RequireOrganizationType
            Guard-->>Client: 403 "Access denied for this organization type"
            Note over TenantFilter: TenantContext.clear() in finally
        else Authorized
            Guard->>Ctrl: Continue to controller

            Ctrl->>Ctrl: TenantContext.getTenantData()
            Ctrl->>Port: findByOrganizationId(tenant.organizationId())

            Port->>Adapter: Delegate to infrastructure
            Adapter->>Adapter: Read TenantContext.getTenantData()

            alt TenantContext is null
                Adapter-->>Ctrl: Empty list
            else SUPERADMIN role
                Adapter->>JpaRepo: findByOrganizationId(orgId)<br/>(no tenant filter)
            else Normal user
                Adapter->>JpaRepo: findByOrganizationId(orgId)<br/>(tenant-scoped)
            end

            JpaRepo->>DB: SELECT ... WHERE organization_id = ?<br/>AND is_deleted = false
            DB-->>JpaRepo: ResultSet
            JpaRepo-->>Adapter: List of ProductEntity
            Adapter->>Adapter: Map to domain via ProductMapper
            Adapter-->>Port: List of Product domain records
            Port-->>Ctrl: Response data
            Ctrl-->>Client: 200 OK + JSON
        end

        Note over TenantFilter: TenantContext.clear() in finally block<br/>(guaranteed cleanup on all paths)
    end
```

**Key observations from the actual implementation:**

- `TenantFilter` runs after Spring Security (no explicit `@Order`), so `SecurityContext` is populated before tenant resolution.
- `TenantContext.clear()` is in a `finally` block, guaranteeing cleanup even on exception paths.
- `TenantInterceptor` checks `@RequireOrganizationType` at the MVC layer, separate from persistence-level tenant filtering.
- `ProductPersistenceAdapter` reads `TenantContext` on every operation and applies SUPERADMIN bypass if applicable.
- The current `SupplierProductController` has only GET endpoints (list and get-by-ID). Full CRUD support exists in `ProductPersistenceAdapter` but controller endpoints for create/update/delete are not yet implemented.

### Product CRUD Tenant Rules

#### Create

- The `ProductPersistenceAdapter.save()` method resolves the organization from `TenantContext`, ignoring any organization ID provided in the `Product` domain object (except for SUPERADMIN).
- For normal users, the organization ID is forced to `tenant.organizationId()`. Client-provided organization IDs are overridden.
- On create (`product.id() == null`), the adapter looks up the `OrganizationJpaEntity` and assigns it to the new `ProductEntity`.
- The `ProductEntity.@PrePersist` callback defaults `publicationStatus` to `DRAFT`, `currency` to `MAD`, and `active` to `true`.
- ESTABLISHMENT organizations cannot reach supplier endpoints because `SupplierProductController` is annotated with `@RequireOrganizationType(OrganizationType.SUPPLIER)`.

#### Read

- `findById(UUID id)` — tenant-scoped: `WHERE id = ? AND organization_id = ? AND is_deleted = false`. Cross-tenant direct lookup returns empty (`Optional.empty()`).
- `findByOrganizationId(UUID organizationId)` — for normal users, returns only the caller's own organization's Products. If a different organization ID is passed, returns an empty list.
- `existsBySlug(String slug)` — tenant-scoped: `WHERE slug = ? AND organization_id = ?`.
- Existence checks are tenant-scoped — a slug unique in tenant A may exist in tenant B without conflict.
- SUPERADMIN bypasses organization filtering for all read operations.

#### Update

- `save(Product product)` with a non-null `id` — the adapter verifies ownership via `findByIdAndOrganizationId(id, resolvedOrgId)`. If the Product is not found or belongs to another tenant, an `IllegalStateException` is thrown.
- The organization ID on the Product is forcibly set to `tenant.organizationId()` (or preserved for SUPERADMIN). Ownership transfer through an update payload is not possible.
- `ProductEntity.@PreUpdate` sets `updatedAt` to the current time.

#### Delete

- `deleteById(UUID id)` — tenant-scoped: the adapter first resolves the Product via `findByIdAndOrganizationId(id, tenant.organizationId())`. If not found (wrong tenant or already deleted), the delete is silently ignored.
- Uses soft-delete: `@SQLDelete` sets `is_deleted = true` and `updated_at = NOW()`. Hibernate's `@SQLRestriction("is_deleted = false")` filters soft-deleted records from all queries.
- Another tenant cannot delete a Product belonging to a different tenant.

#### Child Resources — ProductLocalization

- **Read**: `findLocalizationsByProductId(productId)` first calls `isProductAccessible(productId)` which checks tenant ownership. If the parent Product is not accessible, returns an empty list.
- **Write**: `saveLocalization(localization)` calls `resolveProductEntityForWrite(productId)` which verifies the parent Product belongs to the current tenant. Throws `IllegalStateException` if not found or access denied.
- **Delete**: `deleteLocalization(localizationId)` loads the `ProductLocalizationEntity`, follows the `product → organization` chain, and verifies `tenant.organizationId().equals(productOrgId)`. SUPERADMIN bypasses this check.
- A tenant cannot read, create, update, or delete localizations belonging to another tenant's Product.

#### Child Resources — ProductCategory

- **Add**: `addCategoryToProduct(productId, categoryId)` calls `resolveProductEntityForWrite(productId)` to verify ownership. Categories themselves are global — the link is what is tenant-scoped.
- **Remove**: `removeCategoryFromProduct(productId, categoryId)` loads the `ProductCategoryEntity`, follows the `product → organization` chain, and verifies ownership. SUPERADMIN bypasses.
- **Exists**: `productCategoryExists(productId, categoryId)` calls `isProductAccessible(productId)` first.

#### Child Resources — Product Images

- `ProductImageStoragePort` exists as a port interface with a `store(ImageUpload)` method. The `CloudinaryImageUploadService` handles onboarding image uploads (not product-specific image management). Product image storage through the repository port is not yet implemented.

### Marketplace Product Visibility

> **Implementation status:** No marketplace controller or public product endpoint currently exists. The `SupplierProductController` at `/api/v1/supplier/products` is the only Product endpoint and is restricted to `SUPPLIER` organization type. This section defines the required behavior as an architecture contract for future marketplace implementation.

#### Publication Status Rules

The `PublicationStatus` enum defines three states:

| Status | Supplier Management | Marketplace Visibility |
|---|---|---|
| `DRAFT` | Visible to owning supplier | **Never visible** |
| `PUBLISHED` | Visible to owning supplier | **Visible** (if also `active = true` and not deleted) |
| `UNPUBLISHED` | Visible to owning supplier | **Never visible** |

The `ProductEntity` defaults to `DRAFT` on creation (`@PrePersist`).

#### Marketplace Product Filter Contract

A marketplace-visible Product must satisfy all of the following:

```sql
WHERE publication_status = 'PUBLISHED'
  AND is_active = true
  AND is_deleted = false
```

Additionally:
- The supplier `organization_id` must reference an active, non-deleted Organization.
- Marketplace browsing is **cross-supplier by design** — it must not use the supplier's `TenantContext` as the visibility rule.
- `DRAFT` and `UNPUBLISHED` Products are never exposed in marketplace contexts.
- Soft-deleted Products are never exposed (enforced by `@SQLRestriction("is_deleted = false")`).
- Inactive Products (`is_active = false`) are not exposed.

#### Distinction from Supplier Tenant Filtering

| Concern | Supplier Management | Marketplace |
|---|---|---|
| Scope | Single supplier organization | All suppliers |
| Filtering key | `organization_id = tenant.orgId` | `publication_status = 'PUBLISHED'` |
| TenantContext role | Determines which Products the supplier owns | Not used for visibility |
| Authorization | `@RequireOrganizationType(SUPPLIER)` | Public or authenticated (policy TBD) |

Marketplace queries must **not** reuse repository methods that assume the current supplier's `TenantContext`. A dedicated query path (e.g., `findByPublicationStatusAndActiveTrue`) is required.

#### Localization in Marketplace Context

`ProductLocalization` records are per-Product and per-language (`fr`, `ar`, `en`). A marketplace query should:
1. Load the Product.
2. Load the localization for the requested language.
3. Fall back to a default language if the requested localization is not available (fallback strategy is TBD — no fallback logic is currently implemented).

#### Categories in Marketplace Context

Categories are global (not tenant-scoped). Marketplace queries may use category filtering for discovery (e.g., "show all PUBLISHED products in category X"). The `CategoryRepository` has no tenant restrictions.

### Query Expectations

The following query patterns illustrate safe intent for tenant-scoped and marketplace operations. Actual method names may vary.

#### Supplier Management Queries

```sql
-- Product read (tenant-scoped)
SELECT * FROM products
WHERE id = :productId
  AND organization_id = :tenantOrganizationId
  AND is_deleted = false;

-- Product list (tenant-scoped)
SELECT * FROM products
WHERE organization_id = :tenantOrganizationId
  AND is_deleted = false
  ORDER BY created_at DESC;

-- Slug uniqueness (tenant-scoped)
SELECT COUNT(*) FROM products
WHERE slug = :slug
  AND organization_id = :tenantOrganizationId
  AND is_deleted = false;

-- Child resource ownership check
SELECT pc.* FROM product_categories pc
JOIN products p ON pc.product_id = p.id
WHERE pc.id = :productCategoryId
  AND p.organization_id = :tenantOrganizationId
  AND p.is_deleted = false;
```

#### Marketplace Queries

```sql
-- Marketplace product listing (cross-supplier, publication-filtered)
SELECT * FROM products
WHERE publication_status = 'PUBLISHED'
  AND is_active = true
  AND is_deleted = false
  ORDER BY created_at DESC;

-- Marketplace product by category
SELECT p.* FROM products p
JOIN product_categories pc ON pc.product_id = p.id
WHERE pc.category_id = :categoryId
  AND p.publication_status = 'PUBLISHED'
  AND p.is_active = true
  AND p.is_deleted = false;
```

**Important:** Marketplace queries must not accidentally use a repository method that applies `organization_id` filtering. Dedicated repository methods are required for marketplace access.

## Category Management

### Global Scope

Categories are global catalogue data. They are **not** filtered by `TenantContext`. Any authenticated user can read Categories, and Category CRUD does not involve tenant isolation.

### Category Hierarchy

Categories support a self-referencing parent-child hierarchy:

- **Root Category**: `parentId == null`
- **Child Category**: `parentId` references a valid, non-deleted Category
- **Self-parenting is forbidden**: a Category cannot be its own parent
- **Circular hierarchies are forbidden**: A → B → C → A is rejected via traversal with a visited-ID set

### Use Cases

All use cases reside in `application.catalogue` and operate on domain models and repository ports only.

| Use Case | Responsibility |
|---|---|
| `ListCategoriesUseCase` | Returns all non-deleted Categories, ordered by `sortOrder` |
| `CreateCategoryUseCase` | Validates names, generates slug, validates parent, creates Category |
| `UpdateCategoryUseCase` | Validates changes, regenerates slug on name change, validates hierarchy cycles |
| `DeleteCategoryUseCase` | Checks active Product associations and non-deleted children, soft-deletes |

### Slug Behavior

- Generated from `nameEn` using `SlugGenerator`
- URL-safe: NFD accent stripping, lowercase, non-alphanumeric → hyphen, collapse/retrim
- Unique among all Categories (including soft-deleted — respects the global DB unique constraint)
- Deterministic suffixes: `fruits`, `fruits-2`, `fruits-3` (no random suffixes)
- Native SQL queries bypass `@SQLRestriction` for global slug existence checks

### Business Validations

| Rule | Enforcement |
|---|---|
| Names required (FR, AR, EN) | Application layer — blank/nullable rejected with 422 |
| Sort order ≥ 0 | Application layer + DB `CHECK` constraint |
| Parent must exist and not be deleted | Application layer — 404 / 409 |
| Self-parenting rejected | Application layer — 409 |
| Cyclic hierarchy rejected | Application layer — traversal with cycle detection |
| Slug unique globally | Native query + DB `UNIQUE` constraint |
| Cannot update deleted Category | Application layer — 409 |

### Soft Delete

- Logical deletion only: `deleted = true`, `active = false`
- `@SQLDelete` converts `DELETE` to `UPDATE ... SET is_deleted = true`
- `@SQLRestriction("is_deleted = false")` filters deleted rows from all standard JPA queries
- **Deletion blocked** when:
  - Active, non-deleted Products are associated (`existsActiveProductByCategoryId`)
  - Non-deleted child Categories exist (`existsByParentIdAndDeletedFalse`)
- Physical database row is never removed

### REST Endpoints (S2-011)

| Method | Path | Auth | Authorization | Purpose |
|---|---|---|---|---|
| `GET` | `/api/v1/categories` | Required | Any authenticated user | List all non-deleted Categories |
| `POST` | `/api/v1/categories` | Required | `SUPERADMIN` only | Create a new Category |
| `PUT` | `/api/v1/categories/{categoryId}` | Required | `SUPERADMIN` only | Update an existing Category (full replace) |
| `DELETE` | `/api/v1/categories/{categoryId}` | Required | `SUPERADMIN` only | Soft-delete a Category |

**Controller**: `catalogue.api.CategoryController`

### Access Control Model

Category endpoints use a **hybrid authorization** approach:

1. **Authentication**: Enforced at the Spring Security level for all `/api/v1/**` endpoints via `SecurityConfig`
2. **Read authorization**: Any authenticated user (any role, any organization type) can read Categories
3. **Write authorization**: Checked in `CategoryController.requireSuperAdmin()` by reading `TenantContext.getTenantData().role()`. Non-SUPERADMIN users receive `403 Forbidden`

**Key distinction from product endpoints**: Category writes do NOT use `@RequireOrganizationType` because Categories are global data, not tenant-scoped. The SUPERADMIN role check is performed directly in the controller rather than via the `TenantInterceptor`.

### Request/Response DTOs

All DTOs reside in `catalogue.api` (not a sub-package):

| DTO | Type | Purpose |
|---|---|---|
| `CreateCategoryRequest` | `record` | Validated input for POST — Jakarta Validation (`@NotBlank`, `@Size`) |
| `UpdateCategoryRequest` | `record` | Validated input for PUT — Jakarta Validation (`@NotBlank`, `@Size`, `@PositiveOrZero`) |
| `CategoryResponse` | `record` | Output with OpenAPI `@Schema` annotations — excludes `deleted` field |
| `CategoryApiMapper` | `@Component` | Maps request → command and domain → response |

### OpenAPI Integration

`CategoryController` is annotated with:
- `@Tag(name = "Categories")` — groups endpoints in Swagger UI
- `@SecurityScheme(name = "bearerAuth")` — JWT bearer authentication scheme
- `@Operation(summary = "...")` on each method
- `@ApiResponses` for `401`, `403`, `404`, `409`, `201` response documentation

## Ordering and fulfillment

### Checkout transaction

The API reads the establishment and buyer from the authenticated tenant. The request can carry notes and the last reviewed cart timestamp. It does not carry product prices, quantities, supplier IDs, commission rates or a delivery address. Cart writes and checkout take the same PostgreSQL row lock. New carts use an insert with conflict handling before that lock.

Checkout first checks for a previous order group with the same establishment, buyer and UUID idempotency key. A successful retry returns the original receipt. A fresh operation compares the reviewed timestamp if supplied, validates the established delivery address and rechecks the live catalogue and suppliers. The cart price is captured at add time and remains the amount charged for that line. Live currency must still match, and all lines in a checkout share one currency.

The service creates one order group per submission and one child order per supplier, consistent with the existing non-null foreign key. It stores the delivery address, optional notes, a user snapshot and a product snapshot per line. The order subtotal is the sum of line totals. The commission amount is the subtotal multiplied by the rate, rounded half-up to two decimal places. The transaction writes the initial audit events and clears the cart. A failure rolls back both orders and cart changes. PostgreSQL's default READ COMMITTED isolation is used with the cart row lock.

Migration V012 preserves existing orders, backfills their unique reference numbers and adds columns for delivery snapshots, rate and idempotency. Old orders without a captured address continue to be readable.

### Order lifecycle and access

- Buyer orders are selected by establishment organization. Supplier orders are selected by the assigned supplier organization. Cross-organization order IDs return HTTP 404.
- Owners, managers and staff can read their organization's orders. Owners and managers can change order status.
- Buyers can cancel pending orders. Suppliers can decline a pending order or advance it through CONFIRMED, IN_PREPARATION, SHIPPED and DELIVERED. Both sides lock the order row for transitions.
- Each accepted change appends a status event with a snapshot of the actor. Commission becomes earned on delivery and cancelled on cancellation. The original amount and rate remain fixed for reporting.
- Platform administrators configure the global rate and report by UTC date range, supplier, status and currency. A new rate affects future orders. Settlement stays outside the application.

### Integration boundaries

Public marketplace GET routes exclude products from deleted or inactive suppliers. A visitor without a Clerk session can load the public storefront without a Clerk server request. Protected routes derive organization and role from PostgreSQL after Clerk JWT validation. The browser scopes its Redux session cache to the active Clerk session. Webhook verification checks the raw body, the Svix headers and timestamp tolerance. [Clerk webhook documentation](https://clerk.com/docs/guides/development/webhooks/overview)

Docker gives server-rendered product pages an internal API URL. Browser JavaScript uses the public API URL compiled into the frontend. The frontend image build receives the publishable key as a build argument and excludes local environment files. The Clerk secret is supplied at runtime.

## Services (Docker Compose)

- `backend` — Spring Boot application (port 8080)
- `postgres` — PostgreSQL (port 5432)
- `frontend` — Next.js application (port 3000)

## Current Limitations

- Shared domain models across all modules (not split per bounded context).
- No input port interfaces (use cases are concrete `@Service` classes).
- Existing use cases (`CompleteOnboardingUseCase`, `UpdatePreferredLocaleUseCase`) inject JPA repositories directly — the catalogue module is the first to follow full dependency inversion through ports.
- Flyway migrations manage schema — no JPA auto-DDL.
