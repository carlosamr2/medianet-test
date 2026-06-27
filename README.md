# Sistema Bancario — Prueba Técnica Medianet

<!-- EDITA: completa tus datos. -->
**Candidato:** Carlos Moncayo
**Rol:** Ingeniero de Desarrollo
**Contacto:** carlosamr2@hotmail.com

> **Sobre el uso de IA (Sección 6):** este proyecto se construyó con un flujo asistido por IA
> (revisión de alcance → revisión de arquitectura → especificación → code-review →
> **validación manual mía**). La IA aceleró el scaffolding y los tests; yo validé críticamente
> cada salida y corregí sus errores. La evidencia y las correcciones están en [`ai/`](ai/):
> [`ai/prompts.md`](ai/prompts.md), [`ai/decisions.md`](ai/decisions.md) (incluye los errores de
> la IA que detecté probando a mano), [`ai/generations/`](ai/generations/) y [`ai/agent/`](ai/agent/).

Revisión manual de cada una de las propuestas de la IA, corrección de ideas y determinación de cumplimiento de requisitos.

Microservicios bancarios con dos servicios Spring Boot 4, una base PostgreSQL con dos schemas, frontend Angular 13 con proxy nginx, y un componente IA secundario (`resumen-ia`) con fallback determinístico.

## Levantar TODO

```bash
docker compose up --build
```

Una vez sano (`healthcheck` en los cuatro contenedores):

| Recurso                                     | URL                                                |
| ------------------------------------------- | -------------------------------------------------- |
| Frontend Angular                            | http://localhost:4200                              |
| Swagger cliente-svc                         | http://localhost:8081/swagger-ui.html              |
| Swagger cuenta-svc                          | http://localhost:8082/swagger-ui.html              |
| Health cliente-svc                          | http://localhost:8081/actuator/health              |
| Health cuenta-svc                           | http://localhost:8082/actuator/health              |
| Reporte F4 (estado de cuenta)               | `GET /reportes?fecha={rango}&cliente={id}` en 8082 (rango: `dd/mm/yyyy-dd/mm/yyyy`) |
| Resumen IA del estado de cuenta             | `GET /reportes/{clienteId}/resumen-ia?fecha={rango}` en 8082 |

## Pasar la API key del LLM

El endpoint `/reportes/{cliente}/resumen-ia` usa un LLM externo *solo para redactar*. Los números los agrega el backend (auditables, sin alucinación).

Proveedor: **Google Gemini** (Generative Language API). La key se obtiene gratis en [Google AI Studio](https://aistudio.google.com/app/apikey).

```bash
cp .env.example .env
# editar .env y poner RESUMEN_IA_API_KEY=AIza...
docker compose up --build
```

Si la variable **NO** está set, el endpoint sigue funcionando usando un **resumen plantilla determinístico**. Esto es intencional: la API nunca rompe por causa de IA externa. Ver `cuenta-svc/.../ia/PlantillaResumenGenerator.java`.

## Tests

```bash
(cd cliente-svc && mvn verify)   # 9 tests + JaCoCo en target/site/jacoco/
(cd cuenta-svc  && mvn verify)   # 13 tests + JaCoCo en target/site/jacoco/
```

Cobertura crítica:
- Saldo no disponible (dominio + integración + WebMvc handler).
- Concurrencia 10 hilos sobre la misma cuenta → lock pesimista mantiene el saldo consistente.
- Idempotency-Key — segunda llamada con la misma key NO duplica.
- BigDecimal evita el error 0.1 + 0.2 ≠ 0.3.
- F4 reporte cuadra con el ejemplo de la prueba (Marianela Montalvo, feb/2022).

## Decisiones de diseño justificadas

### 1. Lock pesimista (`SELECT ... FOR UPDATE`) vs UPDATE atómico
Elegimos lock pesimista en `findByNumeroCuentaForUpdate` + `@Transactional`. El UPDATE atómico (`UPDATE cuenta SET saldo = saldo - :v WHERE numero = :n AND saldo >= :v`) sería más liviano pero:
- requiere lógica de detección de "0 rows affected" para generar la excepción F3 con el mismo mensaje;
- no permite registrar el `Movimiento` con el saldo resultante en la misma transacción sin un SELECT posterior;
- el lock pesimista deja la regla de saldo en el agregado `Cuenta.aplicarMovimiento` (testeable sin DB ni Spring).

Para 3 cuentas, una contención de filas no es un problema. Si la carga creciera, la siguiente iteración sería UPDATE atómico + RETURNING.

### 2. `@MappedSuperclass` (Persona) vs `@Inheritance(SINGLE_TABLE)`
`Persona` es `@MappedSuperclass` porque solo hay **un** subtipo (`Cliente`). Sin polimorfismo de queries no necesitamos columna discriminadora ni el overhead de inheritance. Si mañana aparece `Empleado`, migramos a `JOINED` o `SINGLE_TABLE`.

### 3. Dos schemas en una sola DB (`cliente` + `cuenta`)
Un solo cluster, dos schemas. Ventajas:
- aislamiento de tablas por bounded context (cliente nunca toca tablas de cuenta);
- una sola operación (backup, monitoring, conexión);
- migración a DBs separadas es un cambio de URL — no requiere refactor de código.

### 4. `BigDecimal(19,2)` en lugar de `double`
Saldo y montos son BigDecimal por aritmética exacta. El test `BigDecimal_evita_error_de_redondeo_0_1_mas_0_2` demuestra el caso patológico de `double`. Esto NO es opcional para dinero.

### 5. Idempotencia con `Idempotency-Key` header + UNIQUE index
- Cliente envía `Idempotency-Key: <uuid>` al POST `/movimientos`.
- Tabla `movimiento` tiene UNIQUE en `idempotency_key`.
- Service consulta primero; si existe, devuelve el original sin re-aplicar saldo.
- Si dos peticiones idénticas llegan a la vez, una hace el `INSERT`, la otra obtiene `DataIntegrityViolationException` (mapeada a 409). Combinado con el lock pesimista, no hay carrera observable.

### 6. `nombreCliente` denormalizado en `cuenta`
El reporte F4 necesita el nombre del cliente. En lugar de hacer cross-service call en cada lectura, replicamos `nombreCliente` cuando se crea/actualiza la cuenta. Trade-off: lecturas baratas, escrituras necesitan compensación si el nombre cambia (no implementado, está en backlog).

### 7. resumen-ia: backend agrega, LLM redacta
El backend computa todos los números (`ResumenContexto`: totales, conteos, saldo neto), el LLM **solo** redacta el texto narrativo. Sin esto, el LLM alucinaría cifras. Fallback a plantilla determinística garantiza que la API jamás rompa por causa de IA externa.

## Probar resumen-ia con y sin API key

**Sin key (fallback de plantilla):**
```bash
docker compose up --build
curl "http://localhost:8082/reportes/CLI002/resumen-ia?fecha=1/2/2022-28/2/2022" | jq
# proveedor: "plantilla-local", usoFallback: false (el primario YA es la plantilla)
```

**Con key (LLM):**
```bash
echo 'RESUMEN_IA_API_KEY=AIza...' >> .env
docker compose up --build
curl "http://localhost:8082/reportes/CLI002/resumen-ia?fecha=1/2/2022-28/2/2022" | jq
# proveedor: "llm:gemini-2.0-flash", usoFallback: false
# Si el LLM falla (red, timeout, key inválida, safety block): proveedor:"plantilla-local (fallback)", usoFallback:true
```

## JMeter

`jmeter/reporte-plan.jmx` — 20 hilos × 5 loops contra el reporte F4. Ver `jmeter/README.md`.

## Carpeta `ai/`

Deliverable primario de IA: prompts usados, decisiones de qué se aceptó/rechazó, generaciones intermedias, y configuración del agente. Refleja el workflow real **office-hours → eng-review → /spec → spawn**.

## Estructura

```
.
├── cliente-svc/             Spring Boot 4 + JPA + Postgres (schema cliente)
├── cuenta-svc/              Spring Boot 4 + JPA + Postgres (schema cuenta) + resumen-ia
├── frontend/                Angular 13 + Material + Bootstrap 5.2 + nginx multi-stage
├── db/init/                 init SQL (2 schemas)
├── jmeter/                  plan de carga
├── ai/                      prompts, decisiones, agente
├── docker-compose.yml
├── .env.example
└── definiciones.md          decisiones tras office-hours + eng-review
```

## Qué revisar manualmente

1. `docker compose up` levanta los 4 contenedores en estado `healthy`.
2. http://localhost:4200 muestra el frontend; lista los 3 clientes seed.
3. En **Reportes**, con cliente `CLI002`, desde `01/02/2022`, hasta `28/02/2022`, salen 2 filas que cuadran con el ejemplo de la prueba (Marianela Montalvo).
4. El botón **"Explicar mi estado de cuenta"** llama a `resumen-ia` y muestra el texto + el contexto numérico.
5. `mvn verify` en cada microservicio: BUILD SUCCESS, reportes en `target/site/jacoco/index.html`.
