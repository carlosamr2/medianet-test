package ec.medianet.cuenta.service;

import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.domain.TipoMovimiento;
import ec.medianet.cuenta.dto.MovimientoRequest;
import ec.medianet.cuenta.exception.SaldoNoDisponibleException;
import ec.medianet.cuenta.repository.CuentaRepository;
import ec.medianet.cuenta.repository.MovimientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test crítico (b): concurrencia. N hilos depositan/retiran sobre la misma cuenta.
 * El lock pesimista (findByNumeroCuentaForUpdate + @Transactional) debe serializar
 * y el saldo final debe coincidir con la suma algebraica esperada.
 *
 * H2 soporta SELECT FOR UPDATE; es suficiente para verificar la disciplina del
 * service. En PostgreSQL la garantía es la misma (lock de fila).
 */
@SpringBootTest
@ActiveProfiles("test")
class MovimientoConcurrenciaTest {

    @Autowired private MovimientoService movimientoService;
    @Autowired private CuentaRepository cuentaRepo;
    @Autowired private MovimientoRepository movRepo;

    @BeforeEach
    void semilla() {
        movRepo.deleteAll();
        cuentaRepo.deleteAll();
        Cuenta c = new Cuenta();
        c.setNumeroCuenta("CONC-001");
        c.setTipoCuenta("Ahorros");
        c.setSaldoInicial(new BigDecimal("1000.00"));
        c.setSaldo(new BigDecimal("1000.00"));
        c.setEstado(true);
        c.setClienteId("CLI-CONC");
        c.setNombreCliente("Cliente Concurrencia");
        cuentaRepo.save(c);
    }

    @Test
    void diez_depositos_concurrentes_resultan_en_saldo_correcto() throws Exception {
        int N = 10;
        BigDecimal monto = new BigDecimal("10.00");

        ExecutorService exec = Executors.newFixedThreadPool(N);
        CountDownLatch arranque = new CountDownLatch(1);
        CountDownLatch terminado = new CountDownLatch(N);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger fallos = new AtomicInteger();

        for (int i = 0; i < N; i++) {
            exec.submit(() -> {
                try {
                    arranque.await();
                    movimientoService.registrar(
                            new MovimientoRequest("CONC-001", TipoMovimiento.DEPOSITO, monto),
                            null);
                    ok.incrementAndGet();
                } catch (Exception e) {
                    fallos.incrementAndGet();
                } finally {
                    terminado.countDown();
                }
            });
        }
        arranque.countDown();
        boolean completaron = terminado.await(30, TimeUnit.SECONDS);
        exec.shutdown();

        assertThat(completaron).isTrue();
        assertThat(fallos.get()).isZero();
        assertThat(ok.get()).isEqualTo(N);

        // 1000 + 10*10 = 1100
        assertThat(cuentaRepo.findByNumeroCuenta("CONC-001").orElseThrow().getSaldo())
                .isEqualByComparingTo("1100.00");
        assertThat(movRepo.findByCuenta_NumeroCuentaOrderByFechaAsc("CONC-001")).hasSize(N);
    }

    /**
     * Variante: prueba el lock contra la regla de negocio (F3 saldo no disponible).
     * Saldo inicial 100, 10 retiros concurrentes de 30. Como máximo deben pasar 3
     * (3*30=90 ≤ 100), los demás deben fallar con SaldoNoDisponibleException.
     * El saldo final nunca debe ser negativo y los movimientos persistidos deben
     * cuadrar con el saldo consumido.
     */
    @Test
    void diez_retiros_concurrentes_respetan_saldo_y_excedentes_fallan() throws Exception {
        // Reset y semilla específica con saldo 100
        movRepo.deleteAll();
        cuentaRepo.deleteAll();
        Cuenta c = new Cuenta();
        c.setNumeroCuenta("CONC-RET-001");
        c.setTipoCuenta("Ahorros");
        c.setSaldoInicial(new BigDecimal("100.00"));
        c.setSaldo(new BigDecimal("100.00"));
        c.setEstado(true);
        c.setClienteId("CLI-CONC-RET");
        c.setNombreCliente("Cliente Concurrencia Retiros");
        cuentaRepo.save(c);

        int N = 10;
        BigDecimal monto = new BigDecimal("30.00");

        ExecutorService exec = Executors.newFixedThreadPool(N);
        CountDownLatch arranque = new CountDownLatch(1);
        CountDownLatch terminado = new CountDownLatch(N);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger fallosSaldo = new AtomicInteger();
        AtomicInteger otrosFallos = new AtomicInteger();

        for (int i = 0; i < N; i++) {
            exec.submit(() -> {
                try {
                    arranque.await();
                    movimientoService.registrar(
                            new MovimientoRequest("CONC-RET-001", TipoMovimiento.RETIRO, monto),
                            null);
                    ok.incrementAndGet();
                } catch (SaldoNoDisponibleException e) {
                    fallosSaldo.incrementAndGet();
                } catch (Exception e) {
                    otrosFallos.incrementAndGet();
                } finally {
                    terminado.countDown();
                }
            });
        }
        arranque.countDown();
        boolean completaron = terminado.await(30, TimeUnit.SECONDS);
        exec.shutdown();

        assertThat(completaron).isTrue();
        assertThat(otrosFallos.get()).as("Solo deben fallar con SaldoNoDisponible").isZero();
        assertThat(ok.get() + fallosSaldo.get()).isEqualTo(N);
        // Como máximo 3 pueden pasar (3*30=90 ≤ 100)
        assertThat(ok.get()).isLessThanOrEqualTo(3);
        assertThat(ok.get()).isGreaterThanOrEqualTo(1);

        BigDecimal saldoFinal = cuentaRepo.findByNumeroCuenta("CONC-RET-001").orElseThrow().getSaldo();
        assertThat(saldoFinal).as("Saldo final nunca negativo").isGreaterThanOrEqualTo(BigDecimal.ZERO);

        // El número de retiros exitosos * 30 == (100 - saldoFinal)
        BigDecimal consumido = new BigDecimal("100.00").subtract(saldoFinal);
        assertThat(consumido).isEqualByComparingTo(monto.multiply(BigDecimal.valueOf(ok.get())));

        // Movimientos persistidos == retiros exitosos (los fallidos hicieron rollback)
        assertThat(movRepo.findByCuenta_NumeroCuentaOrderByFechaAsc("CONC-RET-001"))
                .hasSize(ok.get());
    }
}
