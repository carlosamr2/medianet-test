package ec.medianet.cliente.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.medianet.cliente.dto.ClienteRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * F6: integración. Spring Boot completo contra H2 en memoria. POST → GET round-trip,
 * pasa por controller → service → JPA → DB → service → controller.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClienteIntegrationTest {

    @Autowired private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void crear_y_recuperar_cliente_full_stack() throws Exception {
        ClienteRequest req = new ClienteRequest("Integracion Test",
                "M", 28, "1700777777", "Av Test", "099777777", "pwd1234", true);

        // clienteId es auto-generado por el servidor (formato CLIxxx); lo capturamos.
        String body = mvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value(org.hamcrest.Matchers.matchesPattern("CLI\\d{3}")))
                .andReturn().getResponse().getContentAsString();
        String nuevoId = json.readTree(body).get("clienteId").asText();

        mvc.perform(get("/clientes/" + nuevoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Integracion Test"))
                .andExpect(jsonPath("$.identificacion").value("1700777777"));
    }
}
