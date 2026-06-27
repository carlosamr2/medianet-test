package ec.medianet.cuenta.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.domain.TipoMovimiento;
import ec.medianet.cuenta.dto.MovimientoRequest;
import ec.medianet.cuenta.repository.CuentaRepository;
import ec.medianet.cuenta.repository.MovimientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test crítico (c): la misma Idempotency-Key NO duplica movimientos.
 * Se valida sobre el flujo real (service + DB), no mocks.
 *
 * Sin @Transactional a propósito — queremos que los commits sean visibles entre
 * llamadas para que la verificación del key funcione.
 *
 * Además a nivel HTTP: primera llamada → 201 Created, segunda con la misma
 * key → 200 OK con el movimiento original.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MovimientoIdempotenciaTest {

    @Autowired private MovimientoService movimientoService;
    @Autowired private CuentaRepository cuentaRepo;
    @Autowired private MovimientoRepository movRepo;
    @Autowired private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void semilla() {
        movRepo.deleteAll();
        cuentaRepo.deleteAll();
        Cuenta c = new Cuenta();
        c.setNumeroCuenta("IDEM-001");
        c.setTipoCuenta("Ahorros");
        c.setSaldoInicial(new BigDecimal("1000.00"));
        c.setSaldo(new BigDecimal("1000.00"));
        c.setEstado(true);
        c.setClienteId("CLI-IDEM");
        c.setNombreCliente("Cliente Idempotencia");
        cuentaRepo.save(c);
    }

    @Test
    void misma_idempotency_key_NO_duplica_movimiento() {
        var req = new MovimientoRequest("IDEM-001", TipoMovimiento.DEPOSITO, new BigDecimal("100.00"));
        String key = "test-key-42";

        var a = movimientoService.registrar(req, key);
        var b = movimientoService.registrar(req, key);

        assertThat(a.replay()).isFalse();
        assertThat(b.replay()).isTrue();
        assertThat(a.movimiento().id()).isEqualTo(b.movimiento().id());
        assertThat(movRepo.findByCuenta_NumeroCuentaOrderByFechaAsc("IDEM-001")).hasSize(1);
        // Saldo aplicado UNA sola vez
        assertThat(cuentaRepo.findByNumeroCuenta("IDEM-001").orElseThrow().getSaldo())
                .isEqualByComparingTo("1100.00");
    }

    @Test
    void HTTP_primera_llamada_201_segunda_con_misma_key_200() throws Exception {
        var req = new MovimientoRequest("IDEM-001", TipoMovimiento.DEPOSITO, new BigDecimal("100.00"));
        String key = "http-key-99";
        String body = json.writeValueAsString(req);

        // Creación real → 201
        mvc.perform(post("/movimientos")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idempotencyKey").value(key));

        // Replay → 200 OK, mismo movimiento
        mvc.perform(post("/movimientos")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idempotencyKey").value(key));

        // Solo se persistió uno
        assertThat(movRepo.findByCuenta_NumeroCuentaOrderByFechaAsc("IDEM-001"))
                .hasSize(1);
    }
}
