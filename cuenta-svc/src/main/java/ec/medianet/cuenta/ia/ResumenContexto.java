package ec.medianet.cuenta.ia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Datos PRE-AGREGADOS por el backend para alimentar al generador de resumen.
 * Política: el LLM SOLO redacta; los números los provee el backend (auditable,
 * determinístico, sin alucinaciones de cifras).
 */
public record ResumenContexto(
        String clienteId,
        String nombreCliente,
        LocalDate desde,
        LocalDate hasta,
        int totalMovimientos,
        int cantidadDepositos,
        int cantidadRetiros,
        BigDecimal sumaDepositos,
        BigDecimal sumaRetiros,
        BigDecimal saldoNeto,
        BigDecimal saldoActual,
        List<MovimientoBreve> topMovimientos
) {
    public record MovimientoBreve(String fecha, String tipo, BigDecimal valor) { }
}
