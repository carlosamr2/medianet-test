package ec.medianet.cuenta.ia;

import java.time.LocalDate;

public record ResumenResponse(
        String clienteId,
        String nombreCliente,
        LocalDate desde,
        LocalDate hasta,
        String proveedor,
        String resumen,
        boolean usoFallback,
        ResumenContexto contexto
) { }
