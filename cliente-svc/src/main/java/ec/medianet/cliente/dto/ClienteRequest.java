package ec.medianet.cliente.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Size(max = 20) String genero,
        @NotNull @Min(0) Integer edad,
        @NotBlank @Size(max = 30) String identificacion,
        @NotBlank @Size(max = 200) String direccion,
        @NotBlank @Size(max = 30) String telefono,
        @NotBlank @Size(min = 4, max = 120) String contrasena,
        @NotNull Boolean estado
) { }
