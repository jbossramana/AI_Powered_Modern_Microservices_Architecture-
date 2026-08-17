# Spring Boot REST API with ACL Security (embedded server)

A self-contained Spring Boot app demonstrating **object-level authorization**
using Spring Security ACL. Runs on an embedded Tomcat server and an embedded
H2 in-memory database — no external setup required.

## What's inside

- **Spring Boot 4.01 / Java 21**, embedded Tomcat
- **Spring Security ACL** (`spring-security-acl`) for per-object permissions
  (READ / WRITE / DELETE / ADMINISTRATION) on each `Document`
- **H2** in-memory database, auto-loaded with the standard ACL schema
  (`acl_sid`, `acl_class`, `acl_object_identity`, `acl_entry`)
- HTTP Basic auth with 3 demo in-memory users
- Method-level security (`@PreAuthorize`, `@PostAuthorize`, `@PostFilter`)
  using `hasPermission(...)` SpEL expressions backed by the ACL service

## How ACL security works here

1. When a user creates a `Document`, an ACL `ObjectIdentity` is created for it
   and the creator is granted full permissions (owner).
2. Reading a single document requires **READ** permission on that specific
   object (`@PostAuthorize("hasPermission(returnObject, 'READ')")`).
3. Listing documents filters out any the caller can't READ
   (`@PostFilter("hasPermission(filterObject, 'READ')")`).
4. Updating/deleting require **WRITE**/**DELETE** permission on that object.
5. The owner (or anyone with **ADMINISTRATION** permission) can share a
   document — granting another user READ/WRITE/DELETE/ADMINISTRATION on it —
   via `POST /api/documents/{id}/share`.

This is true row-level / object-level access control, not just role-based
endpoint security.

AclConfig
|
@PreAuthorize("hasPermission(#document, 'READ')")
                    │
                    ▼
       MethodSecurityExpressionHandler
                    │
                    ▼
          AclPermissionEvaluator
                    │
                    ▼
              AclService
                    │
                    ▼
       JdbcMutableAclService
                    │
                    ▼
        BasicLookupStrategy
                    │
                    ▼
             AclCache
                    │
                    ▼
          ACL database tables

## Demo users

| username | password | roles              |
|----------|----------|--------------------|
| admin    | admin123 | ROLE_ADMIN, ROLE_USER |
| user1    | user123  | ROLE_USER          |
| user2    | user123  | ROLE_USER          |

## Running it

```bash
unzip acl-demo.zip
cd acl-demo
mvn spring-boot:run
```

The app starts on `http://localhost:8080`. H2 console is available at
`http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:acldb`, user `sa`,
empty password) if you want to inspect the ACL tables directly.

## Example usage (curl)

Create a document as `user1` (becomes the owner):

```bash
curl -u user1:user123 -X POST http://localhost:8080/api/documents ^
  -H "Content-Type: application/json" ^
  -d "{\"title\":\"My Notes\",\"content\":\"Private stuff\"}"
```

Response includes the generated `id`, e.g. `1`.

`user2` tries to read it — denied (403), because they have no ACL entry yet:

```bash
curl -u user2:user123 http://localhost:8080/api/documents/1
```

`user1` shares READ access with `user2`:

```bash
curl -u user1:user123 -X POST http://localhost:8080/api/documents/1/share ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"user2\",\"permission\":\"READ\"}"
```

Now `user2` can read it, but still cannot update or delete it:

```bash
curl -u user2:user123 http://localhost:8080/api/documents/1          # 200 OK
curl -u user2:user123 -X DELETE http://localhost:8080/api/documents/1 # 403 Forbidden
```

List documents — each user only sees documents they have READ permission on:

```bash
curl -u user1:user123 http://localhost:8080/api/documents
curl -u user2:user123 http://localhost:8080/api/documents
```

## Project layout

```
src/main/java/com/example/acldemo/
├── AclDemoApplication.java        # entry point
├── config/
│   ├── AclConfig.java             # JdbcMutableAclService, LookupStrategy, cache, PermissionEvaluator
│   ├── MethodSecurityConfig.java  # @EnableMethodSecurity
│   └── SecurityConfig.java        # HTTP auth (Basic), in-memory users
├── controller/DocumentController.java
├── service/DocumentService.java   # ACL creation + hasPermission-guarded CRUD
├── repository/DocumentRepository.java
├── model/Document.java
├── dto/DocumentRequest.java, ShareRequest.java
└── exception/GlobalExceptionHandler.java
src/main/resources/
├── application.yml
└── schema-acl.sql                 # standard Spring Security ACL tables
```

## Notes / extending this

- To back this with a real database, just change the `spring.datasource.*`
  properties — the ACL schema is portable to PostgreSQL/MySQL with minor
  identity-query tweaks (`service.setClassIdentityQuery(...)`).
- To switch from HTTP Basic to JWT/OAuth2, replace `SecurityConfig` — the ACL
  layer is independent of how the user authenticates.
- Permissions can also be granted to roles/groups (`GrantedAuthoritySid`)
  instead of individual users (`PrincipalSid`), useful for team-based sharing.
  
  

## H2 compatibility note (important)

- This project pins the H2 runtime dependency to `1.4.200` (see `pom.xml`).
  - Reason: `spring-security-acl` and the included ACL schema rely on the
    legacy H2 identity function (`IDENTITY()`) for retrieving the last-`
    inserted` ID via `JdbcMutableAclService`.
  - Spring Boot 4.x brings H2 2.x by default, which changed some identity
    function behavior and can cause SQL errors (e.g. "Function 'IDENTITY' not
    found") when the ACL service executes its identity queries.
- If you upgrade H2 (or Spring Boot), you'll need to adapt the ACL identity
  retrieval (via `JdbcMutableAclService#setClassIdentityQuery` and
  `setSidIdentityQuery`) or use sequences instead of identity columns.

## Quick verification

1. Build and run:
```bash
cd acl-demo
mvn -DskipTests package
mvn spring-boot:run
```
2. Create a document (as `user1`):
```bash
curl -u user1:user123 -X POST http://localhost:8080/api/documents \
  -H "Content-Type: application/json" \
  -d '{"title":"My Notes","content":"Private stuff"}'
```
Expected: HTTP 201 with JSON response that includes `id` and `owner`.