package ec.medianet.cuenta.repository;

import ec.medianet.cuenta.domain.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    Optional<Movimiento> findByIdempotencyKey(String idempotencyKey);

    List<Movimiento> findByCuenta_NumeroCuentaOrderByFechaAsc(String numeroCuenta);

    @Query("""
           SELECT m FROM Movimiento m
           JOIN FETCH m.cuenta c
           WHERE c.clienteId = :clienteId
             AND m.fecha >= :desde
             AND m.fecha <  :hasta
           ORDER BY m.fecha ASC
           """)
    List<Movimiento> reporteByCliente(@Param("clienteId") String clienteId,
                                      @Param("desde") Instant desde,
                                      @Param("hasta") Instant hasta);
}
