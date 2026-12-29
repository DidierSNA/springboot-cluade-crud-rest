# API REST de clientes con Spring Boot

API REST para gestionar clientes (`Customer`) con Spring Boot, Spring Data JPA y PostgreSQL.
Sigue una arquitectura por capas (controlador → servicio → repositorio) con DTOs, mappers
explícitos y manejo centralizado de errores.

## Tecnologías

| Componente | Versión / detalle |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.1 |
| Build | Maven con Maven Wrapper (`./mvnw`) |
| Persistencia | Spring Data JPA + Hibernate |
| Base de datos | PostgreSQL |
| Validación | Jakarta Bean Validation |
| Documentación | springdoc-openapi (Swagger UI) |
| Monitorización | Spring Boot Actuator |
| Desarrollo | Spring Boot DevTools |

## Requisitos

- JDK 21
- PostgreSQL en ejecución (por defecto en `localhost:5432`)
- No hace falta instalar Maven: se usa el wrapper incluido

## Configuración

### Base de datos

Crea la base de datos (por defecto se llama `spring_api`):

```bash
createdb spring_api
```

Las tablas se crean y actualizan solas al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

### Variables de entorno

La conexión se configura con variables de entorno. Si no están definidas, se usan los valores
por defecto:

| Variable | Valor por defecto |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/spring_api` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |

La forma más cómoda es un archivo `.env` en la raíz del proyecto, que Spring carga al arrancar
(`spring.config.import=optional:file:.env[.properties]`):

```properties
DB_URL=jdbc:postgresql://localhost:5432/spring_api
DB_USERNAME=postgres
DB_PASSWORD=tu_contraseña
```

El `.env` está en `.gitignore` y **no se sube al repositorio**. Cada persona debe crear el suyo.

## Ejecución

```bash
./mvnw -DskipTests spring-boot:run
```

La aplicación arranca en `http://localhost:8080`.

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Especificación OpenAPI | http://localhost:8080/v3/api-docs |
| Estado de la aplicación | http://localhost:8080/actuator/health |

Otros comandos útiles:

```bash
./mvnw -DskipTests compile   # compilar
./mvnw test                  # tests (necesitan PostgreSQL en marcha)
./mvnw -DskipTests package   # generar el jar en target/
```

## Endpoints

Ruta base: `/api/customers`

| Método | Ruta | Descripción | Respuesta correcta | Errores |
|---|---|---|---|---|
| `GET` | `/api/customers` | Lista todos los clientes | 200 | — |
| `GET` | `/api/customers/{id}` | Obtiene un cliente | 200 | 404 |
| `POST` | `/api/customers` | Crea un cliente | 201 + cabecera `Location` | 400, 409 |
| `PUT` | `/api/customers/{id}` | Actualiza un cliente | 200 | 400, 404, 409 |
| `DELETE` | `/api/customers/{id}` | Elimina un cliente | 204 | 404 |

### Modelo de datos

El mismo JSON se usa para enviar y para recibir. El `id` lo asigna la base de datos: se ignora
al crear y se devuelve en las respuestas. Las fechas de auditoría (`createdAt`, `updatedAt`) se
guardan en la base de datos pero no se exponen en la API.

```json
{
  "id": 1,
  "firstName": "Ana",
  "lastName": "García",
  "email": "ana.garcia@example.com",
  "phone": "+34 600 123 456",
  "address": "Calle Mayor 1, Madrid"
}
```

| Campo | Reglas |
|---|---|
| `firstName` | Obligatorio, máximo 80 caracteres |
| `lastName` | Obligatorio, máximo 80 caracteres |
| `email` | Obligatorio, formato válido, máximo 150 caracteres, único |
| `phone` | Opcional, máximo 20 caracteres |
| `address` | Opcional, máximo 255 caracteres |

### Ejemplos con curl

```bash
# Crear
curl -i -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ana","lastName":"García","email":"ana.garcia@example.com"}'

# Listar
curl http://localhost:8080/api/customers

# Obtener uno
curl http://localhost:8080/api/customers/1

# Actualizar
curl -X PUT http://localhost:8080/api/customers/1 \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ana","lastName":"García López","email":"ana.garcia@example.com","phone":"600123456"}'

# Eliminar
curl -i -X DELETE http://localhost:8080/api/customers/1
```

## Manejo de errores

Los errores se devuelven en formato `ProblemDetail` (RFC 9457), desde
`exceptions/GlobalExceptionHandler`.

| Situación | Código | Excepción |
|---|---|---|
| El cliente no existe | 404 Not Found | `ResourceNotFoundException` |
| El email ya está registrado | 409 Conflict | `DuplicateResourceException` |
| Campos no válidos | 400 Bad Request | `MethodArgumentNotValidException` |

Cliente no encontrado:

```json
{
  "type": "about:blank",
  "title": "Recurso no encontrado",
  "status": 404,
  "detail": "Customer con id 99 no existe",
  "instance": "/api/customers/99"
}
```

Error de validación: el campo `errors` indica cada campo que falla y su mensaje. Si un campo
incumple varias reglas, los mensajes se separan con `;`.

```json
{
  "type": "about:blank",
  "title": "Error de validación",
  "status": 400,
  "detail": "Uno o más campos no son válidos",
  "instance": "/api/customers",
  "errors": {
    "firstName": "El nombre es obligatorio",
    "email": "El email no tiene un formato válido"
  }
}
```

## Arquitectura

```
src/main/java/dev/didier/course/cloud/springboot/_3springapi/app
├── Application.java                       Clase principal
├── controllers/CustomerController.java    Endpoints REST
├── services/CustomerService.java          Contrato del servicio
├── services/impl/CustomerServiceImpl.java Lógica de negocio y transacciones
├── repositories/CustomerRepository.java   Acceso a datos (JpaRepository)
├── models/Customer.java                   Entidad JPA (tabla customers)
├── dto/CustomerDto.java                   Record de entrada/salida con validaciones
├── mappers/CustomerMapper.java            Conversión entidad ↔ DTO
└── exceptions/                            Excepciones y manejador global
```

Responsabilidades de cada capa:

- **Controlador**: solo expone los endpoints, valida la entrada con `@Valid` y delega en el
  servicio. Nunca usa entidades ni repositorios.
- **Servicio**: contiene la lógica de negocio, como impedir emails duplicados. La clase es
  `@Transactional(readOnly = true)` y los métodos que escriben llevan `@Transactional`.
  Convierte a DTO dentro de la transacción.
- **Repositorio**: interfaz que extiende `JpaRepository`, con consultas derivadas por email.
- **Entidad**: rellena `createdAt` al crear y `updatedAt` al actualizar, mediante
  `@PrePersist` y `@PreUpdate`.
- **DTO y mapper**: el DTO es un `record` sin campos de auditoría. El mapper nunca copia el
  `id`, que siempre asigna la base de datos.

`spring.jpa.open-in-view=false` cierra la sesión de Hibernate al terminar la transacción del
servicio. Así no se lanzan consultas ocultas desde el controlador ni al generar el JSON.

## Desarrollo con Claude Code

El proyecto incluye la skill `spring-boot-best-practices` en `.claude/skills/`, que define las
convenciones del curso (estructura por capas, DTOs, mappers y configuración). `CLAUDE.md`
indica cuándo usarla y la regla de commits: mensajes en español, concisos y breves.
