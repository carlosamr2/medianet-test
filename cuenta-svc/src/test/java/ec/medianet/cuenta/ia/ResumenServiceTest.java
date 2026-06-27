package ec.medianet.cuenta.ia;

import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.domain.Movimiento;
import ec.medianet.cuenta.domain.TipoMovimiento;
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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica que sin API key (perfil de test) se use el fallback de plantilla
 * y los números se agreguen correctamente.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ResumenServiceTest {

    @Autowired private ResumenService resumenService;
    @Autowired private CuentaRepository cuentaRepo;
    @Autowired private MovimientoRepository movRepo;

    @BeforeEach
    void semilla() {
        movRepo.deleteAll();
        cuentaRepo.deleteAll();

        Cuenta c = new Cuenta();
        c.setNumeroCuenta("RESU-001");
        c.setTipoCuenta("Ahorros");
        c.setSaldoInicial(new BigDecimal("100.00"));
        c.setSaldo(new BigDecimal("250.00"));
        c.setEstado(true);
        c.setClienteId("CLI-RES");
        c.setNombreCliente("Resumen Test");
        cuentaRepo.save(c);

        Movimiento dep = new Movimiento();
        dep.setCuenta(c);
        dep.setFecha(Instant.parse("2025-01-10T12:00:00Z"));
        dep.setTipoMovimiento(TipoMovimiento.DEPOSITO);
        dep.setValor(new BigDecimal("200.00"));
        dep.setSaldo(new BigDecimal("300.00"));
        movRepo.save(dep);

        Movimiento ret = new Movimiento();
        ret.setCuenta(c);
        ret.setFecha(Instant.parse("2025-01-15T12:00:00Z"));
        ret.setTipoMovimiento(TipoMovimiento.RETIRO);
        ret.setValor(new BigDecimal("-50.00"));
        ret.setSaldo(new BigDecimal("250.00"));
        movRepo.save(ret);
    }

    @Test
    void sin_api_key_usa_fallback_plantilla() {
        ResumenResponse r = resumenService.generar("CLI-RES",
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31));

        assertThat(r.proveedor()).isEqualTo("plantilla-local");
        assertThat(r.usoFallback()).isFalse(); // generador primario es la plantilla cuando no hay key
        assertThat(r.contexto().totalMovimientos()).isEqualTo(2);
        assertThat(r.contexto().cantidadDepositos()).isEqualTo(1);
        assertThat(r.contexto().cantidadRetiros()).isEqualTo(1);
        assertThat(r.contexto().sumaDepositos()).isEqualByComparingTo("200.00");
        assertThat(r.contexto().sumaRetiros()).isEqualByComparingTo("-50.00");
        assertThat(r.contexto().saldoNeto()).isEqualByComparingTo("150.00");
        assertThat(r.resumen())
                .contains("Resumen Test")
                .contains("2 movimientos");
    }
}
