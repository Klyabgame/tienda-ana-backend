# CLAUDE.md — Tienda Ana API

API REST del catálogo (Spring Boot 4.2, Java 21, PostgreSQL, Flyway). Sin carrito ni pagos. **Lectura pública**
(`GET /api/v1/**`, health, info y docs: no cambiar su contrato) y **administración con JWT** (`/api/v1/admin/**`,
`/api/v1/auth/**`). Todo lo demás se deniega en `SecurityConfig`.

## Contexto del proyecto

- **Negocio**: tienda de colonias, cremas y ropa. El cliente contacta por WhatsApp. No hay usuarios finales: los
  únicos usuarios (`app_user`, roles `ADMIN`/`EDITOR`) administran el catálogo desde un panel Angular aparte
  (`tienda-ana-admin`). No hay registro público: solo un ADMIN crea usuarios.
- **Consumidor**: frontend Angular con SSR en `~/Desktop/Proyectos-Frontend/Proyectos-Angular/tienda-ana-frontend`
  (dominio `boutiqueana.com.pe`, puerto 4003). Hoy usa `MockProductRepository`; esta API sustituye al mock.
- **Producción (suposiciones aún no confirmadas)**: `api.boutiqueana.com.pe`, puerto 4004, VPS con systemd + nginx.
- **Stack**: Spring Boot 4.2.1 (Spring 7, Hibernate 7, **Jackson 3** → `tools.jackson.*`), Java 21, PostgreSQL 17,
  Flyway, springdoc 3.2.1, Lombok. Testcontainers 2.x, ArchUnit, JaCoCo.
- **Moneda**: PEN implícita; `BigDecimal` con 2 decimales.

## Comandos

```bash
docker compose up -d --wait       # PostgreSQL (5432) + pgAdmin (http://localhost:5050, sin login, solo localhost)
./mvnw spring-boot:run            # perfil local (migraciones + seed), :8080
./mvnw clean verify               # compila + tests + ArchUnit + JaCoCo (necesita Docker)
./mvnw test -Dtest=ArchitectureTest
docker compose down               # añade -v para borrar los datos
```

`verify` es la puerta de calidad: lo mismo corre en CI. Surefire ejecuta `*Test` y `*IT`.
Swagger UI: `http://localhost:8080/swagger-ui.html` · Health: `/actuator/health`.

### Variables de entorno

Con el perfil `local` (predeterminado) todas tienen valor por defecto. Para fijarlas en IntelliJ:

```
SPRING_PROFILES_ACTIVE=local;DB_URL=jdbc:postgresql://localhost:5432/tienda_ana;DB_USER=tienda_ana;DB_PASSWORD=tienda_ana;PORT=8080;CORS_ALLOWED_ORIGINS=http://localhost:4200,http://localhost:4201,http://localhost:4003;SWAGGER_ENABLED=true
```

Con `prod`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `JWT_SECRET` y `STORAGE_API_KEY` son obligatorias (sin ellas no arranca) y
`SWAGGER_ENABLED` es `false` por defecto. Nunca pongas secretos en el repo.

### Entorno de desarrollo (problemas conocidos)

- El wrapper apunta a **Maven 3.10.2**. IntelliJ falla al sincronizar con él (`Guice/MissingImplementation`):
  en *Settings → Build Tools → Maven* usa **Bundled (Maven 3)** y JDK for importer = Corretto 21. La terminal y CI
  siguen usando `./mvnw`.
- Si IntelliJ dice "JVM target 5", es que no importó el `pom.xml`: recarga el proyecto Maven.
- El JDK local puede ser 25; el build compila con `release 21`.
- Docker Desktop debe estar en marcha para `verify` (Testcontainers) y para el compose.

## Mapa de archivos relevantes

| Qué | Dónde |
|---|---|
| Migraciones de esquema | `src/main/resources/db/migration/V1__create_catalog_schema.sql`, `V2__create_auth_schema.sql` |
| Seeds (solo local/tests) | `src/main/resources/db/seed/R__seed_catalog.sql` |
| Perfiles | `application.yaml`, `application-local.yaml`, `application-prod.yaml` |
| Cache HTTP / ETag | `HttpCacheConfig`, `CatalogCaching` |
| Imágenes (StoneStorage) | `adapter/out/storage/*`, `adapter/out/imaging/*`, `StorageProperties`, `ImageAdminController`, `V3__product_image_stored_file.sql` |
| Seguridad / JWT | `SecurityConfig`, `JwtConfig`, `JwtProperties`, `adapter/out/security/*`, `ProblemDetailSecurityHandler` |
| Constantes y valores por defecto de la API | `infrastructure/adapter/in/web/CatalogApi` |
| Filtros de búsqueda en BD | `persistence/repository/ProductSpecifications` |
| Docker local | `docker-compose.yml`, `docker/pgadmin/servers.json` |
| CI/CD | `.github/workflows/ci.yml`, `deploy.yml` |
| Despliegue en el VPS | `deploy/` (systemd, nginx, env de ejemplo, README) |

## Tests

| Clase | Qué cubre |
|---|---|
| `domain/*Test`, `application/*Test` | unitarios (JUnit + Mockito + AssertJ) |
| `ProductControllerTest` | `@WebMvcTest`: contrato JSON, ProblemDetail, validación, seguridad |
| `CatalogPersistenceIT` | PostgreSQL real: búsqueda `unaccent`, orden, paginación, N+1 |
| `ArchitectureTest` | reglas de capas con ArchUnit |
| `AdminControllerTest` | `@WebMvcTest` de admin y auth: roles, validación, mapeo de errores |
| `WritePersistenceIT` | PostgreSQL real: escritura de productos/variantes, usuarios, rotación de refresh tokens |
| `StoneStorageClientTest`, `ImageIoOptimizerTest`, `ImageUploadEndToEndIT` | cliente externo con `MockRestServiceServer`, optimizador (EXIF, transparencia, límites) y flujo completo con almacenamiento simulado |
| `CatalogEndToEndIT` | `@SpringBootTest` + MockMvc: 4 endpoints públicos, CORS, ETag, actuator, OpenAPI |
| `AdminEndToEndIT` | login, refresh con rotación/reuso, logout, roles y CRUD con JWT reales (limpia lo que crea: usa slugs `e2e-`) |

Los tests de BD y E2E usan el perfil `local` (con seeds) y `PostgresContainerSupport`.

## Reglas de trabajo para Claude

- **No hagas `git commit`, `git push` ni crees ramas o tags**: el usuario gestiona el repositorio.
- Antes de dar algo por terminado, ejecuta `./mvnw clean verify` y reporta el resultado real, con la salida si falla.
- No añadas dependencias ni plugins al `pom.xml` sin avisar y justificarlo; no borres archivos del usuario.
- No modifiques el frontend; solo documenta los cambios necesarios (ver `README.md`, "Conectar el frontend").
- Ante ambigüedad, elige lo más simple que respete la arquitectura y déjalo anotado.

## Arquitectura (hexagonal + Clean Architecture), paquete base `com.tiendaana`

```
domain/           modelo puro (Product, Category, Variant, Money, Slug, VariantKind) y excepciones de dominio
application/
  port/in/        casos de uso (interfaces)       port/out/   puertos de salida (interfaces)
  service/        implementaciones de casos de uso  query/    ProductQuery, ProductFilter, ProductSort, PageResult<T>
infrastructure/
  adapter/in/web/             controllers, GlobalExceptionHandler (ProblemDetail), dto/ (records + mapper)
  adapter/out/persistence/    entity/, repository/ (Spring Data + Specifications), mapper/, *PersistenceAdapter
  config/                     SecurityConfig, CORS, OpenApiConfig, HttpCacheConfig, UseCaseConfig (wiring)
```

### Reglas de capas (las hace cumplir `ArchitectureTest`; si fallan, el build falla)

1. `domain` y `application` **no importan** `org.springframework.*`, `jakarta.persistence.*`, `com.fasterxml.*` ni
   `tools.jackson.*`. Tampoco dependen de `infrastructure`; `domain` no depende de `application`.
2. Los controllers dependen **solo de `port/in`** (más `query`, DTOs y su mapper): nunca de `port/out`, servicios,
   repositorios ni entidades.
3. Las entidades JPA no salen de `adapter/out/persistence`; los controllers devuelven DTOs, nunca dominio.
4. Los casos de uso se instancian **solo** en `infrastructure/config/UseCaseConfig` (los servicios no llevan
   anotaciones de Spring).
5. Inyección por constructor (`@RequiredArgsConstructor`); sin `@Autowired`.

### Decisiones a respetar

- **Transacciones**: `@Transactional(readOnly = true)` está en los *adapters* de persistencia, no en
  `application.service`, para que la capa de aplicación no importe Spring. El mapeo entidad→dominio ocurre dentro
  de esa transacción (colecciones LAZY).
- **Búsqueda**: `unaccent(lower(columna)) LIKE` en BD (extensión `unaccent` creada en `V1`), un término = un
  `AND`, cada término busca en nombre/descripción/categoría/etiqueta de variante (subconsulta `EXISTS`). Los
  comodines `%` `_` `\` del usuario se escapan. Se eligió esto frente a una columna normalizada por simplicidad:
  no hay triggers ni duplicación de datos y el catálogo es pequeño.
- **Orden**: `product.name` tiene collation `"es-x-icu"` en el DDL, así `ORDER BY name` ya es orden español. Exige
  PostgreSQL con ICU (la imagen oficial `postgres:17` lo trae; Alpine no). Siempre hay desempate por `slug`.
- **N+1**: `@EntityGraph(category)` para el `ManyToOne` + `default_batch_fetch_size=50` para imágenes y variantes
  (evita paginar en memoria con `JOIN FETCH` de colecciones). El test `listingAvoidsNPlusOneQueries` lo vigila.
- **Paginación**: el puerto devuelve `PageResult` con una sola consulta (+ `COUNT`); si `page > totalPages` el
  servicio repite la consulta con la última página. `ProductQuery` acota `pageSize` a 1–50 y `page ≥ 1`. En HTTP,
  valores fuera de rango son `400` (Bean Validation en el controller); la acotación del dominio es defensa extra.
- **Ids**: UUID. Los seeds los derivan con `md5('product:' || slug)::uuid` para que sean estables entre entornos.
- **Seeds**: `db/seed/R__seed_catalog.sql` (repetible, idempotente). Solo se carga si `spring.flyway.locations`
  incluye `classpath:db/seed` (perfil `local`; los tests usan `local`). `prod` no lo incluye.
- **Auth**: access token JWT HS256 (15 min, claim `roles`) validado con `spring-boot-starter-oauth2-resource-server`;
  refresh token opaco de un solo uso con rotación y detección de reuso (solo se guarda el hash SHA-256; ver
  `RefreshSessionService`). Los puertos `PasswordHasherPort` y `AccessTokenIssuerPort` mantienen BCrypt y Nimbus
  fuera de `application`. Un `Authorization` inválido devuelve `401` incluso en rutas públicas. El primer ADMIN sale
  de `BootstrapAdminRunner` (`BOOTSTRAP_ADMIN_*`, solo si no hay usuarios).
- **Escritura**: las entidades JPA ya son mutables; `ProductPersistenceAdapter.save` reconcilia variantes por id
  (las ausentes se borran con `orphanRemoval`) y hace `flush` antes de insertar para no chocar con
  `uq_variant_product_label`. Los ids de variante de un `PUT` solo se reutilizan si son del mismo producto.
- **Imágenes**: `Product.images` es `List<ProductImage>` (una ruta/URL **o** un `fileId` de StoneStorage; la BD lo exige con
  `ck_product_image_source`). El contrato HTTP sigue siendo `images: string[]`: `CatalogResponseMapper` convierte `fileId` →
  `{STORAGE_BASE_URL}/f/{fileId}` y `ManageProductsService` hace el camino inverso con `ImageUrlResolverPort`. La subida
  (`POST /admin/images`) pasa por `ImageOptimizerPort` (`ImageIoOptimizer`, JDK `ImageIO`: sin WebP ni dependencias nuevas) y
  `ImageStoragePort` (`StoneStorageClient`, `RestClient`; la API Key no se loguea ni sale en errores). `domain`/`application` no
  pueden importar `java.awt`/`javax.imageio` (ArchUnit). No usar `MultipartBodyBuilder` (arrastra clases reactivas).
  La forma de la respuesta de StoneStorage (`data.id|fileId|url`) se asumió: confírmala con una subida real.
- **Esquema**: solo vía Flyway (`ddl-auto=validate`). Nunca edites una migración ya aplicada: crea `V2__...`.
- **JSON**: `spring.jackson.default-property-inclusion=non_null`; `kind` va en minúsculas (`size|color|volume`) y
  `createdAt` como ISO-8601 UTC. El contrato debe seguir idéntico a los modelos TypeScript del frontend.
- **Errores**: `GlobalExceptionHandler` devuelve `ProblemDetail`; el 500 es genérico y nunca filtra detalles. 400 dominio
  (`InvalidDomainValueException`) y validación de body (`errors: ["campo: mensaje"]`), 401 `AuthenticationFailedException`,
  404, 409 `ConflictException`. Los DTO de entrada usan `Boolean`/`Integer` obligatorios (Jackson 3 falla con primitivos ausentes).
- **OpenAPI**: todo endpoint nuevo lleva `@Operation`/`@ApiResponse`/`@Parameter` en español y los DTOs `@Schema`;
  `CatalogEndToEndIT.openApiDocumentDescribesTheContract` comprueba el contrato.

## Convenciones

- Records para DTOs, value objects y modelos de consulta; colecciones inmutables (`List.copyOf`).
- Invariantes en el dominio (constructores compactos de los records); validación de entrada en el controller.
- Sin comentarios que expliquen lo obvio, sin código muerto ni números mágicos (constantes con nombre).
- Cobertura ≥ 80 % de líneas en `domain` y `application` (JaCoCo en `verify`).
- Tests de persistencia/E2E extienden `PostgresContainerSupport` (un único contenedor `postgres:17` compartido).

## Frontend

El frontend Angular (`tienda-ana-frontend`, puerto 4003) consume `/api/v1`. La guía de conexión está al final de
`README.md`. No cambies nombres de campos ni de parámetros (`search`, `categoria`, `orden`, `pagina`, `tamanio`)
sin coordinar el cambio en el frontend.
