package ec.medianet.cliente.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.medianet.cliente.dto.ClienteRequest;
import ec.medianet.cliente.dto.ClienteResponse;
import ec.medianet.cliente.exception.ConflictException;
import ec.medianet.cliente.exception.NotFoundException;
import ec.medianet.cliente.service.ClienteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * F5: dos tests de endpoints con @WebMvcTest. Slicing puro de la capa web,
 * service mockeado.
 */
@WebMvcTest(controllers = ClienteController.class)
@Import(GlobalExceptionHandler.class)
class ClienteControllerWebMvcTest {

    @Autowired private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();
    @MockitoBean private ClienteService service;

    @Test
    void GET_clientes_responde_lista_200() throws Exception {
        when(service.list()).thenReturn(List.of(
                new ClienteResponse("CLI001", "Jose Lema", "M", 35,
                        "1700000001", "Otavalo sn y principal", "098254785", true)
        ));

        mvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clienteId").value("CLI001"))
                .andExpect(jsonPath("$[0].nombre").value("Jose Lema"));
    }

    @Test
    void POST_clientes_crea_y_devuelve_201() throws Exception {
        ClienteRequest req = new ClienteRequest("Nuevo Cliente",
                "F", 25, "1700099099", "Av Siempre Viva", "099000000",
                "secreto", true);
        // El servidor genera el clienteId; el mock devuelve el que tocó.
        ClienteResponse res = new ClienteResponse("CLI099", "Nuevo Cliente",
                "F", 25, "1700099099", "Av Siempre Viva", "099000000", true);

        when(service.create(any())).thenReturn(res);

        mvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value("CLI099"));
    }

    @Test
    void GET_cliente_inexistente_devuelve_404_via_handler() throws Exception {
        when(service.get(eq("NOPE"))).thenThrow(new NotFoundException("Cliente no encontrado: NOPE"));

        mvc.perform(get("/clientes/NOPE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Cliente no encontrado: NOPE"));
    }

    @Test
    void POST_clientes_identificacion_duplicada_devuelve_409() throws Exception {
        // clienteId ya no lo manda el cliente (es auto-generado); el conflicto real es por identificacion.
        ClienteRequest req = new ClienteRequest("Otro", "M", 30,
                "1700099099", "Dir", "099", "pwd1234", true);
        when(service.create(any())).thenThrow(new ConflictException("identificacion ya existe: 1700099099"));

        mvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }
}
