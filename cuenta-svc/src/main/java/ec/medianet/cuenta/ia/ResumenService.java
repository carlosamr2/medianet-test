package ec.medianet.cuenta.ia;

import ec.medianet.cuenta.domain.Movimiento;
import ec.medianet.cuenta.domain.TipoMovimiento;
import ec.medianet.cuenta.repository.CuentaRepository;
import ec.medianet.cuenta.repository.MovimientoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Agrega los datos del estado de cuenta (re-usando la misma fuente que reporte F4)
 * y delega la redacción al ResumenGenerator. Si el generador primario (LLM) lanza,
 * cae al fallback de plantilla — esto garantiza que la API NUNCA rompe por causa
 * de IA externa.
 */
@Service
public class ResumenService {

    private static final Logger log = LoggerFactory.getLogger(ResumenService.class);
    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("d/M/yyyy");
    private static final int TOP_MOVIMIENTOS = 5;

    private final ResumenGenerator generador;
    private final PlantillaResumenGenerator fallback;
    private final MovimientoRepository movRepo;
    private final CuentaRepository cuentaRepo;

    public ResumenService(ResumenGenerator generador,
                          PlantillaResumenGenerator fallback,
                          MovimientoRepository movRepo,
                          CuentaRepository cuentaRepo) {
        this.generador = generador;
        this.fallback = fallback;
        this.movRepo = movRepo;
        this.cuentaRepo = cuentaRepo;
    }

    @Transactional(readOnly = true)
    public ResumenResponse generar(String clienteId, LocalDate desde, LocalDate hasta) {
        Instant desdeI = desde.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant hastaI = hasta.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Movimiento> movs = movRepo.reporteByCliente(clienteId, desdeI, hastaI);

        BigDecimal sumaDep = BigDecimal.ZERO;
        BigDecimal sumaRet = BigDecimal.ZERO;
        int cantDep = 0;
        int cantRet = 0;
        String nombreCliente = movs.isEmpty() ? clienteId : movs.get(0).getCuenta().getNombreCliente();

        for (Movimiento m : movs) {
            if (m.getTipoMovimiento() == TipoMovimiento.DEPOSITO) {
                cantDep++;
                sumaDep = sumaDep.add(m.getValor());
            } else {
                cantRet++;
                sumaRet = sumaRet.add(m.getValor());
            }
        }

        BigDecimal saldoNeto = sumaDep.add(sumaRet);

        BigDecimal saldoActual = cuentaRepo.sumSaldoByCliente(clienteId);

        List<ResumenContexto.MovimientoBreve> top = movs.stream()
                .limit(TOP_MOVIMIENTOS)
                .map(m -> new ResumenContexto.MovimientoBreve(
                        FECHA_FMT.format(m.getFecha().atZone(ZoneOffset.UTC)),
                        m.getTipoMovimiento().name(),
                        m.getValor()))
                .toList();

        ResumenContexto contexto = new ResumenContexto(
                clienteId, nombreCliente, desde, hasta,
                movs.size(), cantDep, cantRet,
                sumaDep, sumaRet, saldoNeto, saldoActual, top
        );

        String texto;
        boolean usoFallback = false;
        String proveedor;
        try {
            texto = generador.resumir(contexto);
            proveedor = generador.proveedor();
        } catch (Exception e) {
            log.warn("Generador primario {} falló, usando plantilla. Causa: {}",
                    generador.proveedor(), e.getMessage());
            texto = fallback.resumir(contexto);
            proveedor = fallback.proveedor() + " (fallback)";
            usoFallback = true;
        }

        return new ResumenResponse(clienteId, nombreCliente, desde, hasta,
                proveedor, texto, usoFallback, contexto);
    }
}
