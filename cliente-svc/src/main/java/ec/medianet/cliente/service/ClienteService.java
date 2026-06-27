package ec.medianet.cliente.service;

import ec.medianet.cliente.domain.Cliente;
import ec.medianet.cliente.dto.ClientePatch;
import ec.medianet.cliente.dto.ClienteRequest;
import ec.medianet.cliente.dto.ClienteResponse;
import ec.medianet.cliente.dto.ClienteUpdate;
import ec.medianet.cliente.exception.ConflictException;
import ec.medianet.cliente.exception.NotFoundException;
import ec.medianet.cliente.mapper.ClienteMapper;
import ec.medianet.cliente.repository.ClienteRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository repo;
    private final ClienteMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public ClienteService(ClienteRepository repo, ClienteMapper mapper, PasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> list() {
        return repo.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse get(String clienteId) {
        return mapper.toResponse(loadOrThrow(clienteId));
    }

    @Transactional
    public ClienteResponse create(ClienteRequest req) {
        if (repo.existsByIdentificacion(req.identificacion())) {
            throw new ConflictException("identificacion ya existe: " + req.identificacion());
        }
        Cliente entity = mapper.toEntity(req);
        entity.setClienteId(generarClienteId());
        entity.setContrasena(passwordEncoder.encode(req.contrasena()));
        Cliente saved = repo.save(entity);
        return mapper.toResponse(saved);
    }

    /** Genera el siguiente clienteId con formato CLIxxx a partir del máximo existente. */
    private String generarClienteId() {
        int next = repo.findMaxClienteId()
                .map(id -> id.replaceAll("\\D", ""))
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .orElse(0) + 1;
        return String.format("CLI%03d", next);
    }

    @Transactional
    public ClienteResponse update(String clienteId, ClienteUpdate req) {
        Cliente c = loadOrThrow(clienteId);
        if (!c.getIdentificacion().equals(req.identificacion())
                && repo.existsByIdentificacion(req.identificacion())) {
            throw new ConflictException("identificacion ya existe: " + req.identificacion());
        }
        mapper.update(c, req);
        c.setContrasena(passwordEncoder.encode(req.contrasena()));
        return mapper.toResponse(c);
    }

    @Transactional
    public ClienteResponse patch(String clienteId, ClientePatch req) {
        Cliente c = loadOrThrow(clienteId);
        if (req.identificacion() != null
                && !c.getIdentificacion().equals(req.identificacion())
                && repo.existsByIdentificacion(req.identificacion())) {
            throw new ConflictException("identificacion ya existe: " + req.identificacion());
        }
        mapper.patch(c, req);
        if (req.contrasena() != null) {
            c.setContrasena(passwordEncoder.encode(req.contrasena()));
        }
        return mapper.toResponse(c);
    }

    @Transactional
    public void delete(String clienteId) {
        Cliente c = loadOrThrow(clienteId);
        repo.delete(c);
    }

    private Cliente loadOrThrow(String clienteId) {
        return repo.findByClienteId(clienteId)
                .orElseThrow(() -> new NotFoundException("Cliente no encontrado: " + clienteId));
    }
}
