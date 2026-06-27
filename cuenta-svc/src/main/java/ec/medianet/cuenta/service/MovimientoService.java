package ec.medianet.cuenta.service;

import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.domain.Movimiento;
import ec.medianet.cuenta.domain.TipoMovimiento;
import ec.medianet.cuenta.dto.MovimientoPatch;
import ec.medianet.cuenta.dto.MovimientoRequest;
import ec.medianet.cuenta.dto.MovimientoResponse;
import ec.medianet.cuenta.dto.MovimientoUpdate;
import ec.medianet.cuenta.exception.NotFoundException;
import ec.medianet.cuenta.mapper.CuentaMapper;
import ec.medianet.cuenta.repository.CuentaRepository;
import ec.medianet.cuenta.repository.MovimientoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class MovimientoService {

    private final MovimientoRepository movRepo;
    private final CuentaRepository cuentaRepo;
    private final CuentaMapper mapper;

    public MovimientoService(MovimientoRepository movRepo,
                             CuentaRepository cuentaRepo,
                             CuentaMapper mapper) {
        this.movRepo = movRepo;
        this.cuentaRepo = cuentaRepo;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<MovimientoResponse> list() {
        return movRepo.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoResponse> listByCuenta(String numeroCuenta) {
        return movRepo.findByCuenta_NumeroCuentaOrderByFechaAsc(numeroCuenta)
                .stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MovimientoResponse get(Long id) {
        Movimiento m = movRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Movimiento no encontrado: " + id));
        return mapper.toResponse(m);
    }

    /**
     * Resultado de registrar(): el movimiento (nuevo o existente) y si fue un
     * replay por Idempotency-Key. El controller usa el flag para devolver
     * 201 Created en creación real y 200 OK en replay.
     */
    public record RegistroResult(MovimientoResponse movimiento, boolean replay) { }

    /**
     * Registra el movimiento aplicando un lock pesimista sobre la cuenta, lo cual
     * serializa concurrentes sobre la misma cuenta. Si se provee idempotencyKey y
     * ya existe un movimiento con esa key, se devuelve el original (replay=true).
     */
    @Transactional
    public RegistroResult registrar(MovimientoRequest req, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<Movimiento> existing = movRepo.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return new RegistroResult(mapper.toResponse(existing.get()), true);
            }
        }

        Cuenta cuenta = cuentaRepo.findByNumeroCuentaForUpdate(req.numeroCuenta())
                .orElseThrow(() -> new NotFoundException("Cuenta no encontrada: " + req.numeroCuenta()));

        BigDecimal valorConSigno = req.tipoMovimiento() == TipoMovimiento.RETIRO
                ? req.valor().negate()
                : req.valor();

        BigDecimal nuevoSaldo = cuenta.aplicarMovimiento(valorConSigno);

        Movimiento m = new Movimiento();
        m.setCuenta(cuenta);
        m.setFecha(Instant.now());
        m.setTipoMovimiento(req.tipoMovimiento());
        m.setValor(valorConSigno);
        m.setSaldo(nuevoSaldo);
        m.setIdempotencyKey(idempotencyKey != null && !idempotencyKey.isBlank() ? idempotencyKey : null);

        Movimiento saved = movRepo.save(m);
        return new RegistroResult(mapper.toResponse(saved), false);
    }

    /**
     * PUT: reemplaza por completo los campos editables del movimiento. NO recalcula
     * el saldo histórico de toda la cuenta (operación contable). Se actualizan los
     * metadatos del registro existente; el saldo persistido refleja el momento original.
     */
    @Transactional
    public MovimientoResponse update(Long id, MovimientoUpdate req) {
        Movimiento m = movRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Movimiento no encontrado: " + id));
        BigDecimal valor = req.tipoMovimiento() == TipoMovimiento.RETIRO
                ? req.valor().negate() : req.valor();
        m.setFecha(req.fecha());
        m.setTipoMovimiento(req.tipoMovimiento());
        m.setValor(valor);
        return mapper.toResponse(m);
    }

    @Transactional
    public MovimientoResponse patch(Long id, MovimientoPatch req) {
        Movimiento m = movRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Movimiento no encontrado: " + id));
        if (req.fecha() != null) m.setFecha(req.fecha());
        if (req.tipoMovimiento() != null) m.setTipoMovimiento(req.tipoMovimiento());
        if (req.valor() != null) {
            BigDecimal v = m.getTipoMovimiento() == TipoMovimiento.RETIRO
                    ? req.valor().negate() : req.valor();
            m.setValor(v);
        }
        return mapper.toResponse(m);
    }

    @Transactional
    public void delete(Long id) {
        Movimiento m = movRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Movimiento no encontrado: " + id));
        movRepo.delete(m);
    }
}
