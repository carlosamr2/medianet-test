package ec.medianet.cuenta.dto;

import jakarta.validation.constraints.Size;

public record CuentaPatch(
        @Size(max = 20) String tipoCuenta,
        Boolean estado
) { }
