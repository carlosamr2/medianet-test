package ec.medianet.cliente.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record ClientePatch(
        @Size(max = 120) String nombre,
        @Size(max = 20) String genero,
        @Min(0) Integer edad,
        @Size(max = 30) String identificacion,
        @Size(max = 200) String direccion,
        @Size(max = 30) String telefono,
        @Size(min = 4, max = 120) String contrasena,
        Boolean estado
) { }
