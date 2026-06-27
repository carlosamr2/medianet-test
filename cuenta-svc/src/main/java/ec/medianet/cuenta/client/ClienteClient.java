package ec.medianet.cuenta.client;

import ec.medianet.cuenta.dto.ClienteSummary;
import ec.medianet.cuenta.exception.ClienteNoDisponibleException;
import ec.medianet.cuenta.exception.NotFoundException;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ClienteClient {

    private final RestClient restClient;

    public ClienteClient(RestClient clienteRestClient) {
        this.restClient = clienteRestClient;
    }

    public ClienteSummary fetch(String clienteId) {
        try {
            return restClient.get()
                    .uri("/clientes/{id}", clienteId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        if (res.getStatusCode().value() == 404) {
                            throw new NotFoundException("Cliente no encontrado: " + clienteId);
                        }
                        throw new ClienteNoDisponibleException(
                                "cliente-svc devolvió " + res.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new ClienteNoDisponibleException(
                                "cliente-svc devolvió " + res.getStatusCode());
                    })
                    .body(ClienteSummary.class);
        } catch (NotFoundException | ClienteNoDisponibleException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ClienteNoDisponibleException("cliente-svc inalcanzable", e);
        }
    }
}
