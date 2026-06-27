package ec.medianet.cuenta.web;

import ec.medianet.cuenta.dto.MovimientoPatch;
import ec.medianet.cuenta.dto.MovimientoRequest;
import ec.medianet.cuenta.dto.MovimientoResponse;
import ec.medianet.cuenta.dto.MovimientoUpdate;
import ec.medianet.cuenta.service.MovimientoService;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/movimientos")
public class MovimientoController {

    private final MovimientoService service;

    public MovimientoController(MovimientoService service) {
        this.service = service;
    }

    @GetMapping
    public List<MovimientoResponse> list(@RequestParam(required = false) String numeroCuenta) {
        if (numeroCuenta != null && !numeroCuenta.isBlank()) {
            return service.listByCuenta(numeroCuenta);
        }
        return service.list();
    }

    @GetMapping("/{id}")
    public MovimientoResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<MovimientoResponse> create(
            @Valid @RequestBody MovimientoRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            UriComponentsBuilder uri) {
        MovimientoService.RegistroResult result = service.registrar(req, idempotencyKey);
        MovimientoResponse mov = result.movimiento();
        URI location = uri.path("/movimientos/{id}").buildAndExpand(mov.id()).toUri();
        if (result.replay()) {
            return ResponseEntity.ok().location(location).body(mov);
        }
        return ResponseEntity.created(location).body(mov);
    }

    @PutMapping("/{id}")
    public MovimientoResponse update(@PathVariable Long id,
                                     @Valid @RequestBody MovimientoUpdate req) {
        return service.update(id, req);
    }

    @PatchMapping("/{id}")
    public MovimientoResponse patch(@PathVariable Long id,
                                    @Valid @RequestBody MovimientoPatch req) {
        return service.patch(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
