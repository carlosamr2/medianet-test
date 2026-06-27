export interface Cliente {
  clienteId: string;
  nombre: string;
  genero: string;
  edad: number;
  identificacion: string;
  direccion: string;
  telefono: string;
  estado: boolean;
}

// El clienteId NO se envia al crear/editar: lo genera el backend (CLIxxx).
// Sirve para POST (crear) y PUT (editar): mismos 8 campos.
export interface ClienteRequest {
  nombre: string;
  genero: string;
  edad: number;
  identificacion: string;
  direccion: string;
  telefono: string;
  contrasena: string;
  estado: boolean;
}
