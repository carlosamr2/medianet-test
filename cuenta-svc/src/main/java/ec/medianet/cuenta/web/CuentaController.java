package ec.medianet.cuenta.web;

import ec.medianet.cuenta.dto.CuentaPatch;
import ec.medianet.cuenta.dto.CuentaRequest;
import ec.medianet.cuenta.dto.CuentaResponse;
import ec.medianet.cuenta.dto.CuentaUpdate;
import ec.medianet.cuenta.service.CuentaService;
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
@RequestMapping("/cuentas")
public class CuentaController {

    private final CuentaService service;

    public CuentaController(CuentaService service) {
        this.service = service;
    }

    @GetMapping
    public List<CuentaResponse> list() { return service.list(); }

    @GetMapping("/{numeroCuenta}")
    public CuentaResponse get(@PathVariable String numeroCuenta) {
        return service.get(numeroCuenta);
    }

    @PostMapping
    public ResponseEntity<CuentaResponse> create(@Valid @RequestBody CuentaRequest req,
                                                 UriComponentsBuilder uri) {
        CuentaResponse created = service.create(req);
        URI location = uri.path("/cuentas/{n}").buildAndExpand(created.numeroCuenta()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{numeroCuenta}")
    public CuentaResponse update(@PathVariable String numeroCuenta,
                                 @Valid @RequestBody CuentaUpdate req) {
        return service.update(numeroCuenta, req);
    }

    @PatchMapping("/{numeroCuenta}")
    public CuentaResponse patch(@PathVariable String numeroCuenta,
                                @Valid @RequestBody CuentaPatch req) {
        return service.patch(numeroCuenta, req);
    }

    @DeleteMapping("/{numeroCuenta}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String numeroCuenta) {
        service.delete(numeroCuenta);
    }
}
