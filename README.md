# API REST de clientes con Spring Boot

API REST para gestionar clientes (`Customer`) con Spring Boot, Spring Data JPA y PostgreSQL.
Sigue una arquitectura por capas (controlador → servicio → repositorio) con DTOs, mappers
explícitos y manejo centralizado de errores.

## Inicio rápido

```bash
cp .env.example .env               # crea tu .env y ajusta la contraseña
colima start --cpu 2 --memory 2    # arranca Colima (2 CPUs, 2 GB)
docker-compose up -d               # levanta PostgreSQL con su volumen
./mvnw -DskipTests spring-boot:run # arranca la API con 22 clientes de ejemplo
```

Abre http://localhost:8080/swagger-ui.html para probar los endpoints.

## Tecnologías

| Componente | Versión / detalle |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.1 |
| Build | Maven con Maven Wrapper (`./mvnw`) |
| Persistencia | Spring Data JPA + Hibernate |
| Base de datos | PostgreSQL 16 (`postgres:16-alpine`) en Colima |
| Validación | Jakarta Bean Validation |
| Documentación | springdoc-openapi (Swagger UI) |
| PDF | OpenPDF 3.0.8 |
| Monitorización | Spring Boot Actuator |
| Desarrollo | Spring Boot DevTools |

## Requisitos

- JDK 21
- Colima y Docker CLI (o cualquier PostgreSQL en `localhost:5432`)
- No hace falta instalar Maven: se usa el wrapper incluido

## Configuración

### Base de datos con Colima

PostgreSQL 16 corre en un contenedor definido en `compose.yaml` (base `spring_api`, puerto
`5432`). Los datos se guardan en el volumen `spring-api-pgdata`, así que no se pierden al parar
o recrear el contenedor.

```bash
colima start --cpu 2 --memory 2   # máquina virtual con 2 CPUs y 2 GB de RAM
docker-compose up -d              # levanta PostgreSQL
docker-compose ps                 # estado del contenedor
docker-compose down               # lo para (el volumen se conserva)
```

El usuario y la contraseña del contenedor se toman del `.env` (`DB_USERNAME`, `DB_PASSWORD`).
Para borrar todos los datos y empezar de cero: `docker-compose down -v`.

Las tablas se crean y actualizan solas al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

### Datos de ejemplo

`src/main/resources/data.sql` inserta 22 clientes de ejemplo cada vez que arranca la
aplicación. Es idempotente (`ON CONFLICT (email) DO NOTHING`): no duplica clientes ni pisa los
que hayas modificado, pero sí vuelve a crear los clientes de ejemplo que hayas borrado.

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

El `.env` está en `.gitignore` y **no se sube al repositorio**. Cada persona crea el suyo a partir
de `.env.example`, que sí está versionado.

## Ejecución

```bash
./mvnw -DskipTests spring-boot:run
```

PostgreSQL tiene que estar levantado antes (`docker-compose up -d`). La aplicación arranca en `http://localhost:8080`.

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
| `GET` | `/api/customers/export/csv` | Descarga todos los clientes en CSV | 200 (`clientes.csv`) | — |
| `GET` | `/api/customers/{id}/export/pdf` | Ficha del cliente en PDF | 200 (`cliente-{id}.pdf`) | 404 |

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

`PUT` reemplaza el cliente completo: los campos opcionales que no se envíen quedan vacíos.

### Exportaciones

- **CSV** (`/api/customers/export/csv`): lista completa ordenada por id, separada por punto y
  coma y codificada en UTF-8 con BOM, para que Excel la abra con las tildes correctas. Columnas:
  `ID;Nombre;Apellido;Email;Teléfono;Dirección`. Se descarga como `clientes.csv`. Los valores que
  contienen `;`, comillas o saltos de línea van entre comillas, y los que empiezan como una fórmula
  de Excel (`=`, `@`…) se prefijan con `'` para evitar inyección de fórmulas.
- **PDF** (`/api/customers/{id}/export/pdf`): ficha de un cliente en A4, con cabecera de color,
  nombre destacado y tabla de datos. Se abre en el navegador (`inline`) como `cliente-{id}.pdf`.
  Si el cliente no existe, devuelve el mismo 404 en JSON que el resto de la API.

### Ejemplos con curl

```bash
# Crear
curl -i -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Pedro","lastName":"Suárez","email":"pedro.suarez@example.com"}'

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

# Exportar todos a CSV
curl -o clientes.csv http://localhost:8080/api/customers/export/csv

# Exportar la ficha de un cliente a PDF
curl -o cliente-1.pdf http://localhost:8080/api/customers/1/export/pdf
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
  "detail": "Customer con id 99 no existe",
  "status": 404,
  "title": "Recurso no encontrado"
}
```

Error de validación: el campo `errors` indica cada campo que falla y su mensaje. Si un campo
incumple varias reglas, los mensajes se separan con `;`.

```json
{
  "detail": "Uno o más campos no son válidos",
  "status": 400,
  "title": "Error de validación",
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
├── services/CustomerExportService.java    Contrato de exportación (CSV y PDF)
├── services/impl/CustomerExportServiceImpl.java  Generación de CSV y PDF
├── repositories/CustomerRepository.java   Acceso a datos (JpaRepository)
├── models/Customer.java                   Entidad JPA (tabla customers)
├── dto/CustomerDto.java                   Record de entrada/salida con validaciones
├── mappers/CustomerMapper.java            Conversión entidad ↔ DTO
└── exceptions/                            Excepciones y manejador global

src/main/resources
├── application.properties                 Configuración (lee el .env)
└── data.sql                               Semilla de 22 clientes

compose.yaml                               PostgreSQL 16 con volumen persistente
.env.example                               Plantilla de variables de entorno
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

## Detener el entorno

```bash
# Ctrl+C en la terminal de la aplicación
docker-compose down   # para PostgreSQL (los datos se conservan en el volumen)
colima stop           # apaga la máquina virtual de Colima
```

## Desarrollo con Claude Code

El proyecto incluye la skill `spring-boot-best-practices` en `.claude/skills/`, que define las
convenciones del curso (estructura por capas, DTOs, mappers y configuración). `CLAUDE.md`
indica cuándo usarla y la regla de commits: mensajes en español, concisos y breves.
