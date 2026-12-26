# Tienda Ana — API de catálogo

API REST **pública y de solo lectura** del catálogo de Tienda Ana (colonias, cremas y ropa). No hay login, carrito
ni pagos: los clientes contactan por WhatsApp. Alimenta al frontend Angular `tienda-ana-frontend`.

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
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200,http://localhost:4003` | obligatoria | Orígenes permitidos, separados por coma |
| `SWAGGER_ENABLED` | `true` | `false` | Habilita `/swagger-ui.html` y `/v3/api-docs` |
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
| Web (`@WebMvcTest`: contrato JSON, `ProblemDetail`, validación, seguridad) | `ProductControllerTest` |
| Persistencia con PostgreSQL real (búsqueda `unaccent`, orden, paginación, N+1) | `CatalogPersistenceIT` |
| Arquitectura (ArchUnit) | `ArchitectureTest` |
| End-to-end (`@SpringBootTest` + MockMvc + OpenAPI + CORS + ETag) | `CatalogEndToEndIT` |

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
