package ec.medianet.cuenta.client;

import ec.medianet.cuenta.exception.ClienteNoDisponibleException;
import ec.medianet.cuenta.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.http.HttpMethod;

/**
 * Tests del fallback de ClienteClient con MockRestServiceServer ligado al
 * RestClient.Builder. Cubre los cuatro casos que el handler global de
 * cuenta-svc traduce a códigos HTTP distintos:
 *   - 200 → ClienteSummary
 *   - 404 → NotFoundException → 404
 *   - 500 → ClienteNoDisponibleException → 503
 *   - conexión rechazada → ClienteNoDisponibleException → 503
 */
class ClienteClientTest {

    private MockRestServiceServer server;
    private ClienteClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://cliente-svc-mock");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ClienteClient(builder.build());
    }

    @Test
    void respuesta_200_se_mapea_a_ClienteSummary() {
        server.expect(requestTo("http://cliente-svc-mock/clientes/CLI001"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"clienteId":"CLI001","nombre":"Jose Lema","estado":true}
                        """, MediaType.APPLICATION_JSON));

        var summary = client.fetch("CLI001");

        assertThat(summary).isNotNull();
        assertThat(summary.clienteId()).isEqualTo("CLI001");
        assertThat(summary.nombre()).isEqualTo("Jose Lema");
        assertThat(summary.estado()).isTrue();
        server.verify();
    }

    @Test
    void respuesta_404_lanza_NotFoundException() {
        server.expect(requestTo("http://cliente-svc-mock/clientes/MISSING"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.fetch("MISSING"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("MISSING");
        server.verify();
    }

    @Test
    void respuesta_500_lanza_ClienteNoDisponibleException() {
        server.expect(requestTo("http://cliente-svc-mock/clientes/CLI500"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.fetch("CLI500"))
                .isInstanceOf(ClienteNoDisponibleException.class);
        server.verify();
    }

    @Test
    void conexion_rechazada_lanza_ClienteNoDisponibleException() {
        // RestClient real apuntando a un puerto sin nadie escuchando.
        RestClient deadClient = RestClient.builder()
                .baseUrl("http://127.0.0.1:1")
                .build();
        ClienteClient broken = new ClienteClient(deadClient);

        assertThatThrownBy(() -> broken.fetch("CLI001"))
                .isInstanceOf(ClienteNoDisponibleException.class);
    }
}
