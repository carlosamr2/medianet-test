package ec.medianet.cuenta.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Proyección del cliente devuelto por cliente-svc; ignoramos campos extra para
 * mantener el contrato resiliente a evoluciones del servicio remoto.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ClienteSummary(
        String clienteId,
        String nombre,
        Boolean estado
) { }
