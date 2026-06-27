# Generación 01 — Entidades de dominio (Persona / Cliente / Cuenta / Movimiento)

Snippet inicial generado por el modelo y diff manual aplicado encima. Los comentarios `// MANTENIDO`, `// EDITADO` y `// AÑADIDO` marcan la procedencia de cada bloque.

---

## Persona — `@MappedSuperclass`

```java
// MANTENIDO: el modelo propuso correctamente @MappedSuperclass tras la corrección
// de "SINGLE_TABLE → @MappedSuperclass" (ver decisions.md #1).
@MappedSuperclass
public abstract class Persona {

    // MANTENIDO: campos sugeridos coinciden con el requerimiento (nombre, genero, edad, identificacion, direccion, telefono).
    @Column(nullable = false, length = 120)
    protected String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 1)
    protected Genero genero;

    @Column(nullable = false)
    protected Integer edad;

    // EDITADO: el modelo no marcó UNIQUE. Agregado a mano porque es invariante de negocio.
    @Column(nullable = false, unique = true, length = 20)
    protected String identificacion;

    @Column(length = 200)
    protected String direccion;

    @Column(length = 30)
    protected String telefono;

    // AÑADIDO manualmente: equals/hashCode por identificacion.
    // Razón: dos Persona con la misma cédula son la misma persona, sin importar PK.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Persona p)) return false;
        return Objects.equals(identificacion, p.identificacion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(identificacion);
    }

    // getters/setters omitidos
}
```

**Diff vs generación cruda.**
- El modelo no marcó `unique = true` en `identificacion`. **Editado.**
- El modelo generó `equals`/`hashCode` por `id` autogenerado. **Reemplazado** por identificación (regla de negocio).
- El modelo sugirió Lombok (`@Data`). **Rechazado** — el requerimiento no lo lista en el stack.

---

## Cliente — subtipo concreto

```java
// MANTENIDO: extiende Persona, schema "cliente".
@Entity
@Table(name = "cliente", schema = "cliente")
public class Cliente extends Persona {

    // EDITADO: el modelo usó @Id @GeneratedValue Long.
    // Se cambió a clienteId string (formato CLI001) porque es el identificador
    // de negocio que se expone en endpoints y en el reporte F4.
    @Id
    @Column(name = "cliente_id", length = 10)
    private String clienteId;

    // MANTENIDO: contraseña en plano. Documentado en decisions.md #4 como out-of-scope.
    @Column(nullable = false, length = 100)
    private String contrasena;

    // MANTENIDO.
    @Column(nullable = false)
    private Boolean estado = Boolean.TRUE;

    // getters/setters omitidos
}
```

**Diff vs generación cruda.**
- PK: `Long id @GeneratedValue` → `String clienteId`. **Editado.**
- El modelo sugirió `@PrePersist` para encriptar contraseña con BCrypt. **Removido** (decisions.md #4).
- Defaults: `estado = TRUE` añadido manualmente para que el seed no requiera setearlo.

---

## Cuenta — `cuenta-svc`

```java
// MANTENIDO: estructura básica.
@Entity
@Table(name = "cuenta", schema = "cuenta")
public class Cuenta {

    @Id
    @Column(name = "numero_cuenta", length = 20)
    private String numeroCuenta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoCuenta tipoCuenta; // AHORROS, CORRIENTE

    // EDITADO: el modelo usó double. Cambiado a BigDecimal con precision/scale explícitos.
    // Razón: dinero NUNCA en double (errores de redondeo IEEE-754).
    @Column(name = "saldo_inicial", nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoInicial;

    @Column(name = "saldo_actual", nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoActual;

    @Column(nullable = false)
    private Boolean estado = Boolean.TRUE;

    // MANTENIDO: FK lógica al clienteId del otro servicio (no FK física cross-schema).
    @Column(name = "cliente_id", nullable = false, length = 10)
    private String clienteId;

    // AÑADIDO manualmente: denormalización del nombre del cliente.
    // Razón: decisions.md #3 — evita cache y un roundtrip más por movimiento.
    @Column(name = "nombre_cliente", length = 120)
    private String nombreCliente;

    // AÑADIDO: relación con movimientos para el JOIN FETCH del reporte F4.
    @OneToMany(mappedBy = "cuenta", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Movimiento> movimientos = new ArrayList<>();

    // AÑADIDO: versión para optimistic locking en updates "normales"
    // (el lock pesimista solo aplica en débitos).
    @Version
    private Long version;
}
```

**Diff vs generación cruda.**
- `double saldo` → `BigDecimal`. **Editado.** Crítico.
- `nombreCliente` denormalizado. **Añadido.**
- `@Version` para optimistic locking en updates de catálogo. **Añadido.**
- El modelo sugirió `@JoinColumn` físico cross-schema a `cliente.cliente`. **Removido** — schemas son lógicamente bases distintas (decisions.md #6, eng-review punto 4).

---

## Movimiento

```java
@Entity
@Table(name = "movimiento", schema = "cuenta",
       indexes = {
           // AÑADIDO: índice por (cuenta, fecha) para acelerar el reporte F4.
           @Index(name = "ix_mov_cuenta_fecha", columnList = "numero_cuenta,fecha"),
           // AÑADIDO: UNIQUE para idempotency-key (decisions.md #2).
           @Index(name = "ux_mov_idempotency_key", columnList = "idempotency_key", unique = true)
       })
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "movimiento_id")
    private Long movimientoId;

    // MANTENIDO.
    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_movimiento", nullable = false, length = 10)
    private TipoMovimiento tipoMovimiento; // DEPOSITO, RETIRO

    // EDITADO: BigDecimal en lugar de double. Mismo motivo que en Cuenta.
    // Convención: monto SIEMPRE positivo. El signo lo determina tipoMovimiento.
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(name = "saldo", nullable = false, precision = 19, scale = 2)
    private BigDecimal saldo; // snapshot del saldo DESPUÉS del movimiento

    // AÑADIDO: idempotency key opcional, indexado UNIQUE.
    @Column(name = "idempotency_key", length = 64)
    private String idempotencyKey;

    // MANTENIDO: relación con Cuenta.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "numero_cuenta", nullable = false)
    private Cuenta cuenta;
}
```

**Diff vs generación cruda.**
- `BigDecimal` en `valor` y `saldo`. **Editado.**
- Snapshot `saldo` en cada movimiento. **Mantenido** (estaba en el requerimiento).
- Índices compuestos. **Añadidos** — el modelo no los propuso; aparecieron al revisar el plan de queries del reporte.
- `idempotencyKey` con UNIQUE. **Añadido** — decisions.md #2.

---

## Resumen del trabajo manual

| Cambio | Generado por modelo | Editado/Añadido manualmente |
|---|---|---|
| Estructura general de clases | sí | – |
| Anotaciones JPA básicas | sí | – |
| `BigDecimal` para dinero | **no (usó double)** | sí, crítico |
| `@Version` para optimistic lock | **no** | sí |
| Índices compuestos | **no** | sí |
| UNIQUE en `idempotency_key` | **no** | sí |
| `equals/hashCode` por identificación | **no (usó id PK)** | sí |
| Denormalización `nombreCliente` | **no** | sí, decisión documentada |
| FK cross-schema física | sí (incorrecto) | removida |
| Encripción de contraseña | sí (out-of-scope) | removida |

El modelo aceleró la estructura visual del código. **Las decisiones de modelado de datos (tipos, índices, constraints) se hicieron a mano** — son justamente donde un error genera bugs caros.
