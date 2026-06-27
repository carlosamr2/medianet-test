package ec.medianet.cuenta.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.medianet.cuenta.domain.TipoMovimiento;
import ec.medianet.cuenta.dto.MovimientoRequest;
import ec.medianet.cuenta.dto.MovimientoResponse;
import ec.medianet.cuenta.exception.SaldoNoDisponibleException;
import ec.medianet.cuenta.service.MovimientoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * F5: tests de endpoints con @WebMvcTest. Cobertura crítica:
 * - retiro insuficiente → 400 "Saldo no disponible" (F3 vía handler).
 * - listado y creación nominal.
 */
@WebMvcTest(controllers = MovimientoController.class)
@Import(GlobalExceptionHandler.class)
class MovimientoControllerWebMvcTest {

    @Autowired private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();
    @MockitoBean private MovimientoService service;

    @Test
    void GET_movimientos_responde_lista_200() throws Exception {
        when(service.list()).thenReturn(List.of(
                new MovimientoResponse(1L, "478758", Instant.parse("2022-02-10T12:00:00Z"),
                        TipoMovimiento.RETIRO, new BigDecimal("-575.00"),
                        new BigDecimal("1425.00"), "seed-478758-r575")
        ));

        mvc.perform(get("/movimientos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroCuenta").value("478758"))
                .andExpect(jsonPath("$[0].tipoMovimiento").value("RETIRO"));
    }

    @Test
    void POST_movimientos_RETIRO_excede_saldo_devuelve_400_SaldoNoDisponible() throws Exception {
        MovimientoRequest req = new MovimientoRequest(
                "495878", TipoMovimiento.RETIRO, new BigDecimal("9999.00"));

        when(service.registrar(any(), isNull()))
                .thenThrow(new SaldoNoDisponibleException());

        mvc.perform(post("/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Saldo no disponible"));
    }

    @Test
    void POST_movimientos_DEPOSITO_valido_devuelve_201() throws Exception {
        MovimientoRequest req = new MovimientoRequest(
                "478758", TipoMovimiento.DEPOSITO, new BigDecimal("100.00"));
        MovimientoResponse res = new MovimientoResponse(
                42L, "478758", Instant.now(), TipoMovimiento.DEPOSITO,
                new BigDecimal("100.00"), new BigDecimal("1525.00"), null);

        when(service.registrar(any(), isNull()))
                .thenReturn(new ec.medianet.cuenta.service.MovimientoService.RegistroResult(res, false));

        mvc.perform(post("/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.saldo").value(1525.00));
    }
}
