# transfer

Plataforma bancaria de Bankx posee dos microservicios Spring Boot. 
Cada microservicio tiene su propio esquema MySQL y se comunican de forma asíncrona con RabbitMQ.

| Componente | Puerto | Responsabilidad |
|---|---|---|
| customer-service | 8081 | Personas y clientes (esquema `customer_db`) |
| account-service | 8082 | Cuentas y movimientos (esquema `account_db`) |
| MySQL 8.4 | 3307 | Esquemas `customer_db` y `account_db` |
| RabbitMQ 4 | 5672 (AMQP) / 15672 (consola web) | Eventos de clientes (`transfer.customer.events`) |

**Stack de Tecnologías**: 
- Java 25 
- Spring Boot 4.1.3 
- Maven 
- Spring Data JPA 
- Liquibase 
- Spring AMQP
- springdoc-openapi (Swagger)
- BCrypt
---

## 1. Requisitos previos

Tener instalado:

- **Docker Desktop** (Windows/Mac) o **Docker Engine + Docker Compose v2** (Linux).
  - Verifica con `docker --version` y `docker compose version`.
- **Git**.

Tener estos puertos deben estar libres: 
- **3307, 5672, 15672, 8081 y 8082**.

---

## 2. Obtener el código

```bash
git clone https://github.com/dannysenju/bankx.git transfer
cd transfer
```

---

## 3. Configurar variables (opcional)

Valores por defecto:

| Variable | Valor por defecto | Uso |
|---|---|---|
| `DB_USERNAME` | `transfer` | Usuario de MySQL |
| `DB_PASSWORD` | `transfer` | Contraseña de MySQL |
| `DB_ROOT_PASSWORD` | `root` | Contraseña root de MySQL |
| `MYSQL_HOST_PORT` | `3307` | Puerto de MySQL en tu máquina |
| `RABBITMQ_USERNAME` | `transfer` | Usuario de RabbitMQ |
| `RABBITMQ_PASSWORD` | `transfer` | Contraseña de RabbitMQ |

Para cambiarlos, copiar el archivo de ejemplo y edítarlo:

```bash
# Linux / Mac
cp .env.example .env

# Windows PowerShell
Copy-Item .env.example .env
```

---

## 4. Levantar todo

1. Abrir Docker Desktop.
2. Desde la raíz del proyecto, Ejecutar:

   ```bash
   docker compose up -d --build
   ```
3. Revisar el estado de los contenedores:

   ```bash
   docker compose ps
   ```
    ver los cuatro contenedores: `transfer-mysql` y `transfer-rabbitmq` en estado `healthy`, y `transfer-customer-service` y `transfer-account-service` en estado `running`.

---

## 5. Verificar que funciona los servicios

1. Revisar la salud de cada servicio. Los dos deben responder `{"status":"UP"}`:

   ```bash
   curl http://localhost:8081/api/actuator/health
   curl http://localhost:8082/api/actuator/health
   ```
2. Abrir Swagger en el navegador:
   - customer-service: http://localhost:8081/api/swagger-ui.html
   - account-service: http://localhost:8082/api/swagger-ui.html

3. Abrir la consola de RabbitMQ en http://localhost:15672 (usuario `transfer`, contraseña `transfer`).
   - En la pestaña **Queues** deben aparecer `account.customer-events` y `account.customer-events.dlq`.

4. Conéctarse a MySQL (opcional) con DBeaver, MySQL Workbench u otro cliente:
   - Host: `localhost`
   - Puerto: `3307`
   - Base de datos: `customer_db` (customer-service) o `account_db` (account-service)
   - Usuario y contraseña: `transfer` / `transfer`

---

## 6. Códigos de error

Todos los errores de las APIs tienen el mismo formato JSON:

```json
{
  "code": "ACC-1003",
  "message": "Client is inactive",
  "status": 422,
  "path": "/cuentas/8900000001",
  "timestamp": "2026-12-05T22:38:16.235Z"
}
```

Cuando el error viene de una validación, la respuesta incluye además `violations`, con el campo y el motivo:

```json
"violations": [
  { "field": "identification", "message": "must contain between 6 and 20 digits" }
]
```

Los códigos de customer-service empiezan con `CUS` y los de account-service con `ACC`. Los que terminan en `0xxx` son generales y los que terminan en `1xxx` son de negocio.

### Generales (los dos servicios)

| Código | HTTP | Mensaje | Cuándo ocurre |
|---|---|---|---|
| `CUS-0001` / `ACC-0001` | 400 | The request contains invalid fields | Un campo no cumple su validación, un enum tiene un valor que no existe o el `sort` usa un campo desconocido |
| `CUS-0002` / `ACC-0002` | 400 | The request body is malformed or unreadable | El JSON está mal formado |
| `CUS-0003` / `ACC-0003` | 404 | The requested resource was not found | La URL no existe |
| `CUS-0004` / `ACC-0004` | 405 | The HTTP method is not supported for this resource | Por ejemplo, `DELETE /cuentas/{accountNumber}` |
| `CUS-0005` / `ACC-0005` | 409 | The request conflicts with existing data | La base rechazó el cambio por un dato duplicado o una restricción |
| `ACC-0006` | 409 | The resource was modified by another request, please retry | Otra petición modificó la misma cuenta al mismo tiempo, o no se pudo obtener el bloqueo de la cuenta |
| `CUS-9999` / `ACC-9999` | 500 | An unexpected error occurred | Error no controlado. El detalle queda en los logs del servicio |

### customer-service

| Código | HTTP | Mensaje | Cuándo ocurre |
|---|---|---|---|
| `CUS-1001` | 404 | Client not found | El `clientId` no existe |
| `CUS-1002` | 409 | Client already exists | Ya existe un cliente con esa identificación |

### account-service

| Código | HTTP | Mensaje | Cuándo ocurre |
|---|---|---|---|
| `ACC-1001` | 404 | Account not found | El número de cuenta no existe |
| `ACC-1002` | 404 | Client not found | El cliente no existe en account-service. Si se acaba de crear, el evento puede tardar unos segundos en llegar |
| `ACC-1003` | 422 | Client is inactive | Se intenta crear o activar una cuenta de un cliente inactivo |
| `ACC-1004` | 404 | Movement not found | El id del movimiento no existe |
| `ACC-1005` | 409 | No account numbers available for this account type | Se agotaron los números de cuenta de ese tipo (99.999.999 por tipo) |
| `ACC-2001` | 422 | Saldo no disponible | El saldo disponible no alcanza para el débito |
| `ACC-2002` | 400 | Amount must not be zero and its sign must match the movement type | El monto es 0 o su signo no corresponde al tipo, por ejemplo un `DEPOSIT` negativo |
| `ACC-2003` | 400 | Counterparty account number is required for P2P movements | Una `P2P` sin `counterpartyAccountNumber` |
| `ACC-2004` | 400 | External bank code and account number are required for external transfers | Un `EXTERNAL_TRANSFER` sin `externalBankCode` o `externalAccountNumber` |
| `ACC-2005` | 400 | Source and destination accounts must be different | Una `P2P` hacia la misma cuenta |
| `ACC-2006` | 422 | Account is inactive | Un movimiento sobre una cuenta inactiva |
| `ACC-2007` | 409 | Idempotency key was already used with a different request | Se repite un `Idempotency-Key` con datos distintos |
| `ACC-2008` | 400 | The request contains fields that are not allowed for this movement type | Por ejemplo, datos de otro banco en un `DEPOSIT` |
| `ACC-3001` | 400 | Start date must not be after end date | En `POST /api/reportes`, `startDate` es posterior a `endDate` |
| `ACC-3002` | 400 | Date range exceeds the maximum allowed days | El rango del reporte supera 366 días |

---

## 7. Ver logs

```bash
docker compose logs -f customer-service
docker compose logs -f account-service
```

---

## 8. Ejecutar las pruebas

Las pruebas corren dentro de un contenedor con Java 25 y Maven. 

Ejecutar el comando desde la raíz del proyecto:

```bash
# Linux / Mac
docker run --rm -v "$PWD:/workspace" -v transfer-m2:/root/.m2 -w /workspace maven:3.9-eclipse-temurin-25 mvn -B verify

# Windows PowerShell
docker run --rm -v "${PWD}:/workspace" -v transfer-m2:/root/.m2 -w /workspace maven:3.9-eclipse-temurin-25 mvn -B verify
```

Si todo está bien, al final aparece `BUILD SUCCESS`. 
El volumen `transfer-m2` guarda las dependencias para que las siguientes ejecuciones sean más rápidas.
Si se tiene Java 25 y Maven instalados, también se puede ejecutar `mvn verify` directamente.

### Prueba de integración

`account-service` tiene una prueba de integración, `MovementFlowIT`. Usa Testcontainers para levantar un MySQL 8.4 y un RabbitMQ reales en contenedores temporales, y recorre el flujo completo:

1. Publica en RabbitMQ un evento `CLIENT_CREATED` y espera a que el cliente llegue a `account_db`.
2. Crea una cuenta de ahorros por `POST /api/cuentas`.
3. Registra un depósito y un retiro por `POST /api/movimientos` y valida el saldo.
4. Intenta un retiro sin saldo suficiente y valida el error `ACC-2001 Saldo no disponible`.
5. Envía 10 retiros simultáneos y valida que el saldo nunca queda negativo (bloqueo pesimista).

Para que la prueba pueda crear sus contenedores, hay que darle acceso a Docker. Ejecutar desde la raíz del proyecto:

```bash
# Linux / Mac
docker run --rm -v /var/run/docker.sock:/var/run/docker.sock -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -v "$PWD:/workspace" -v transfer-m2:/root/.m2 -w /workspace maven:3.9-eclipse-temurin-25 mvn -B verify

# Windows PowerShell
docker run --rm -v /var/run/docker.sock:/var/run/docker.sock -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -v "${PWD}:/workspace" -v transfer-m2:/root/.m2 -w /workspace maven:3.9-eclipse-temurin-25 mvn -B verify
```

La prueba tarda alrededor de un minuto. Con el comando de pruebas unitarias, que no tiene acceso a Docker, la prueba de integración aparece como `Skipped` y el build termina bien.

---

## 9. Detener el entorno

```bash
# Detener y eliminar los contenedores. Los datos de MySQL se conservan.
docker compose down

# Detener TODOS LOS CONTENEDORES y BORRA los datos de MySQL. La próxima vez se vuelven a crear los esquemas y Liquibase vuelve a crear las tablas y los datos iniciales.
docker compose down -v

# detener solo los microservicios
docker compose stop customer-service account-service
# reiniciar
docker compose up -d --build customer-service account-service
```

---

## 10. Repositorio

Código fuente: [https://github.com/dannysenju/bankx](https://github.com/dannysenju/bankx)

```bash
git clone https://github.com/dannysenju/bankx.git transfer
```

---

## 11. Problemas comunes

| Síntoma | Causa | Solución |
|---|---|---|
| `failed to connect to the docker API` | Docker Desktop no está abierto | Ábrelo y espera a que termine de iniciar |
| `ports are not available ... 3307` | Otro programa usa el puerto 3307 | Crea `.env` con otro `MYSQL_HOST_PORT`, por ejemplo `3308` |
| `ports are not available` en 8081, 8082, 5672 o 15672 | Otro programa usa ese puerto | Detén ese programa o el contenedor que lo usa (`docker ps`) |
| Un servicio no responde en `/actuator/health` | Todavía está arrancando o falló | Espera unos segundos y revisa `docker compose logs <servicio>` |
| Cambiaste credenciales en `.env` y MySQL no acepta la conexión | MySQL guardó las credenciales en su volumen la primera vez | Ejecuta `docker compose down -v` y vuelve a levantar todo (esto borra los datos) |
| Un servicio falla con `Unknown database 'customer_db'` o `'account_db'` | El volumen de MySQL se creó antes de existir el script de esquemas | Ejecuta `docker compose down -v` y vuelve a levantar todo (esto borra los datos) |
