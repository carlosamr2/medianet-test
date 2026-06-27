package ec.medianet.cuenta.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CuentaRequest(
        @NotBlank @Size(max = 30) String numeroCuenta,
        @NotBlank @Size(max = 20) String tipoCuenta,
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal saldoInicial,
        @NotNull Boolean estado,
        @NotBlank @Size(max = 50) String clienteId
) { }
