package ec.medianet.cuenta.dto;

import ec.medianet.cuenta.domain.TipoMovimiento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.time.Instant;

public record MovimientoPatch(
        Instant fecha,
        TipoMovimiento tipoMovimiento,
        @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal valor
) { }
