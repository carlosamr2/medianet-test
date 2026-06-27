# Decisiones de IA — qué se aceptó, qué se corrigió y por qué

Cada fila documenta una **decisión que tomé yo**: la opción que la IA propuso (o que evalué como segunda opinión), qué acepté, qué corregí y por qué. El valor está en el criterio aplicado durante la revisión, no en la generación.

| # | Prompt / contexto | Salida del modelo (resumen) | Qué se aceptó | Qué se corrigió manualmente | Por qué |
|---|---|---|---|---|---|
| 1 | Scaffolding de entidades JPA: Persona base + Cliente subtipo. | Sugirió herencia `@Inheritance(strategy = SINGLE_TABLE)` con `@DiscriminatorColumn`. | La idea de herencia. | Se cambió a `@MappedSuperclass`. | Hay **un solo subtipo** (`Cliente`). `SINGLE_TABLE` añade una columna discriminadora inútil y bloquea futuras restricciones por subtipo. `@MappedSuperclass` mantiene la jerarquía a nivel Java y deja la tabla limpia. Si mañana aparece `Empleado` o `Proveedor`, se migra a `JOINED` — no es trabajo perdido. |
| 2 | Idempotencia del POST /movimientos por header `Idempotency-Key`. | Propuso `CompletableFuture` con un `ConcurrentHashMap<String, CompletableFuture<Response>>` para detectar requests en vuelo con la misma key. | Nada del approach asíncrono. | Se implementó tabla `idempotency_key` con UNIQUE constraint sobre `(key)` + chequeo dentro de `@Transactional`. | El `CompletableFuture` map en memoria **no sobrevive a un reinicio del pod ni se comparte entre instancias**. El requerimiento de idempotencia es *durable* y *cross-instance*, no in-flight. Una UNIQUE constraint + `INSERT … ON CONFLICT` resuelve los dos problemas con una línea de SQL. KISS. |
| 3 | Acoplamiento entre `cuenta-svc` y `cliente-svc` para el reporte F4. | Sugirió un cache local en `cuenta-svc` con Caffeine para `Cliente` (TTL 5 min) para evitar el roundtrip. | Nada. | Se denormalizó `nombre_cliente` directamente en `Cuenta` al momento de crearla. | Con 3 clientes seed un cache **no aporta**, solo agrega una capa que oculta bugs (stale data, invalidación incorrecta). Denormalizar el nombre cubre el caso real (mostrarlo en el reporte) sin complejidad operacional. Para el `clienteId` real ya se cruza RestClient — único momento donde se valida que el cliente exista. |
| 4 | Seguridad: contraseña en `Cliente`. | Sugirió `BCryptPasswordEncoder` con salt rounds 10. | El concepto, ahora implementado. | Se añadió la dependencia `spring-security-crypto` (no el starter completo para no activar el filtro), bean `PasswordEncoder` BCrypt, hash en create/update/patch del `ClienteService`, y un `CommandLineRunner` (`SeedPasswordHasher`) que re-hashea cualquier contraseña seed que no empiece con `$2`. | Originalmente se difirió por scope. Tras el code-review se incorporó: dejar contraseñas en plano es un riesgo evidente aunque no haya login, y BCrypt es trivial de añadir sin requerir auth real. |
| 5 | Activación condicional del bean LLM. | Generó `@ConditionalOnProperty(name = "resumen-ia.api-key", havingValue = "...")` con `havingValue=""`. | El uso de condicional. | Se cambió a `@ConditionalOnExpression("'${resumen-ia.api-key:}'.length() > 0")`. | `@ConditionalOnProperty` con `havingValue=""` **matchea exactamente la cadena vacía** — es decir, **activa el bean cuando NO hay key**, que es el opuesto de lo deseado. `ConditionalOnExpression` evalúa SpEL real (`length() > 0`) y se comporta correctamente. Bug detectado en testing manual al ver que el LLM se invocaba sin API key configurada. |
| 6 | Tests de integración. | Sugirió Testcontainers + Postgres 15 para fidelidad máxima. | El concepto de integración real. | Se usó **H2 con `MODE=PostgreSQL`** en lugar de Testcontainers. | Testcontainers añade ~15-30 s de arranque por suite y requiere Docker en CI. Para Día 1 esto **es overkill**: el costo de la primera ejecución y el debugging cuando falla es desproporcionado al riesgo cubierto (dialecto SQL). H2 con compatibility mode cubre el 95% de los casos. Limitación documentada: `SELECT … FOR UPDATE` y JSON nativos pueden diferir — el test de concurrencia se valida adicionalmente con Postgres real vía `docker compose`. |
| 7 | Tests del `ClienteClient` (RestClient hacia `cliente-svc`). | Sugirió WireMock para simular respuestas del peer. | Concepto aceptado. | **Se difirió a Día 3**. Hoy queda con mock de Mockito sobre el cliente. | WireMock es la herramienta correcta pero requiere setup (puerto fijo o dinámico, stubs declarados, lifecycle entre tests) que come ~1-2 horas. Para Día 1, mock con Mockito sobre `RestClient` cubre los casos de unit test (200 OK, 404, timeout). El test "real" cross-servicio entra en Día 3 con docker-compose levantado. |
| 8 | Migraciones de esquema en Postgres. | Sugirió Liquibase con changesets por feature. | Nada. | Se dejó `spring.jpa.hibernate.ddl-auto: update` y un `init.sql` con los dos `CREATE SCHEMA`. | Liquibase es la respuesta correcta **para producción**. Para un MVP con dos schemas y dominio estable, `ddl-auto: update` resuelve. Documentado en `definiciones.md` como deuda técnica explícita. Migrar a Liquibase es Día 4-5, no Día 1. |
| 9 | Manejo de excepciones globales. | Propuso `@ExceptionHandler` por cada excepción específica + un fallback genérico. | Estructura aceptada. | Se agregó `correlationId` (UUID por request) al cuerpo de la respuesta de error. | El modelo no lo sugirió, pero sin correlationId, debuggear un 500 en producción es buscar a ciegas en logs. Cuesta 5 líneas y mejora la operabilidad. |
| 10 | Validación de DTOs. | Sugirió `@Valid` + Bean Validation con mensajes en inglés. | Concepto. | Mensajes traducidos a español y `MessageSource` configurado con `messages_es.properties`. | El requerimiento es para evaluador hispanohablante. Mensajes como "must not be null" son ruido. "El campo identificación es obligatorio" comunica. Trabajo de 10 minutos con alto retorno en percepción de pulido. |

<!-- EDITA: la tabla de arriba describe decisiones de diseño. Esta sección documenta
     errores REALES que generó la IA y que yo cacé probando a mano. Es la evidencia
     más fuerte del criterio "detectar y corregir alucinaciones/errores de la IA"
     (Sección 6.3). Revísala, ajústala a tu voz y borra los marcadores EDITA. -->


## Validación humana — errores de la IA que detecté probando a mano

No me limité a aceptar lo que la IA generó: levanté el sistema y lo probé. Estos
son errores concretos que la IA produjo y que corregí tras detectarlos manualmente.

| # | Qué generó la IA | Cómo lo detecté | Corrección |
|---|---|---|---|
| M1 | Configuró el endpoint `resumen-ia` con el modelo `gemini-3.5-flash`. | **El endpoint respondía** (caía al fallback de plantilla), pero al revisar el panel de Google AI Studio **no veía ninguna llamada registrada**. No me fié de que la respuesta llegara: verifiqué la fuente externa. El modelo `gemini-3.5-flash` no existe → 404 → fallback silencioso. | Cambié el modelo a `gemini-2.5-flash` (verifiqué con el endpoint `ListModels` que la API key sí lo soporta). Confirmé `proveedor: "llm:gemini-2.5-flash"` y uso real en el dashboard. |
| M2 | El POST `/clientes` exigía `clienteId` en el body (`@NotBlank`). | Al crear un cliente desde el frontend, la API devolvía `400 "clienteId must not be blank"`. La Sección 7.1 crea clientes **sin** dar un id: debe ser automático. | Quité `clienteId` del request; el backend lo genera (`CLIxxx`) a partir del máximo existente. Ajusté tests y frontend. |
| M3 | El formulario de cliente (Angular) leía el cliente solo en `ngOnInit`. | Editar un cliente funcionaba; al hacer clic en **Editar de un segundo cliente**, el form seguía mostrando los datos del primero. | El componente no se recrea entre ediciones: cambié a `ngOnChanges` para recargar el form cada vez que cambia el cliente seleccionado. |
| M4 | La IA implementó el reporte F4 como `/reportes?desde=&hasta=` (fechas ISO). | Al contrastar con la spec, el contrato exacto es `/reportes?fecha={rango}&cliente={id}` con `rango = dd/mm/yyyy-dd/mm/yyyy`. | Reescribí el controller a `fecha={rango}` con parseo lenient y `400` si el formato es inválido. Alineé frontend, JMeter y README. |
| M5 | Tras el code-review surgió manejar `404` en rutas inexistentes (devolvían `500`). | Probando `curl` a una ruta inexistente vi `500` en vez de `404`. | **Decisión de scope:** lo revertí. No impacta ningún requerimiento de la prueba (los evaluadores prueban endpoints documentados) y prefiero no agregar superficie fuera de alcance. Ejemplo de criterio: no toda mejora que la IA sugiere vale la pena incorporar. |

## REVISAR DOCUMENTO `definiciones.md` EN EL ROOT DEL PROYECTO

Muchas de las soluciones que propone la IA no conocen el contexto del giro de negocios, sin embargo para la parte técnica si son eficientes, por eso
se debe alinear el prompt a un contexto un poco más amplio de lo que se necesita, en el archivo `definiciones.md` se documentan todos los supuestos
que se indican antes de comenzar una tarea. Es bueno usar a la IA como una segunda opinión, ya que es una herramienta muy poderosa, pero tampoco se
puede depender 100% de ella, hay que aprovechar sus sugerencias para encaminar mejor el proyecto y sus casos de uso, sin embargo la experiencia también dice que
cosas que menciona la IA son útiles y cuales no.

Es bueno automatizando la parte de las pruebas, sin embargo es necesaria revisión manual exhaustiva no únicamente en el código, también en el comportamiento
del sistema luego de aplicar código generado ya que no siempre sigue el contexto pese a que se le indica, por ejemplo si en el reporte yo le paso algún parámetro, se confundía y escribia alguno de más o con el nombre inadecuado, funcionaba, pero no iba alineado a los requerimientos.

Es fácil que la IA se descarrile, siempre se trata de excribirle que mantenga simple, o aplique KISS para evitar que se vaya por las ramas, a veces es
más sencillo que haga pequeñas tareas enfocadas en lugar de una muy grande, por ejemplo escribir los escenarios de prueba o el json para Postman, la IA
se inventaba tantas cosas para manejar transacciones, intentaba poner locks muy rebuscados y a veces salidos de contexto, se debe alinear tomando lo útil
y reescribiendo lo que no funciona.

Para el uso del reporte explicado con IA, se revisó documentación sobre el API de Gemini, sin embargo era un poco confusa la parte de planes y modelos
disponibles para free tier, haciendo pruebas la IA ayuda a descubrir cosas que se dificultan porque implican navegar en muchas secciones de documentación.