package ec.medianet.cuenta.dto;

import ec.medianet.cuenta.domain.TipoMovimiento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MovimientoRequest(
        @NotBlank @Size(max = 30) String numeroCuenta,
        @NotNull TipoMovimiento tipoMovimiento,
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal valor
) { }
