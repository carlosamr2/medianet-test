package ec.medianet.cuenta.service;

import ec.medianet.cuenta.client.ClienteClient;
import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.dto.ClienteSummary;
import ec.medianet.cuenta.dto.CuentaPatch;
import ec.medianet.cuenta.dto.CuentaRequest;
import ec.medianet.cuenta.dto.CuentaResponse;
import ec.medianet.cuenta.dto.CuentaUpdate;
import ec.medianet.cuenta.exception.ConflictException;
import ec.medianet.cuenta.exception.NotFoundException;
import ec.medianet.cuenta.mapper.CuentaMapper;
import ec.medianet.cuenta.repository.CuentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CuentaService {

    private final CuentaRepository repo;
    private final CuentaMapper mapper;
    private final ClienteClient clienteClient;

    public CuentaService(CuentaRepository repo, CuentaMapper mapper, ClienteClient clienteClient) {
        this.repo = repo;
        this.mapper = mapper;
        this.clienteClient = clienteClient;
    }

    @Transactional(readOnly = true)
    public List<CuentaResponse> list() {
        return repo.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CuentaResponse get(String numeroCuenta) {
        return mapper.toResponse(loadOrThrow(numeroCuenta));
    }

    @Transactional
    public CuentaResponse create(CuentaRequest req) {
        if (repo.existsByNumeroCuenta(req.numeroCuenta())) {
            throw new ConflictException("numeroCuenta ya existe: " + req.numeroCuenta());
        }
        ClienteSummary cliente = clienteClient.fetch(req.clienteId());
        Cuenta saved = repo.save(mapper.toEntity(req, cliente.nombre()));
        return mapper.toResponse(saved);
    }

    @Transactional
    public CuentaResponse update(String numeroCuenta, CuentaUpdate req) {
        Cuenta c = loadOrThrow(numeroCuenta);
        mapper.update(c, req);
        return mapper.toResponse(c);
    }

    @Transactional
    public CuentaResponse patch(String numeroCuenta, CuentaPatch req) {
        Cuenta c = loadOrThrow(numeroCuenta);
        mapper.patch(c, req);
        return mapper.toResponse(c);
    }

    @Transactional
    public void delete(String numeroCuenta) {
        Cuenta c = loadOrThrow(numeroCuenta);
        repo.delete(c);
    }

    private Cuenta loadOrThrow(String numeroCuenta) {
        return repo.findByNumeroCuenta(numeroCuenta)
                .orElseThrow(() -> new NotFoundException("Cuenta no encontrada: " + numeroCuenta));
    }
}
