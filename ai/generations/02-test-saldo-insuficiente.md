# Generación 02 — Test F3 (Saldo Insuficiente)

Borrador inicial generado a partir del prompt en `prompts.md` sección 5. Diff manual aplicado y razones documentadas.

---

## Borrador inicial (modelo)

```java
@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private MovimientoRepository movimientoRepository;

    @InjectMocks
    private MovimientoService service;

    @Test
    void retiro_conSaldoInsuficiente_lanzaExcepcionYNoModifica() {
        // GIVEN
        Cuenta cuenta = new Cuenta();
        cuenta.setNumeroCuenta("478758");
        cuenta.setSaldoActual(100.0); // <-- double, generado por el modelo
        when(cuentaRepository.findByIdForUpdate("478758"))
            .thenReturn(Optional.of(cuenta));

        RegistrarMovimientoRequest req = new RegistrarMovimientoRequest(
            "478758", TipoMovimiento.RETIRO, 150.0, LocalDate.now()
        );

        // WHEN / THEN
        assertThatThrownBy(() -> service.registrar(req, null))
            .isInstanceOf(SaldoInsuficienteException.class)
            .hasMessageContaining("Saldo no disponible");

        verify(movimientoRepository, never()).save(any());
    }
}
```

---

## Versión final (post-edición manual)

```java
@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    @Mock private CuentaRepository cuentaRepository;
    @Mock private MovimientoRepository movimientoRepository;
    @Mock private IdempotencyKeyRepository idempotencyKeyRepository; // AÑADIDO

    @InjectMocks
    private MovimientoService service;

    @Test
    void retiro_conSaldoInsuficiente_lanzaExcepcionYNoModificaSaldo() {
        // GIVEN
        Cuenta cuenta = new Cuenta();
        cuenta.setNumeroCuenta("478758");
        cuenta.setTipoCuenta(TipoCuenta.AHORROS);                  // AÑADIDO
        cuenta.setSaldoInicial(new BigDecimal("100.00"));           // AÑADIDO
        cuenta.setSaldoActual(new BigDecimal("100.00"));            // EDITADO: BigDecimal, no double
        cuenta.setEstado(Boolean.TRUE);                            // AÑADIDO
        cuenta.setClienteId("CLI002");                             // AÑADIDO

        when(cuentaRepository.findByNumeroCuentaForUpdate("478758"))
            .thenReturn(Optional.of(cuenta));

        RegistrarMovimientoRequest req = new RegistrarMovimientoRequest(
            "478758",
            TipoMovimiento.RETIRO,
            new BigDecimal("150.00"),                              // EDITADO: BigDecimal
            LocalDate.of(2022, 2, 10)                              // EDITADO: fecha fija, no LocalDate.now()
        );

        // WHEN / THEN
        assertThatThrownBy(() -> service.registrar(req, null))
            .isInstanceOf(SaldoInsuficienteException.class)
            .hasMessageContaining("Saldo no disponible");          // literal del requerimiento

        // El movimiento NO se persiste
        verify(movimientoRepository, never()).save(any());

        // AÑADIDO: el saldo de la cuenta NO se modifica (no hay save de cuenta tampoco)
        verify(cuentaRepository, never()).save(any());
        assertThat(cuenta.getSaldoActual()).isEqualByComparingTo("100.00");
    }
}
```

---

## Cambios manuales y por qué

| Cambio | Razón |
|---|---|
| `setSaldoActual(100.0)` → `new BigDecimal("100.00")` | El modelo usó `double`. La entidad real es `BigDecimal`. Si el test pasa con double y la prod usa BigDecimal, `assertThat(...).isEqualByComparingTo(...)` falla por diferencia de tipo. Más importante: refuerza la disciplina de **nunca usar double para dinero, ni en tests**. |
| `valor = 150.0` → `new BigDecimal("150.00")` | Mismo motivo. Nota: **string** en el constructor de BigDecimal, no `BigDecimal.valueOf(150.0)`. El `valueOf(double)` introduce el error de IEEE-754 ANTES de llegar a BigDecimal. |
| `LocalDate.now()` → `LocalDate.of(2022, 2, 10)` | Tests con `now()` son **no deterministas**. Si mañana se agrega lógica que dependa de "el primer día del mes", el test puede fallar solo el día 1. Fecha fija. |
| Inicialización de campos faltantes (`tipoCuenta`, `saldoInicial`, `estado`, `clienteId`) | El modelo solo seteó lo mínimo. Una entidad incompleta puede pasar el unit test pero esconde una clase de bugs donde la lógica de negocio mira otro campo. Setear el objeto como vendría de DB es más cercano a producción. |
| `findById` → `findByNumeroCuentaForUpdate` | El método real del repo es `findByNumeroCuentaForUpdate` (con `@Lock(PESSIMISTIC_WRITE)`). El modelo asumió `findById`. Si stubeo el método equivocado, el test pasa pero la implementación no es invocada — falso positivo. |
| `verify(cuentaRepository, never()).save(any())` añadido | El modelo solo verificó que no se guarda el movimiento. **Pero el bug real** sería que el saldo se modifica en memoria y luego JPA hace dirty checking y persiste. Verificar que `save(cuenta)` nunca se llama Y que `cuenta.saldoActual` sigue siendo `100.00` cubre las dos formas en que esto puede romper. |
| `IdempotencyKeyRepository` mockeado | El servicio real lo recibe por inyección. Sin el mock, `@InjectMocks` falla con NPE. |

---

## Lecciones

1. **El modelo genera tests sintácticamente correctos pero con datos imprecisos.** El esqueleto se reutiliza, los valores hay que reescribirlos.
2. **Cualquier test que toque dinero debe ser revisado para tipos.** Es donde el modelo más resbala (`double` vs `BigDecimal`).
3. **`LocalDate.now()` en un test es siempre red flag.** Search-and-destroy.
4. **Verificar el estado del objeto in-memory, no solo las interacciones con mocks.** Mockito puede dar confianza falsa.
