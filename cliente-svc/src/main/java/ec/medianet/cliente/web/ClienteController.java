package ec.medianet.cliente.web;

import ec.medianet.cliente.dto.ClientePatch;
import ec.medianet.cliente.dto.ClienteRequest;
import ec.medianet.cliente.dto.ClienteResponse;
import ec.medianet.cliente.dto.ClienteUpdate;
import ec.medianet.cliente.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping
    public List<ClienteResponse> list() {
        return service.list();
    }

    @GetMapping("/{clienteId}")
    public ClienteResponse get(@PathVariable String clienteId) {
        return service.get(clienteId);
    }

    @PostMapping
    public ResponseEntity<ClienteResponse> create(@Valid @RequestBody ClienteRequest req,
                                                  UriComponentsBuilder uri) {
        ClienteResponse created = service.create(req);
        URI location = uri.path("/clientes/{id}").buildAndExpand(created.clienteId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{clienteId}")
    public ClienteResponse update(@PathVariable String clienteId,
                                  @Valid @RequestBody ClienteUpdate req) {
        return service.update(clienteId, req);
    }

    @PatchMapping("/{clienteId}")
    public ClienteResponse patch(@PathVariable String clienteId,
                                 @Valid @RequestBody ClientePatch req) {
        return service.patch(clienteId, req);
    }

    @DeleteMapping("/{clienteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String clienteId) {
        service.delete(clienteId);
    }
}
