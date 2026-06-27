package ec.medianet.cuenta.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CuentaUpdate(
        @NotBlank @Size(max = 20) String tipoCuenta,
        @NotNull Boolean estado
) { }
