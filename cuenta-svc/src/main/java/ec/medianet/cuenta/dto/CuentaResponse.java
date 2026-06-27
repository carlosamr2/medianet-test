package ec.medianet.cuenta.dto;

import java.math.BigDecimal;

public record CuentaResponse(
        String numeroCuenta,
        String tipoCuenta,
        BigDecimal saldoInicial,
        BigDecimal saldo,
        Boolean estado,
        String clienteId,
        String nombreCliente
) { }
