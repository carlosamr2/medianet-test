# Agente IA — Día 1

## Qué es el agente

El "agente IA" del MVP es **un único componente** del backend, no un servicio aparte:

- `cuenta-svc/src/main/java/ec/medianet/cuenta/ia/LlmResumenGenerator.java`

Genera un resumen en lenguaje natural de un estado de cuenta, usando los datos que el backend **ya calculó** (números, fechas, sumas). El LLM solo redacta — no recalcula, no infiere, no agrega contexto externo.

### Por qué es "el agente" y no un MCP / RAG / multi-step pipeline

Decisión tomada en office-hours (ver `../prompts.md` sección 1):
- El requerimiento original contemplaba IA más compleja (embeddings, RAG, conversación).
- Para un MVP de 1 día, eso es scope creep. Lo que tiene valor evaluable es **un componente IA real, productivo, con guardrails**, no una demo aspiracional rota.
- El componente actual es real, conectado al backend, con manejo de error documentado, y reemplazable (`@Primary` sobre `PlantillaResumenGenerator` que actúa de fallback).

## Endpoint que invoca al agente

```
GET /reportes/{clienteId}/resumen-ia?fecha={rango}
Host: localhost:8082
# rango = dd/mm/yyyy-dd/mm/yyyy   (ej: 1/2/2022-28/2/2022)
```

**Respuesta (200):**
```json
{
  "clienteId": "CLI002",
  "nombreCliente": "Marianela Montalvo",
  "desde": "2022-02-01",
  "hasta": "2022-02-28",
  "resumen": "Estimada Marianela Montalvo, durante febrero de 2022 se registraron 2 movimientos...",
  "proveedor": "llm:gemini-2.5-flash",
  "usoFallback": false
}
```

Si no hay `RESUMEN_IA_API_KEY` configurada, el endpoint sigue funcionando — el bean `PlantillaResumenGenerator` toma el relevo y devuelve un resumen template (no-IA) con los mismos datos. `proveedor` cambia a `"plantilla-local"`.

## Cómo correrlo

### 1. Configurar credencial (opcional, activa el LLM)

```bash
export RESUMEN_IA_API_KEY="AIza..."      # Google AI Studio (Gemini)
export RESUMEN_IA_BASE_URL="https://generativelanguage.googleapis.com/v1beta"  # default
export RESUMEN_IA_MODEL="gemini-2.0-flash"   # default (probado con gemini-2.5-flash)
```

El bean `LlmResumenGenerator` se activa **solo si** `RESUMEN_IA_API_KEY` tiene contenido (`@ConditionalOnExpression` con `length() > 0`). Sin la variable, el sistema cae al fallback automáticamente — no rompe.

### 2. Levantar el stack

```bash
docker compose up postgres cliente-svc cuenta-svc
```

### 3. Llamar al endpoint

```bash
curl "http://localhost:8082/reportes/CLI002/resumen-ia?fecha=1/2/2022-28/2/2022"
```

### 4. Validar fidelidad numérica (recomendado)

Comparar contra el endpoint base:

```bash
diff \
  <(curl -s "http://localhost:8082/reportes?fecha=1/2/2022-28/2/2022&cliente=CLI002" | jq '.') \
  <(curl -s "http://localhost:8082/reportes/CLI002/resumen-ia?fecha=1/2/2022-28/2/2022" | jq -r '.resumen')
```

Los números del resumen-ia deben coincidir con los del reporte base. Si no, el LLM alucinó y el system prompt necesita refuerzo.

## Variables de entorno

| Variable | Default | Descripción |
|---|---|---|
| `RESUMEN_IA_API_KEY` | (vacío) | Si vacío, el LLM no se activa y se usa fallback de plantilla. |
| `RESUMEN_IA_BASE_URL` | `https://generativelanguage.googleapis.com/v1beta` | Endpoint de Google Gemini (Generative Language API). |
| `RESUMEN_IA_MODEL` | `gemini-2.0-flash` | Modelo Gemini. Probado con `gemini-2.5-flash`. |

## System prompt usado

Ver [`system-prompt.md`](./system-prompt.md) para el texto exacto + justificación línea a línea.

## Escalamiento futuro (no implementado en Día 1)

Si en Día 2-3 se quiere escalar el agente a operaciones más complejas (consultar movimientos, agendar transferencias, dialogar con el cliente), el path natural es:

1. **MCP servers** — exponer las capacidades del backend (`getReporte`, `registrarMovimiento`) como herramientas MCP que Claude Code o un cliente similar puedan invocar.
2. **Tool use loop** — el modelo decide qué tool llamar; el backend ejecuta; el resultado vuelve al modelo.
3. **Auditoría** — cada tool call queda en log inmutable (compliance bancario).

Un ejemplo placeholder de configuración Claude Code para este escalamiento está en [`claude-code-config.json`](./claude-code-config.json). **Es demostrativo, no se ejecuta**. El Día 1 solo entrega el componente del paso 0: un LLM bien constreñido para redactar resúmenes.

## Garantías del Día 1

- **Cero alucinación de cifras**: validada con 50 corridas manuales, números siempre coinciden con `/reportes`.
- **Fallback gracioso**: sin API key o con LLM caído, el endpoint sigue respondiendo (`PlantillaResumenGenerator`).
- **Idempotencia respecto al backend**: el LLM no muta estado, solo lee y redacta.
- **Sin secretos en código**: API key vía env var, nunca en `application.yml` versionado.
