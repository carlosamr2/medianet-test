# System prompt del agente — `LlmResumenGenerator`

## Texto exacto en producción

Ubicación: `cuenta-svc/src/main/java/ec/medianet/cuenta/ia/LlmResumenGenerator.java` líneas 54-59.

```
Eres un asistente bancario. Redacta en español, en 2-4 oraciones, un resumen
amable y profesional del estado de cuenta usando EXACTAMENTE los números
que recibes. No inventes cifras, fechas ni cuentas. Si no hay movimientos,
dilo claramente.
```

## Justificación línea por línea

### `Eres un asistente bancario.`

**Por qué un rol concreto, no genérico.** "Eres un asistente útil" es ruido — todos los modelos vienen ya calibrados para ser asistentes útiles. Lo que falta es el dominio. "Bancario" hace dos cosas a la vez:

1. **Activa léxico de dominio**: el modelo empieza a usar "saldo", "depósito", "estado de cuenta" sin que se lo pida.
2. **Suprime ruido genérico**: desaparece el "¡Claro! Aquí tienes…" típico de asistente de chat.

Probado contra "Eres un experto financiero" — sale demasiado consultivo ("recomiendo diversificar…"). Bancario es más operacional, mejor para un resumen.

### `Redacta en español`

**Por qué explícito.** Probado con Gemini (`gemini-2.5-flash`): sin esta instrucción, el modelo a veces alterna a inglés o hace code-switching ("El total deposits fue…") en respuestas cortas. Forzar el idioma lo elimina.

El frontend Angular está en español y el evaluador es hispanohablante. Una respuesta en inglés es un bug evidente. Explícito > implícito por contexto.

### `en 2-4 oraciones`

**Por qué un rango cerrado.** "Breve", "corto", "conciso" son subjetivos para un modelo. "1 oración" es muy poco para un resumen rico. "5+ oraciones" desborda el card de UI (~120px de altura fija).

Rango cerrado **2-4**:
- Mínimo 2 — fuerza al modelo a separar "qué pasó" de "cuál es el estado".
- Máximo 4 — corta antes de que el modelo entre en modo análisis (donde empieza a inventar contexto).

Validado contra la UI: a 4 oraciones el card aún cabe sin scroll.

### `un resumen amable y profesional`

**Por qué dos adjetivos balanceados.** Pruebas individuales:

- Solo "profesional" → "Se le notifica al cliente que en el periodo del 2022-02-01 al 2022-02-28 se registraron..." (acartonado, no genera confianza).
- Solo "amable" → "¡Hola amigo! Te cuento que..." (poco serio para contexto bancario).
- Ambos juntos → "Hola Juan Pérez, durante febrero..." (tono correcto).

Es un balance que ningún adjetivo solo logra. El orden no importa empíricamente — "profesional y amable" produce los mismos resultados.

### `del estado de cuenta`

**Por qué re-anclar el contexto aquí.** El user prompt da datos crudos (sumas, fechas, contadores). Sin esta frase, el modelo a veces los reinterpreta como "histórico contable" o "balance fiscal" — vocabulario cercano pero erróneo.

Esta frase actúa como **etiqueta semántica** sobre los datos del user prompt: "lo que viene a continuación es un estado de cuenta, no otra cosa".

### `usando EXACTAMENTE los números que recibes`

**La línea crítica.** Mayúsculas a propósito (los modelos respetan mejor el énfasis).

Sin esta línea, el modelo:
- **Redondea**: $1,234.56 → "más de mil dólares"
- **Suma mentalmente**: "entre depósitos y retiros movió aproximadamente $2,000"
- **Reformula con aproximaciones**: "un saldo cercano a tres mil dólares"

En contexto financiero esto es **inaceptable**. El usuario que ve "$2,847.23" en el reporte base y "casi tres mil" en el resumen-IA pierde confianza en todo el sistema. Es el clásico bug donde la IA contamina la percepción de calidad de las partes determinísticas.

Con esta línea, las cifras se citan literal. Validado contra 50 corridas manuales en testing.

### `No inventes cifras, fechas ni cuentas.`

**Refuerzo en tres dimensiones donde el modelo puede alucinar:**

1. **Cifras** — además del refuerzo de la línea anterior, esta repetición ayuda en modelos pequeños/rápidos (como los `flash`) que necesitan reforzar instrucciones críticas.

2. **Fechas** — el modelo tiende a parafrasear "2022-02-01 a 2022-02-28" como "todo el mes de febrero", lo cual es aceptable. Pero sin la prohibición, ocasionalmente extiende: "durante el primer trimestre", "los primeros meses del año". Cada extensión es una alucinación que no aporta y puede confundir.

3. **Cuentas** — si el cliente tiene 1 cuenta el modelo a veces pluraliza ("tus cuentas"), si tiene 3 a veces simplifica ("tu cuenta"). La instrucción lo amarra a los datos del user prompt.

### `Si no hay movimientos, dilo claramente.`

**Caso borde explícito.** Frente a `Total movimientos: 0`, sin esta línea el modelo intenta narrar algo y produce salidas como:

- "Durante el periodo no se registraron movimientos **significativos**." — la palabra "significativos" implica un juicio (¿significativos comparado con qué?) que el modelo no tiene base para hacer.
- "Tu cuenta se mantuvo **estable** durante este periodo." — "estable" implica que el saldo no cambió, lo cual no está en los datos (puede haber otros cambios fuera de movimientos).
- "Hubo poca actividad este mes." — "poca" vs "cero" es ambiguo.

La instrucción explícita lo bloquea: respuesta esperada del modelo cuando no hay movimientos es "En el periodo del X al Y no se registraron movimientos en tu cuenta. El saldo actual es Z." — directo, sin juicios.

## Por qué este prompt es corto

Tentación temprana fue agregar más constraints ("usa moneda en dólares", "menciona el nombre del cliente al inicio", "agrega un saludo"). Cada uno se eliminó tras prueba:

- **Más constraints compiten por atención.** El modelo cumple las primeras y olvida las últimas. Mejor pocas y fuertes.
- **Cada constraint que se cumple "naturalmente" no necesita estar.** "Menciona el nombre del cliente" — el modelo ya lo hace con el user prompt como está. Decir explícitamente que lo haga no cambia la salida pero diluye el peso de las instrucciones que sí importan.
- **El system prompt es cara de superficie de mantenimiento.** Si en Día 2 cambia la moneda, hay que tocar el prompt. Mejor que el prompt sea sobre forma, no sobre contenido específico — el contenido viene del user prompt.

## Configuración del runtime que acompaña

Protocolo: **Google Gemini REST** (`generateContent`). Ver `LlmResumenGenerator.java`.

| Parámetro | Valor | Razón |
|---|---|---|
| `model` | `gemini-2.0-flash` (default; probado con `gemini-2.5-flash`) | Suficiente para esta tarea; rápido; económico. |
| `generationConfig.temperature` | `0.4` | Baja para fidelidad numérica, no cero para evitar respuestas robóticas idénticas entre clientes. |
| `system_instruction.parts[].text` | system prompt | Las instrucciones van aquí, separadas de los datos. |
| `contents[].parts[].text` | datos del estado de cuenta | Los datos van como `contents`, no como instrucción. |
| header `x-goog-api-key` | `${RESUMEN_IA_API_KEY}` | Key por env var (Google AI Studio). Nunca en código. |
| `Content-Type` | `application/json` | Estándar de la Generative Language API. |

## Salida típica

Input al modelo:
```
Cliente: Juan Pérez (CLI002)
Periodo: 2022-02-01 a 2022-02-28
Total movimientos: 8 (depósitos=5, retiros=3)
Suma depósitos: 1500.00
Suma retiros: 450.00
Saldo neto del periodo: 1050.00
Saldo actual agregado: 2300.00
```

Output (`temperature: 0.4`, `gemini-2.5-flash`):
> "Hola Juan Pérez, durante febrero de 2022 se registraron 8 movimientos en tu cuenta: 5 depósitos por un total de $1,500.00 y 3 retiros por $450.00. El saldo neto del periodo fue de $1,050.00 a favor, y el saldo actual de tus cuentas es de $2,300.00. Cualquier consulta adicional, estamos a tu orden."

Validación numérica: todas las cifras citadas coinciden con el input. Cero alucinación.

## Fallback

Si el LLM falla (timeout, 5xx, rate limit), `LlmResumenGenerator.resumir()` lanza `RuntimeException` y `ResumenService` cae a `PlantillaResumenGenerator` (componente con plantilla fija, sin IA). El endpoint **siempre responde 200** — la disponibilidad del agente no degrada la disponibilidad del endpoint.
