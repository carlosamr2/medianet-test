package ec.medianet.cuenta.integration;

import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.domain.TipoMovimiento;
import ec.medianet.cuenta.dto.MovimientoRequest;
import ec.medianet.cuenta.exception.SaldoNoDisponibleException;
import ec.medianet.cuenta.repository.CuentaRepository;
import ec.medianet.cuenta.repository.MovimientoRepository;
import ec.medianet.cuenta.service.MovimientoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * F6: integración. Spring Boot completo + JPA + H2. Recorre service → repo → DB
 * → service. Verifica el flujo nominal de registrar un movimiento y la persistencia
 * del nuevo saldo en la cuenta.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MovimientoIntegrationTest {

    @Autowired private MovimientoService movimientoService;
    @Autowired private CuentaRepository cuentaRepo;
    @Autowired private MovimientoRepository movRepo;

    private Cuenta semilla(String numero, BigDecimal saldoInicial) {
        Cuenta c = new Cuenta();
        c.setNumeroCuenta(numero);
        c.setTipoCuenta("Ahorros");
        c.setSaldoInicial(saldoInicial);
        c.setSaldo(saldoInicial);
        c.setEstado(true);
        c.setClienteId("CLI-IT");
        c.setNombreCliente("Cliente Integración");
        return cuentaRepo.save(c);
    }

    @BeforeEach
    void clean() {
        movRepo.deleteAll();
        cuentaRepo.deleteAll();
    }

    @Test
    void deposito_persiste_movimiento_y_actualiza_saldo() {
        semilla("INT-001", new BigDecimal("100.00"));

        var resp = movimientoService.registrar(
                new MovimientoRequest("INT-001", TipoMovimiento.DEPOSITO, new BigDecimal("50.00")),
                null).movimiento();

        assertThat(resp.saldo()).isEqualByComparingTo("150.00");
        assertThat(cuentaRepo.findByNumeroCuenta("INT-001").orElseThrow().getSaldo())
                .isEqualByComparingTo("150.00");
        assertThat(movRepo.findByCuenta_NumeroCuentaOrderByFechaAsc("INT-001")).hasSize(1);
    }

    @Test
    void F3_retiro_que_excede_saldo_lanza_SaldoNoDisponible_y_NO_persiste_movimiento() {
        semilla("INT-002", new BigDecimal("100.00"));

        assertThatThrownBy(() -> movimientoService.registrar(
                new MovimientoRequest("INT-002", TipoMovimiento.RETIRO, new BigDecimal("999.00")),
                null))
                .isInstanceOf(SaldoNoDisponibleException.class);

        // Saldo intacto
        assertThat(cuentaRepo.findByNumeroCuenta("INT-002").orElseThrow().getSaldo())
                .isEqualByComparingTo("100.00");
        // Ningún movimiento persistido (rollback)
        assertThat(movRepo.findByCuenta_NumeroCuentaOrderByFechaAsc("INT-002")).isEmpty();
    }
}
