package ec.medianet.cuenta.ia;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Fallback determinístico — se activa cuando NO hay API key configurada
 * (resumen-ia.api-key vacío). Renderiza una plantilla en español sobre los
 * mismos números que el reporte F4. NUNCA falla por causa de red.
 *
 * Es bean por defecto; el LlmResumenGenerator lo desplaza con @Primary cuando
 * la API key está presente.
 */
@Component
public class PlantillaResumenGenerator implements ResumenGenerator {

    private static final Logger log = LoggerFactory.getLogger(PlantillaResumenGenerator.class);

    @Override
    public String resumir(ResumenContexto c) {
        log.debug("Generando resumen via plantilla para cliente={}", c.clienteId());
        StringBuilder sb = new StringBuilder();
        sb.append("Estimado(a) ").append(c.nombreCliente()).append(", ");
        sb.append("durante el periodo del ").append(c.desde())
          .append(" al ").append(c.hasta())
          .append(" se registraron ").append(c.totalMovimientos())
          .append(" movimientos en sus cuentas: ")
          .append(c.cantidadDepositos()).append(" depósito(s) por un total de ")
          .append(c.sumaDepositos()).append(", y ")
          .append(c.cantidadRetiros()).append(" retiro(s) por un total de ")
          .append(c.sumaRetiros().abs()).append(". ");
        sb.append("El saldo neto del periodo fue de ").append(c.saldoNeto()).append(". ");
        sb.append("Le recordamos revisar el detalle del estado de cuenta para verificar cada operación.");
        return sb.toString();
    }

    @Override
    public String proveedor() {
        return "plantilla-local";
    }
}
