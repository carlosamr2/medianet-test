package ec.medianet.cuenta.service;

import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.domain.Movimiento;
import ec.medianet.cuenta.domain.TipoMovimiento;
import ec.medianet.cuenta.dto.ReporteRow;
import ec.medianet.cuenta.repository.CuentaRepository;
import ec.medianet.cuenta.repository.MovimientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * F4: el reporte debe cuadrar con el ejemplo de la prueba técnica.
 * Cliente Marianela Montalvo (CLI002) — periodo 1/2/2022 a 28/2/2022:
 *   - cuenta 225487 (Corriente, saldo inicial 100): DEPOSITO 600 → saldo 700
 *   - cuenta 496825 (Ahorros, saldo inicial 540):   RETIRO  -540 → saldo 0
 * Las claves JSON exactas se validan en otro test (controller); aquí cuadran cifras.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReporteServiceTest {

    @Autowired private ReporteService reporteService;
    @Autowired private CuentaRepository cuentaRepo;
    @Autowired private MovimientoRepository movRepo;

    @BeforeEach
    void semilla() {
        movRepo.deleteAll();
        cuentaRepo.deleteAll();
        Cuenta cta225 = nuevaCuenta("225487", "Corriente", "100.00", "CLI002", "Marianela Montalvo");
        cta225.setSaldo(new BigDecimal("700.00"));
        cuentaRepo.save(cta225);

        Cuenta cta496 = nuevaCuenta("496825", "Ahorros", "540.00", "CLI002", "Marianela Montalvo");
        cta496.setSaldo(new BigDecimal("0.00"));
        cuentaRepo.save(cta496);

        Movimiento m1 = new Movimiento();
        m1.setCuenta(cta225);
        m1.setFecha(Instant.parse("2022-02-10T12:00:00Z"));
        m1.setTipoMovimiento(TipoMovimiento.DEPOSITO);
        m1.setValor(new BigDecimal("600.00"));
        m1.setSaldo(new BigDecimal("700.00"));
        movRepo.save(m1);

        Movimiento m2 = new Movimiento();
        m2.setCuenta(cta496);
        m2.setFecha(Instant.parse("2022-02-08T12:00:00Z"));
        m2.setTipoMovimiento(TipoMovimiento.RETIRO);
        m2.setValor(new BigDecimal("-540.00"));
        m2.setSaldo(new BigDecimal("0.00"));
        movRepo.save(m2);
    }

    @Test
    void F4_reporte_cuadra_con_ejemplo_de_la_prueba() {
        List<ReporteRow> filas = reporteService.reporte("CLI002",
                LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 28));

        assertThat(filas).hasSize(2);
        // Movimientos ordenados por fecha ASC: 8/2 (RETIRO -540) → 10/2 (DEPOSITO 600).
        ReporteRow retiro = filas.get(0);
        assertThat(retiro.numeroCuenta()).isEqualTo("496825");
        assertThat(retiro.tipo()).isEqualTo("Ahorros");
        assertThat(retiro.saldoInicial()).isEqualByComparingTo("540.00");
        assertThat(retiro.movimiento()).isEqualByComparingTo("-540.00");
        assertThat(retiro.saldoDisponible()).isEqualByComparingTo("0.00");

        ReporteRow deposito = filas.get(1);
        assertThat(deposito.numeroCuenta()).isEqualTo("225487");
        assertThat(deposito.tipo()).isEqualTo("Corriente");
        assertThat(deposito.saldoInicial()).isEqualByComparingTo("100.00");
        assertThat(deposito.movimiento()).isEqualByComparingTo("600.00");
        assertThat(deposito.saldoDisponible()).isEqualByComparingTo("700.00");
    }

    private Cuenta nuevaCuenta(String numero, String tipo, String saldo,
                               String clienteId, String nombre) {
        Cuenta c = new Cuenta();
        c.setNumeroCuenta(numero);
        c.setTipoCuenta(tipo);
        c.setSaldoInicial(new BigDecimal(saldo));
        c.setSaldo(new BigDecimal(saldo));
        c.setEstado(true);
        c.setClienteId(clienteId);
        c.setNombreCliente(nombre);
        return c;
    }
}
