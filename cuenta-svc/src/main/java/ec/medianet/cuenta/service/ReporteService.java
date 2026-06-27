package ec.medianet.cuenta.service;

import ec.medianet.cuenta.domain.Movimiento;
import ec.medianet.cuenta.dto.ReporteRow;
import ec.medianet.cuenta.repository.MovimientoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReporteService {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("d/M/yyyy");

    private final MovimientoRepository movRepo;

    public ReporteService(MovimientoRepository movRepo) {
        this.movRepo = movRepo;
    }

    /**
     * Estado de cuenta. Una sola query JOIN FETCH; no hay llamadas vivas a cliente-svc
     * (se usa nombreCliente denormalizado en cuenta). El rango es [desde, hasta) en UTC.
     */
    @Transactional(readOnly = true)
    public List<ReporteRow> reporte(String clienteId, LocalDate desde, LocalDate hasta) {
        Instant desdeInstant = desde.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant hastaInstant = hasta.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Movimiento> movimientos = movRepo.reporteByCliente(clienteId, desdeInstant, hastaInstant);

        return movimientos.stream().map(m -> {
            BigDecimal saldoDisponible = m.getSaldo();
            BigDecimal saldoInicial = saldoDisponible.subtract(m.getValor());
            String fecha = FORMATO_FECHA.format(m.getFecha().atZone(ZoneOffset.UTC));
            return new ReporteRow(
                    fecha,
                    m.getCuenta().getNombreCliente(),
                    m.getCuenta().getNumeroCuenta(),
                    m.getCuenta().getTipoCuenta(),
                    saldoInicial,
                    m.getCuenta().getEstado(),
                    m.getValor(),
                    saldoDisponible
            );
        }).toList();
    }
}
