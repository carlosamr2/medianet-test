package ec.medianet.cuenta.web;

import ec.medianet.cuenta.dto.ReporteRow;
import ec.medianet.cuenta.ia.ResumenService;
import ec.medianet.cuenta.service.ReporteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Blinda el contrato JSON exigido por la prueba técnica para el reporte F4:
 * claves con espacios literales tal cual ("Numero Cuenta", "Saldo Inicial",
 * "Saldo Disponible"). Un typo en @JsonProperty rompería este test antes de
 * que rompiera la evaluación.
 */
@WebMvcTest(controllers = ReporteController.class)
class ReporteControllerWebMvcTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private ReporteService reporteService;
    @MockitoBean private ResumenService resumenService;

    @Test
    void GET_reportes_devuelve_JSON_con_claves_exactas_de_la_prueba() throws Exception {
        ReporteRow row = new ReporteRow(
                "10/2/2022",
                "Marianela Montalvo",
                "225487",
                "Ahorros",
                new BigDecimal("100.00"),
                true,
                new BigDecimal("600.00"),
                new BigDecimal("700.00"));

        when(reporteService.reporte(eq("CLI002"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(row));

        mvc.perform(get("/reportes")
                        .param("fecha", "1/2/2022-28/2/2022")
                        .param("cliente", "CLI002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].['Fecha']").value("10/2/2022"))
                .andExpect(jsonPath("$[0].['Cliente']").value("Marianela Montalvo"))
                .andExpect(jsonPath("$[0].['Numero Cuenta']").value("225487"))
                .andExpect(jsonPath("$[0].['Tipo']").value("Ahorros"))
                .andExpect(jsonPath("$[0].['Saldo Inicial']").value(100.00))
                .andExpect(jsonPath("$[0].['Estado']").value(true))
                .andExpect(jsonPath("$[0].['Movimiento']").value(600.00))
                .andExpect(jsonPath("$[0].['Saldo Disponible']").value(700.00));
    }
}
