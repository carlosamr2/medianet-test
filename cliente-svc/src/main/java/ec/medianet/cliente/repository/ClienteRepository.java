package ec.medianet.cliente.repository;

import ec.medianet.cliente.domain.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByClienteId(String clienteId);
    boolean existsByClienteId(String clienteId);
    boolean existsByIdentificacion(String identificacion);
    void deleteByClienteId(String clienteId);

    @Query("select max(c.clienteId) from Cliente c")
    Optional<String> findMaxClienteId();
}
