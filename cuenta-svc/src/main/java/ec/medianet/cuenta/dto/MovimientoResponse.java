package ec.medianet.cuenta.dto;

import ec.medianet.cuenta.domain.TipoMovimiento;

import java.math.BigDecimal;
import java.time.Instant;

public record MovimientoResponse(
        Long id,
        String numeroCuenta,
        Instant fecha,
        TipoMovimiento tipoMovimiento,
        BigDecimal valor,
        BigDecimal saldo,
        String idempotencyKey
) { }
