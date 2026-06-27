package ec.medianet.cuenta.mapper;

import ec.medianet.cuenta.domain.Cuenta;
import ec.medianet.cuenta.domain.Movimiento;
import ec.medianet.cuenta.dto.CuentaPatch;
import ec.medianet.cuenta.dto.CuentaRequest;
import ec.medianet.cuenta.dto.CuentaResponse;
import ec.medianet.cuenta.dto.CuentaUpdate;
import ec.medianet.cuenta.dto.MovimientoResponse;
import org.springframework.stereotype.Component;

@Component
public class CuentaMapper {

    public Cuenta toEntity(CuentaRequest r, String nombreCliente) {
        Cuenta c = new Cuenta();
        c.setNumeroCuenta(r.numeroCuenta());
        c.setTipoCuenta(r.tipoCuenta());
        c.setSaldoInicial(r.saldoInicial());
        c.setSaldo(r.saldoInicial());
        c.setEstado(r.estado());
        c.setClienteId(r.clienteId());
        c.setNombreCliente(nombreCliente);
        return c;
    }

    public void update(Cuenta c, CuentaUpdate u) {
        c.setTipoCuenta(u.tipoCuenta());
        c.setEstado(u.estado());
    }

    public void patch(Cuenta c, CuentaPatch p) {
        if (p.tipoCuenta() != null) c.setTipoCuenta(p.tipoCuenta());
        if (p.estado() != null) c.setEstado(p.estado());
    }

    public CuentaResponse toResponse(Cuenta c) {
        return new CuentaResponse(
                c.getNumeroCuenta(),
                c.getTipoCuenta(),
                c.getSaldoInicial(),
                c.getSaldo(),
                c.getEstado(),
                c.getClienteId(),
                c.getNombreCliente()
        );
    }

    public MovimientoResponse toResponse(Movimiento m) {
        return new MovimientoResponse(
                m.getId(),
                m.getCuenta().getNumeroCuenta(),
                m.getFecha(),
                m.getTipoMovimiento(),
                m.getValor(),
                m.getSaldo(),
                m.getIdempotencyKey()
        );
    }
}
