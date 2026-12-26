# Tienda Ana — API de catálogo

API REST del catálogo de Tienda Ana (colonias, cremas y ropa). La **consulta es pública** y alimenta al frontend
Angular `tienda-ana-frontend`; la **administración** (CRUD de productos y categorías, usuarios) requiere un JWT.
No hay carrito ni pagos: los clientes contactan por WhatsApp.

Spring Boot 4.2 · Java 21 · PostgreSQL 17 · Flyway · arquitectura hexagonal.

## Requisitos

- Java 21 (el build compila con `release 21`; se probó también con JDK 25)
- Docker (PostgreSQL local y tests con Testcontainers)

## Ejecutar en local

```bash
docker compose up -d --wait        # PostgreSQL en localhost:5432 y pgAdmin en http://localhost:5050
./mvnw spring-boot:run             # perfil "local" por defecto: migraciones + datos semilla
```

- API: <http://localhost:8080/api/v1/products>
- Swagger UI: <http://localhost:8080/swagger-ui.html> · Spec: <http://localhost:8080/v3/api-docs>
- Health: <http://localhost:8080/actuator/health>

**pgAdmin**: <http://localhost:5050> (sin login; solo accesible desde tu máquina). El servidor "Tienda Ana (local)"
ya viene registrado; al conectar pide la clave de la base (`tienda_ana` por defecto, o tu `DB_PASSWORD`).
Puerto y credenciales se cambian con `PGADMIN_PORT`, `PGADMIN_EMAIL` y `PGADMIN_PASSWORD`.

Detener todo: `docker compose down` (añade `-v` para borrar los datos).

## Variables de entorno

| Variable | Perfil `local` (por defecto) | Perfil `prod` | Descripción |
|---|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/tienda_ana` | obligatoria | URL JDBC |
| `DB_USER` | `tienda_ana` | obligatoria | Usuario de BD |
| `DB_PASSWORD` | `tienda_ana` (solo desarrollo) | obligatoria | Clave de BD |
| `PORT` | `8080` | `8080` | Puerto HTTP (en el VPS: `4004`) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200,http://localhost:4201,http://localhost:4003` | obligatoria | Orígenes permitidos, separados por coma |
| `SWAGGER_ENABLED` | `true` | `false` | Habilita `/swagger-ui.html` y `/v3/api-docs` |
| `JWT_SECRET` | valor de desarrollo | **obligatoria** (≥ 32 caracteres) | Clave HMAC-SHA256 con la que se firman los access tokens. Genera una con `openssl rand -base64 48` |
| `JWT_ISSUER` | `tienda-ana-api` | `tienda-ana-api` | Claim `iss` que se emite y exige |
| `JWT_ACCESS_TOKEN_TTL` | `15m` | `15m` | Vida del access token |
| `JWT_REFRESH_TOKEN_TTL` | `7d` | `7d` | Vida del refresh token |
| `STORAGE_BASE_URL` | `https://storage-app.orealy.xyz` | igual | URL base de StoneStorage (sin barra final) |
| `STORAGE_API_KEY` | vacía (la subida responde `503`) | **obligatoria** | API Key de StoneStorage. Solo vive en el servidor: nunca en logs ni respuestas |
| `BOOTSTRAP_ADMIN_EMAIL` / `BOOTSTRAP_ADMIN_PASSWORD` / `BOOTSTRAP_ADMIN_NAME` | `admin@tiendaana.local` / `AdminLocal-2026!` | opcionales | Crean el primer ADMIN **solo si no hay usuarios**. En prod defínelas para el primer arranque y retíralas después |
| `SPRING_PROFILES_ACTIVE` | `local` | `prod` | Perfil activo |

Con `prod` solo se aplican las migraciones de `db/migration`; los datos semilla (`db/seed`) no se cargan.

## Endpoints (`/api/v1`, GET, públicos)

| Ruta | Descripción |
|---|---|
| `GET /products` | Lista paginada. Parámetros: `search`, `categoria` (slug), `orden` (`relevance` por defecto, `price-asc`, `price-desc`, `name-asc`), `pagina` (≥ 1, por defecto 1), `tamanio` (1–50, por defecto 6) |
| `GET /products/{slug}` | Detalle. `404` `application/problem+json` si no existe |
| `GET /products/{slug}/related?limit=4` | Misma categoría, sin el actual, orden `relevance`. Lista vacía si el slug no existe (`limit` 1–12) |
| `GET /categories` | Todas las categorías, ordenadas por nombre |

Detalles del comportamiento:

- **Búsqueda**: sin tildes ni mayúsculas; el texto se divide en términos y **todos** deben aparecer en nombre,
  descripción, nombre de categoría o etiquetas de variantes.
- **Paginación**: se devuelve la `page`/`pageSize` **efectivas**; una página mayor al total devuelve la última;
  `totalPages ≥ 1` y, con `total = 0`, `page = 1`.
- `categoria` desconocida → lista vacía (no es un error). Parámetros fuera de rango o `orden` inválido → `400`
  `ProblemDetail` (RFC 9457) con la lista `errors`.
- Cache HTTP: `Cache-Control: public, max-age=300, stale-while-revalidate=60` y `ETag` (responde `304`).

El JSON es idéntico a los modelos TypeScript del frontend (`Product`, `Category`, `Variant`, `PaginatedResult`):
`id` UUID como string, `price`/`priceDelta` decimales con 2 decimales (PEN), `colorHex`/`priceDelta` omitidos si
son nulos, `createdAt` ISO-8601 en UTC y `stock` del producto = suma del stock de sus variantes.

## Administración y autenticación

Los endpoints públicos de arriba no cambian y no necesitan token. Todo lo demás exige
`Authorization: Bearer <accessToken>`; sin él responde `401` y con un rol insuficiente `403` (ambos `ProblemDetail`).

| Ruta | Acceso | Descripción |
|---|---|---|
| `POST /auth/login` | público | `{email, password}` → `{tokenType, accessToken, accessTokenExpiresAt, refreshToken, user}` |
| `POST /auth/refresh` | público | `{refreshToken}` → nuevo par de tokens. El refresh token enviado queda invalidado |
| `POST /auth/logout` | público | `{refreshToken}` → `204`. Revoca la sesión (idempotente) |
| `POST /auth/register` | ADMIN | `{email, fullName, password (10–72), role: ADMIN\|EDITOR}` → `201`. No hay registro público |
| `GET /auth/me` | autenticado | Usuario dueño del token |
| `POST /admin/products` | ADMIN, EDITOR | Crea un producto (`201` + `Location`). `409` si el slug existe |
| `PUT /admin/products/{id}` | ADMIN, EDITOR | Reemplaza el producto completo (imágenes y variantes incluidas) |
| `DELETE /admin/products/{id}` | ADMIN, EDITOR | `204`; borra también imágenes y variantes |
| `POST /admin/images` | ADMIN, EDITOR | `multipart/form-data` con `file` (JPEG o PNG, ≤ 10 MB) → `201 {fileId, url}`. Ver "Imágenes" |
| `POST /admin/categories`, `PUT /admin/categories/{id}`, `DELETE /admin/categories/{id}` | ADMIN, EDITOR | `409` si el slug existe o si se borra una categoría con productos |

Cuerpo de producto: `{slug, name, description, price (≤ 2 decimales, ≥ 0), categoryId, images[≤10], variants[≤50],
featured}`; cada variante `{id?, kind: size|color|volume, label, stock ≥ 0, colorHex?, priceDelta?}`. En un `PUT`, una
variante con el `id` de una variante existente del mismo producto se conserva; las que no se envían se eliminan.
Las imágenes deben ser rutas relativas (`/...`) o URLs `https`; no hay subida de archivos.

### Imágenes (StoneStorage)

Las imágenes nuevas se guardan en el servicio externo StoneStorage; la base de datos solo guarda su `fileId`
(`product_image.file_id`). El contrato **no cambia**: `images` sigue siendo `string[]`, y para un archivo subido el valor es
`{STORAGE_BASE_URL}/f/{fileId}`. Las rutas antiguas (`/images/...`) y las URLs `https` siguen aceptándose y devolviéndose igual.

Flujo del panel: `POST /admin/images` (devuelve `url`) → poner esa `url` en `images` en el `POST`/`PUT /admin/products`. Al guardar,
el backend reconoce las URLs de su propio almacenamiento y las convierte a `fileId`.

Antes de subir, el backend comprueba el contenido real (JPEG/PNG por firma de bytes, no por extensión ni `Content-Type`), rechaza imágenes
de más de 40 megapíxeles, aplica la orientación EXIF, reduce a un máximo de 1600 px (sin ampliar), aplana la transparencia sobre blanco y
recomprime a JPEG calidad 80. WebP no se admite todavía (el JDK no lo decodifica). Errores: `400` imagen inválida, `413` más de 10 MB,
`503` sin configurar o sin cuota, `502` el servicio falló. Un archivo subido que luego no se asocia a ningún producto queda huérfano en
StoneStorage (no hay borrado).

Seguridad de la sesión:

- **Access token**: JWT HS256 de 15 min con `sub` (id), `email` y `roles`. Sin estado: no se consulta la BD en cada
  petición, así que un usuario deshabilitado sigue válido hasta que expire.
- **Refresh token**: aleatorio de 384 bits, de **un solo uso** (rotación). Solo se guarda su hash SHA-256. Si un token
  ya usado vuelve a presentarse se asume robo y se revoca toda la cadena de sesiones. El cliente debe **serializar**
  los refresh (dos en paralelo con el mismo token cierran la sesión).
- Contraseñas con BCrypt (coste 12); el login responde igual para correo inexistente, clave errónea o usuario
  deshabilitado. El correo se normaliza a minúsculas.
- Pendiente recomendado antes de exponerlo: limitar intentos de login (p. ej. `limit_req` en nginx sobre `/auth/`).

## Tests

```bash
./mvnw clean verify      # compila, ejecuta todos los tests, ArchUnit y el umbral de JaCoCo
```

Los tests de persistencia y el end-to-end levantan `postgres:17` con Testcontainers (Docker en marcha).
Informe de cobertura: `target/site/jacoco/index.html`. `verify` falla si `domain` o `application` bajan del 80 %
de líneas cubiertas.

| Tipo | Clases |
|---|---|
| Unitarios de dominio y aplicación | `domain/*Test`, `application/*Test` |
| Web (`@WebMvcTest`: contrato JSON, `ProblemDetail`, validación, seguridad) | `ProductControllerTest`, `AdminControllerTest` |
| Persistencia con PostgreSQL real (búsqueda `unaccent`, orden, paginación, N+1) | `CatalogPersistenceIT` |
| Persistencia de escritura (CRUD, variantes, imágenes mixtas, usuarios, rotación de refresh tokens) | `WritePersistenceIT` |
| Adaptadores externos (StoneStorage con servidor simulado, optimizador `ImageIO`) | `StoneStorageClientTest`, `ImageIoOptimizerTest` |
| Arquitectura (ArchUnit) | `ArchitectureTest` |
| End-to-end público (`@SpringBootTest` + MockMvc + OpenAPI + CORS + ETag) | `CatalogEndToEndIT` |
| End-to-end de administración (login, refresh, roles, CRUD con JWT reales) | `AdminEndToEndIT` |
| End-to-end de imágenes (subida optimizada, URL ↔ `fileId`, contrato intacto) | `ImageUploadEndToEndIT` |

## Documentación adicional

- Arquitectura y reglas de capas para colaborar: [`CLAUDE.md`](CLAUDE.md)
- Despliegue en el VPS: [`deploy/README.md`](deploy/README.md)
- CI/CD: `.github/workflows/ci.yml` y `deploy.yml`

## Conectar el frontend

No hay que tocar el modelo ni los componentes: el JSON de la API ya tiene la forma de `Product`, `Category` y
`PaginatedResult<T>`, así que no hace falta mapear respuestas. Solo hay que traducir la **query** (los nombres de
los parámetros HTTP están en español) y registrar el repositorio nuevo.

**1. Crear `src/app/core/repositories/api-product.repository.ts`**

```ts
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, InjectionToken, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Category, PaginatedResult, Product, ProductQuery } from '../models/product.model';
import { ProductRepository } from './product.repository';

export const API_BASE_URL = new InjectionToken<string>('API_BASE_URL', {
  providedIn: 'root',
  factory: () => 'https://api.boutiqueana.com.pe/api/v1',
});

@Injectable()
export class ApiProductRepository extends ProductRepository {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);

  getProducts(query: ProductQuery = {}): Promise<PaginatedResult<Product>> {
    let params = new HttpParams();
    if (query.search?.trim()) params = params.set('search', query.search.trim());
    if (query.categorySlug) params = params.set('categoria', query.categorySlug);
    if (query.sort) params = params.set('orden', query.sort);
    if (query.page) params = params.set('pagina', query.page);
    if (query.pageSize) params = params.set('tamanio', query.pageSize);
    return firstValueFrom(this.http.get<PaginatedResult<Product>>(`${this.baseUrl}/products`, { params }));
  }

  async getProductBySlug(slug: string): Promise<Product | null> {
    try {
      return await firstValueFrom(
        this.http.get<Product>(`${this.baseUrl}/products/${encodeURIComponent(slug)}`),
      );
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 404) return null;
      throw error;
    }
  }

  getRelatedProducts(slug: string, limit = 4): Promise<Product[]> {
    const params = new HttpParams().set('limit', limit);
    return firstValueFrom(
      this.http.get<Product[]>(`${this.baseUrl}/products/${encodeURIComponent(slug)}/related`, { params }),
    );
  }

  getCategories(): Promise<Category[]> {
    return firstValueFrom(this.http.get<Category[]>(`${this.baseUrl}/categories`));
  }
}
```

Equivalencias: `search`→`search`, `categorySlug`→`categoria`, `sort`→`orden`, `page`→`pagina`,
`pageSize`→`tamanio`. Un `404` en el detalle se traduce a `null`, como hace `MockProductRepository`.

**2. Editar `src/app/app.config.ts`**

```ts
import { provideHttpClient, withFetch } from '@angular/common/http';
import { ApiProductRepository } from './core/repositories/api-product.repository';
// ...
providers: [
  // ...
  provideHttpClient(withFetch()),
  { provide: ProductRepository, useClass: ApiProductRepository },
],
```

Quita el import de `MockProductRepository` del `app.config.ts` (el mock sigue sirviendo para los tests).

**3. URL de la API y SSR**

- `API_BASE_URL` por defecto apunta a producción. En desarrollo, provee `http://localhost:8080/api/v1`
  (p. ej. con un `environment` o `{ provide: API_BASE_URL, useValue: ... }`).
- Con SSR, las llamadas salen del servidor Node (sin cabecera `Origin`, CORS no aplica) y del navegador (sí
  aplica). Añade el origen del frontend a `CORS_ALLOWED_ORIGINS` (`https://boutiqueana.com.pe`,
  `https://www.boutiqueana.com.pe` y, en desarrollo, `http://localhost:4200`).
- Las imágenes siguen siendo rutas relativas (`/images/products/{slug}-1.svg`) servidas por el propio frontend.
- Si la API cae, las promesas rechazadas llegan a los componentes igual que con cualquier fallo del repositorio.
# tienda-ana-backend
