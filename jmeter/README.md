# Plan JMeter — Reporte Estado de Cuenta (F4)

## Qué se está probando

El plan `reporte-plan.jmx` ataca el endpoint **F4 — Estado de Cuenta**:

```
GET http://localhost:8082/reportes?fecha=1/2/2022-28/2/2022&cliente=CLI002
```

(puerto **8082** = `cuenta-svc`).

### Por qué este endpoint y no otro

Es el endpoint **más caro** de la API:

- Resuelve cliente vía RestClient contra `cliente-svc` (8081) — cruza red en cada request.
- En la base ejecuta `JOIN FETCH` de `Cuenta` con sus `Movimiento` (riesgo de N+1 si no estuviera el fetch).
- Agrega en memoria: cantidad de depósitos/retiros, sumas, saldo neto y saldo actual.
- Serializa una estructura anidada (cuentas con sus movimientos) en JSON.

Todos los demás endpoints (CRUD de cliente/cuenta, registro de movimiento) son operaciones puntuales sobre PK. Si algo va a saturar el sistema bajo carga, es este reporte. Por eso es el que se mide.

## Perfil de carga

- **Hilos**: 20 concurrentes.
- **Ramp-up**: 10 segundos (1 hilo nuevo cada 0,5 s).
- **Loop**: 5 iteraciones por hilo.
- **Total**: ~100 requests por corrida.
- **Header**: `Accept: application/json`.
- **Assertion**: response code `== 200`. Cualquier 4xx/5xx marca la muestra como fallida.

## Cómo ejecutar

### Modo GUI (desarrollo / debug)

```bash
cd jmeter
jmeter -t reporte-plan.jmx
```

JMeter abre la interfaz gráfica, se carga el plan y se ejecuta con Play. Útil para iterar sobre el plan; **no usar en mediciones serias**, el overhead de la GUI distorsiona los tiempos.

### Modo CLI (medición real)

```bash
cd jmeter
mkdir -p results
jmeter -n -t reporte-plan.jmx -l results/result.jtl -e -o results/html-report
```

Flags:
- `-n` → non-GUI.
- `-t` → plan a ejecutar.
- `-l` → archivo de resultados crudos (`.jtl`).
- `-e -o` → genera un reporte HTML navegable en `results/html-report/`.

### Pre-requisitos

1. `cuenta-svc` levantado en `localhost:8082` (`docker compose up cuenta-svc` desde la raíz).
2. `cliente-svc` levantado en `localhost:8081` (lo necesita el reporte para resolver el nombre).
3. La base sembrada con `CLI002` y movimientos en febrero 2022 (lo cubre el seed por defecto).

## Listeners incluidos

El JMX viene con tres listeners, todos persistiendo a CSV/JTL en `results/`:

| Listener | Archivo | Para qué sirve |
|---|---|---|
| View Results Tree | `results/view-results-tree.jtl` | Inspección request-por-request, útil cuando falla un assertion. |
| Summary Report | `results/summary-report.csv` | Estadísticas globales: throughput, error %, avg/min/max. |
| Aggregate Report | `results/aggregate-report.csv` | Percentiles (p90, p95, p99) por sampler. Es el que importa para SLA. |

En modo CLI se ignora `View Results Tree` (es solo de GUI) y el archivo `-l` cubre el caso. Para post-mortem usa el HTML generado por `-e -o`.
