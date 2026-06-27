package ec.medianet.cuenta.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.math.BigDecimal;

/**
 * Una fila del Estado de Cuenta (F4). Las claves JSON respetan exactamente
 * el formato exigido por la prueba técnica, incluyendo espacios.
 */
@JsonPropertyOrder({"Fecha", "Cliente", "Numero Cuenta", "Tipo",
        "Saldo Inicial", "Estado", "Movimiento", "Saldo Disponible"})
public record ReporteRow(
        @JsonProperty("Fecha") String fecha,
        @JsonProperty("Cliente") String cliente,
        @JsonProperty("Numero Cuenta") String numeroCuenta,
        @JsonProperty("Tipo") String tipo,
        @JsonProperty("Saldo Inicial") BigDecimal saldoInicial,
        @JsonProperty("Estado") Boolean estado,
        @JsonProperty("Movimiento") BigDecimal movimiento,
        @JsonProperty("Saldo Disponible") BigDecimal saldoDisponible
) { }
