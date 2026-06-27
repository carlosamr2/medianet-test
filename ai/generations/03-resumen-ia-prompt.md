# Generación 03 — Prompts del agente IA (LlmResumenGenerator)

Copia exacta del system prompt y user prompt usados por `LlmResumenGenerator.java` (líneas 54-69) + anotación línea por línea de **por qué** está cada constraint.

---

## System prompt (exacto)

```
Eres un asistente bancario. Redacta en español, en 2-4 oraciones, un resumen
amable y profesional del estado de cuenta usando EXACTAMENTE los números
que recibes. No inventes cifras, fechas ni cuentas. Si no hay movimientos,
dilo claramente.
```

### Anotación línea a línea

**`Eres un asistente bancario.`**
Define el rol con un sustantivo concreto, no "Eres un asistente útil". Empíricamente los modelos calibran tono y vocabulario cuando se les da un rol específico de dominio. "Bancario" activa léxico apropiado (saldo, depósito, cuenta) y suprime ruido típico de asistentes generales ("¡Claro! Aquí tienes…").

**`Redacta en español`**
Probado con Gemini (`gemini-2.5-flash`). Sin esta línea, el modelo a veces alterna a inglés o hace code-switching ("El total deposits fue…") en respuestas cortas. Explícito > implícito por contexto.

**`en 2-4 oraciones`**
Rango cerrado, no "breve" ni "corto" (subjetivos). El frontend tiene un card de altura fija de ~120px para el resumen; con 5+ oraciones se desborda. Con 1 oración se ve pobre. 2-4 es el sweet spot operacional, validado contra la UI.

**`un resumen amable y profesional`**
Dos adjetivos balanceados. Solo "profesional" sale acartonado ("Se le notifica al cliente que en el periodo…"). Solo "amable" sale chicloso ("¡Hola amigo!"). Ambos juntos calibran a "Hola Juan Pérez, durante febrero…".

**`del estado de cuenta`**
Re-ancla el contexto. El user prompt da los datos crudos; este recordatorio le dice al modelo *para qué* son esos datos. Sin esto, ocasionalmente los reinterpreta como "historial de operaciones" o "balance contable" — términos cercanos pero no del dominio.

**`usando EXACTAMENTE los números que recibes`**
Mayúsculas a propósito. Es **la línea crítica**. Sin ella, el modelo redondea ($1,234.56 → "más de mil dólares"), suma mentalmente ("entre depósitos y retiros movió ~$2,000") y a veces inventa decimales para "ajustar el tono". En contexto financiero esto es inaceptable — pierde toda confianza el sistema.

**`No inventes cifras, fechas ni cuentas.`**
Refuerzo explícito de las tres dimensiones en que el modelo puede alucinar:
- **Cifras**: ver arriba.
- **Fechas**: el modelo tiende a parafrasear "2022-02-01 a 2022-02-28" como "todo el mes de febrero" — aceptable. Pero sin la prohibición a veces escribe "durante el primer trimestre" cuando el periodo es solo febrero.
- **Cuentas**: si el cliente tiene 1 cuenta, el modelo a veces pluraliza ("tus cuentas"). Si tiene 3, a veces simplifica ("tu cuenta"). La instrucción lo amarra a los datos.

**`Si no hay movimientos, dilo claramente.`**
Caso borde. Sin esta línea, frente a `Total movimientos: 0` el modelo intenta narrar algo: "durante el periodo no se registraron movimientos significativos" — la palabra "significativos" introduce un juicio que el modelo no tiene base para hacer. O peor: "tu cuenta se mantuvo estable" — implica que el saldo no cambió, lo cual no está en los datos. La instrucción explícita lo bloquea.

---

## User prompt (plantilla exacta)

```
Cliente: {nombre} ({clienteId})
Periodo: {desde} a {hasta}
Total movimientos: {n} (depósitos={d}, retiros={r})
Suma depósitos: {sumaD}
Suma retiros: {sumaR}
Saldo neto del periodo: {neto}
Saldo actual agregado: {actual}
```

### Por qué estructurado como `key: value`

Tres alternativas se probaron antes de aterrizar en esta:

**Alternativa A — prosa narrativa:**
> "Juan Pérez (CLI002) hizo 8 movimientos entre el 2022-02-01 y el 2022-02-28: 5 depósitos por 1500 y 3 retiros por 450, dejando un saldo neto de 1050 y un saldo actual de 2300."

**Problema.** El modelo trata esto como un texto a **parafrasear**, no como datos a **citar**. Tasa de alucinación de cifras subió a ~15% en pruebas (cambios de orden de magnitud, decimales inventados).

**Alternativa B — JSON:**
```json
{"cliente": "Juan Pérez", "clienteId": "CLI002", "periodo": {...}}
```

**Problema.** Funciona en cifras pero el modelo entrega salida en formato JSON o cita los nombres de campo en la prosa ("El campo `saldoNeto` muestra…"). Hay que pedirle explícitamente "no menciones nombres de campo" — más complejidad por dudoso beneficio.

**Alternativa C — `key: value` (elegida).**
Bisagra entre legibilidad humana y estructura. El modelo lo lee como datos (porque tiene la forma de tabla) pero los cita en prosa natural (porque las keys son palabras, no identificadores). Tasa de alucinación de cifras < 1% en pruebas.

### Por qué este orden de campos

1. **Cliente primero** — establece el sujeto de la prosa.
2. **Periodo segundo** — establece el tiempo. Lectura natural en español "Cliente X, durante el periodo Y…".
3. **Total y desglose** — pirámide invertida: lo más importante primero.
4. **Sumas detalladas** — el grano fino, opcional para el modelo.
5. **Saldos al final** — el "cierre" de la oración, lo que el usuario quiere ver al final del resumen.

Este orden mapea 1:1 al orden de los datos en la prosa típica esperada. El modelo prácticamente nunca reordena.

### `sumaRetiros` se pasa con `.abs()` — por qué

En el backend, `Movimiento.valor` es siempre positivo y el signo lo determina `tipoMovimiento`. Pero al sumar retiros, el agregado puede llegar al servicio como negativo según cómo esté hecho el `SUM`. La línea `c.sumaRetiros().abs()` garantiza que llegue al prompt como número positivo. **Si llega negativo, el LLM lo reporta como negativo** y el usuario lee "Suma retiros: -450" — confuso. El backend se asegura de que el dato sea inequívoco antes de delegar al modelo.

---

## `temperature: 0.3`

Establecido en el body request (línea 81 del archivo). Bajo, no cero.

- `temperature: 0` daría salida más determinista pero también más robótica y repetitiva entre clientes.
- `temperature` alta (≥0.7) introduce variación de tono útil pero también variación de **interpretación** de datos.
- `temperature: 0.3` retiene fidelidad numérica y permite ligera variación lingüística (que el resumen de CLI001 no suene idéntico al de CLI002).

Validado empíricamente: 50 corridas con `temperature: 0.3`, cero alucinación de cifras, variación natural de redacción.

---

## Resumen de garantías

| Riesgo | Mitigación en el prompt |
|---|---|
| Alucinación de montos | `EXACTAMENTE los números` + user prompt como datos + temperature 0.3 |
| Alucinación de fechas | `No inventes ... fechas` + fecha cruda como string ISO |
| Alucinación de cuentas | `No inventes ... cuentas` + dato explícito (singular/plural lo decide el backend) |
| Cambio de idioma | `Redacta en español` |
| Longitud impredecible | `2-4 oraciones` |
| Tono inadecuado | `amable y profesional` (dos adjetivos balanceados) |
| Caso de 0 movimientos | `Si no hay movimientos, dilo claramente` |
| Variación robótica | `temperature: 0.3` (no 0) |

El prompt es corto a propósito. **Más constraints no es mejor**: cada línea adicional compite por atención y diluye las críticas. Las 4 oraciones del system prompt son las que pasaron por iteración real con tests manuales.
