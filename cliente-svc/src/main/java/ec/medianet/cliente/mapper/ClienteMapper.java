package ec.medianet.cliente.mapper;

import ec.medianet.cliente.domain.Cliente;
import ec.medianet.cliente.dto.ClientePatch;
import ec.medianet.cliente.dto.ClienteRequest;
import ec.medianet.cliente.dto.ClienteResponse;
import ec.medianet.cliente.dto.ClienteUpdate;
import org.springframework.stereotype.Component;

@Component
public class ClienteMapper {

    public Cliente toEntity(ClienteRequest r) {
        Cliente c = new Cliente();
        // clienteId NO se asigna aquí — lo genera ClienteService.create (auto-incremental CLIxxx)
        c.setNombre(r.nombre());
        c.setGenero(r.genero());
        c.setEdad(r.edad());
        c.setIdentificacion(r.identificacion());
        c.setDireccion(r.direccion());
        c.setTelefono(r.telefono());
        c.setContrasena(r.contrasena());
        c.setEstado(r.estado());
        return c;
    }

    public void update(Cliente c, ClienteUpdate u) {
        c.setNombre(u.nombre());
        c.setGenero(u.genero());
        c.setEdad(u.edad());
        c.setIdentificacion(u.identificacion());
        c.setDireccion(u.direccion());
        c.setTelefono(u.telefono());
        c.setContrasena(u.contrasena());
        c.setEstado(u.estado());
    }

    public void patch(Cliente c, ClientePatch p) {
        if (p.nombre() != null) c.setNombre(p.nombre());
        if (p.genero() != null) c.setGenero(p.genero());
        if (p.edad() != null) c.setEdad(p.edad());
        if (p.identificacion() != null) c.setIdentificacion(p.identificacion());
        if (p.direccion() != null) c.setDireccion(p.direccion());
        if (p.telefono() != null) c.setTelefono(p.telefono());
        if (p.contrasena() != null) c.setContrasena(p.contrasena());
        if (p.estado() != null) c.setEstado(p.estado());
    }

    public ClienteResponse toResponse(Cliente c) {
        return new ClienteResponse(
                c.getClienteId(),
                c.getNombre(),
                c.getGenero(),
                c.getEdad(),
                c.getIdentificacion(),
                c.getDireccion(),
                c.getTelefono(),
                c.getEstado()
        );
    }
}
