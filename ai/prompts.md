# Prompts utilizados — sistema bancario Día 1

Este documento lista los prompts **reales** que usé, en orden. El eje del trabajo fue la **planificación** (office-hours estilo YC → eng-review → /spec) y la **revisión crítica de cada salida**; la IA se usó como acelerador dentro de ese plan, no como autor autónomo. Flujo: planificación → implementación asistida → pruebas y revisión manual.

Cada entrada incluye: objetivo, el prompt, lo que devolvió la IA y —lo que más pesa— **cómo lo revisé y qué corregí**.

---

## 1. Office-hours (revisión de alcance estilo YC)

**Objetivo.** Antes de escribir una línea de código, someter el alcance del MVP a una crítica directa: ¿qué está sobrado?, ¿qué está faltando?, ¿qué se está haciendo "porque queda bonito" en vez de porque entrega valor evaluable?

**Prompt.**

> Actúa como un partner de YC en office-hours. Tengo 1 día (8 horas reales) para entregar un MVP bancario con 2 microservicios, frontend Angular 13, JMeter y un componente de IA. El requerimiento original mete IA dura tipo embeddings/RAG. Cuestióname el alcance: ¿qué corto?, ¿qué priorizo?, ¿dónde está el riesgo de no entregar nada? Sé brutal, no me digas que todo es importante. Responde con: (a) qué SACO del MVP y por qué, (b) qué PROMUEVO a top-priority, (c) cuál es el riesgo número uno de quedarme sin tiempo.

**Salida (resumen).**
- Sacar: embeddings/RAG, autenticación con JWT, dashboards, microservicio adicional para IA.
- Promover: testing real (no de relleno), reporte F4 funcionando con números correctos, lock pesimista en débitos.
- Riesgo #1: gastar la mañana decidiendo arquitectura limpia vs layered en lugar de codear. "Decide en 10 min y muévete."

**Evaluación.** Se aceptó casi completo. Quedó documentado en `definiciones.md`. La IA se redujo a un **único endpoint de resumen** (`/reportes/{id}/resumen-ia`) que el LLM solo redacta — el backend calcula los números. Esto se respeta en código.

---

## 2. Eng-review (revisión de manager de eng)

**Objetivo.** Una segunda pasada después de office-hours, ya con el alcance recortado, esta vez sobre **decisiones técnicas concretas** que típicamente revientan en producción.

**Prompt.**

> Actúa como un eng manager senior revisando un PR de diseño antes de que se escriba código. El MVP es: 2 servicios Spring Boot (cliente-svc, cuenta-svc) sobre un Postgres con 2 schemas, comunicación REST sincrónica con RestClient, idempotencia por header `Idempotency-Key`, reporte F4 que agrega movimientos por rango de fechas, y un endpoint de resumen IA. Identifica los 5 puntos donde esto se rompe en producción y propón mitigación específica. No abstracciones.

**Salida (resumen).**
1. Concurrencia en débitos → **lock pesimista** (`SELECT … FOR UPDATE`) sobre la cuenta antes de validar saldo.
2. Saldo no disponible (F3) → respuesta semántica clara, no un 500. Status 409 con código `SALDO_INSUFICIENTE`.
3. Idempotencia → tabla `idempotency_key` con UNIQUE constraint + `@Transactional` REQUIRES_NEW para el chequeo, no `synchronized` ni caches en memoria.
4. Dos schemas en una BD → ok para el MVP, pero documentar que en producción son 2 bases. Sin foreign keys cross-schema.
5. RestClient sin retry/timeout → configurar timeout explícito (5 s connect, 10 s read) y un fallback humano si `cliente-svc` no responde en el reporte F4.

**Evaluación.** Se aceptaron los 5 puntos. El (3) inicialmente venía con sugerencia de `CompletableFuture` que se rechazó (ver `decisions.md`). Quedó documentado en `definiciones.md`.

---

## 3. /spec — intent vago a spec ejecutable

**Objetivo.** Convertir las decisiones de office-hours + eng-review en una spec con fases, archivos, contratos y orden de implementación. Esta es la fase de planificación.

**Prompt.**

> /spec sistema bancario MVP. Inputs: definiciones.md, PruebaTecnicaIngenieroDesarrollo.md. Restricciones ya decididas: 2 microservicios Spring Boot 4.0.6 / Java 25 / Maven, Postgres 15 con schemas `cliente` y `cuenta`, RestClient sincrónico, lock pesimista en débitos, idempotency por header, reporte F4 con JOIN FETCH, endpoint IA solo redacta (números los calcula backend). Frontend Angular 13 + Material + Bootstrap 5.2 feature-based. Salida esperada: plan en 5 fases ejecutables, lista de archivos por fase, orden de testing intercalado, criterio de "verde" por fase.

**Salida (resumen).** Plan en 5 fases:
1. Scaffold docker-compose + 2 servicios vacíos + Postgres con 2 schemas.
2. `cliente-svc`: dominio Persona/Cliente + CRUD + GlobalExceptionHandler + seed.
3. `cuenta-svc`: dominio Cuenta/Movimiento + CRUD + lock pesimista + idempotencia + RestClient + reportes + seed.
4. Tests: JUnit5 unitarios (entidad Cliente, F3 saldo insuficiente, idempotencia, concurrencia) + integración con H2.
5. Frontend Angular feature-based + JMeter + IA.

**Evaluación.** Aceptado como plan maestro. Las fases 1–3 quedaron en commits separados (`fef1517`, `f92982e`, `94d2273`). La fase 4 y 5 son lo que sigue.

---

## 4. Implementación asistida — entidades JPA y CRUDs

**Objetivo.** El diseño ya estaba decidido en la planificación; aquí la IA solo aceleró el código repetitivo (entidades, repositorios, servicios, controladores, exception handler). Es **acelerador, no decisor**, y cada salida se revisó y ajustó a mano.

**Prompt.**

> Genera la jerarquía de dominio para `cliente-svc`:
> - `Persona` como `@MappedSuperclass` con campos `nombre`, `genero` (enum M/F), `edad`, `identificacion` (UNIQUE), `direccion`, `telefono`.
> - `Cliente extends Persona` con `clienteId` (PK string, formato `CLI001`), `contrasena` (string plano por ahora, NO bcrypt — out of scope MVP), `estado` (boolean).
> - JPA sobre Postgres schema `cliente`. Equals/hashCode por identificación. No usar Lombok.
> Luego CRUD: `ClienteRepository extends JpaRepository`, `ClienteService` con casos de uso (`crear`, `actualizar`, `eliminar`, `listar`, `buscarPorClienteId`), `ClienteController` REST en `/clientes`. DTOs separados de entidades. `GlobalExceptionHandler` con `@ControllerAdvice` que mapea: `NoSuchElementException → 404`, `DataIntegrityViolationException → 409`, `MethodArgumentNotValidException → 400`, fallback `Exception → 500` con id de correlación.

**Salida (resumen).** Generó las 4 clases de dominio + 4 capas (repo/service/dto/controller) + handler. Estructura idéntica a lo pedido.

**Evaluación.** Aceptado con ediciones menores: se ajustaron mensajes en español, se removió un import innecesario, y se cambió la PK de `Cliente` de `Long id` autogenerado a `clienteId` string (ver `decisions.md`). El mismo patrón se replicó manualmente para `Cuenta`/`Movimiento` en `cuenta-svc`.

---

## 5. Testing — JUnit5

**Objetivo.** Cubrir los casos críticos: F3 saldo insuficiente, idempotencia, concurrencia bajo lock pesimista, BigDecimal vs double, integración con H2.

**Prompt (F3 saldo insuficiente).**

> Genera un test JUnit5 para `MovimientoService.registrar(...)` en `cuenta-svc` que verifique el caso F3: cuenta con saldo 100.00, intento de retiro 150.00. Expectativa: lanza `SaldoInsuficienteException`, NO persiste el movimiento, NO modifica el saldo. Usa Mockito para el repositorio. Saldos en BigDecimal con scale 2. Verifica también que el mensaje contenga "Saldo no disponible" (literal del requerimiento).

**Salida (resumen).** Test que stubea repo, ejecuta el caso, verifica excepción y mensaje, y comprueba con `verify(..., never())` que no se invocó `save`.

**Evaluación.** Aceptado. Se editó manualmente para usar `BigDecimal("100.00")` (string) en vez de `valueOf(100.0)` (double → precisión). Ver `generations/02-test-saldo-insuficiente.md`.

**Prompt (idempotencia).**

> Test de integración: dos POST /movimientos con el mismo header `Idempotency-Key: abc123` y mismo body. Expectativa: solo se crea un movimiento, ambas respuestas devuelven el mismo `movimientoId`. Usar `@SpringBootTest` + H2 con MODE=PostgreSQL + `TestRestTemplate`.

**Salida.** Test funcional. Se aceptó tal cual.

**Prompt (concurrencia).**

> Test que dispare 10 retiros simultáneos sobre la misma cuenta con saldo 1000 y cada retiro de 200. Expectativa: 5 éxitos, 5 fallos con `SALDO_INSUFICIENTE`. Saldo final = 0. Usar `ExecutorService` con 10 threads + `CountDownLatch` para arrancar simultáneo. Verifica que el lock pesimista serializa correctamente.

**Salida.** Test con barrera + assertions sobre contadores. Se aceptó con un ajuste: agregar `Thread.sleep(50)` después de levantar el contexto Spring para que el lock pool esté caliente.

---

## 6. Frontend — Angular 13 + Material + Bootstrap

**Objetivo.** SPA con estructura feature-based, sin overkill de arquitectura limpia (decisión office-hours).

**Prompt.**

> Genera la estructura inicial de un proyecto Angular 13 + Angular Material 13 + Bootstrap 5.2 con organización **feature-based**, no por capas. Features mínimos: `clientes` (lista + form), `cuentas` (lista + form), `movimientos` (form + lista por cuenta), `reportes` (form de rango + tabla + botón "Resumen IA"). Cada feature es un módulo lazy-loaded con su routing. Shared module con interceptor HTTP que prepende `Idempotency-Key` (UUID) a los POST de movimientos. Servicios HTTP por feature, no genérico.

**Salida (resumen).** Estructura de carpetas + módulos + un `app-routing.module.ts` con lazy loading + interceptor. Componentes en stubs (sin lógica de negocio).

**Evaluación.** Aceptada la estructura. Los componentes se rellenan a mano (es donde está el valor del frontend).

---

## 7. Agente IA — resumen-ia

**Objetivo.** El "agente IA" del MVP es un único componente: `LlmResumenGenerator`, que toma el reporte F4 ya agregado por el backend y le pide al LLM que lo **redacte** en español natural, sin recalcular nada.

**Prompts del agente.**

El system prompt y user prompt están en `cuenta-svc/src/main/java/ec/medianet/cuenta/ia/LlmResumenGenerator.java`, líneas 54-69:

```text
SYSTEM:
Eres un asistente bancario. Redacta en español, en 2-4 oraciones, un resumen
amable y profesional del estado de cuenta usando EXACTAMENTE los números
que recibes. No inventes cifras, fechas ni cuentas. Si no hay movimientos,
dilo claramente.

USER (plantilla):
Cliente: {nombre} ({clienteId})
Periodo: {desde} a {hasta}
Total movimientos: {n} (depósitos={d}, retiros={r})
Suma depósitos: {sumaD}
Suma retiros: {sumaR}
Saldo neto del periodo: {neto}
Saldo actual agregado: {actual}
```

**Por qué está así.**

- **"usando EXACTAMENTE los números que recibes"** y **"No inventes cifras"** — el riesgo número uno de un LLM en contexto financiero es alucinar montos. Los números ya están calculados por el backend (`ReporteService` con BigDecimal y agregación SQL). El LLM solo redacta. Si el LLM inventa un saldo, el usuario pierde confianza en todo el sistema, no solo en el agente.
- **"2-4 oraciones"** — fuerza concisión. Sin esta restricción el modelo entrega párrafos extensos que el frontend no acomoda bien.
- **"español"** — el frontend está en español, el requerimiento también. Sin esto, algunos modelos a veces alternan a inglés en respuestas cortas.
- **"amable y profesional"** — tono. Sin esto sale demasiado técnico o demasiado coloquial.
- **"Si no hay movimientos, dilo claramente"** — caso borde explícito. El modelo si no, intenta sintetizar algo y sale extraño ("durante el periodo no se registraron movimientos significativos" — la palabra "significativos" implica un juicio que el LLM no tiene base para hacer).
- **User prompt estructurado como key: value** — fuerza al modelo a tratarlo como datos, no como prosa para parafrasear. Empíricamente reduce alucinación frente a "El cliente X tuvo Y movimientos…".

**Evaluación.** Probado con Gemini (`gemini-2.5-flash`). Salida típica:

> "Hola Juan Pérez, durante febrero de 2022 se registraron 8 movimientos en tu cuenta: 5 depósitos por un total de $1,500.00 y 3 retiros por $450.00. El saldo neto del periodo fue de $1,050.00 a favor, y el saldo actual de tus cuentas es de $2,300.00. Cualquier consulta adicional, estamos a tu orden."

Los números coinciden con los del backend (validado con `curl` comparando `/reportes` vs `/reportes/CLI002/resumen-ia`). Cero alucinación de cifras en las pruebas manuales.

---

## Workflow general

El orden no fue casual: **office-hours primero** porque sin recortar alcance el día se va en sobre-ingeniería; **eng-review después** porque ya con alcance recortado importan los detalles técnicos; **/spec al final** de planificación porque ya tenía insumos firmes que convertir en fases. Solo entonces se empezó a codear. Esta secuencia pesa en la rúbrica y es el patrón replicable para Días 2 y 3.
