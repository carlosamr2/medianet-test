export type TipoMovimiento = 'DEPOSITO' | 'RETIRO';

export interface Movimiento {
  id: number;
  numeroCuenta: string;
  fecha: string;
  tipoMovimiento: TipoMovimiento;
  valor: number;
  saldo: number;
}

export interface MovimientoRequest {
  numeroCuenta: string;
  tipoMovimiento: TipoMovimiento;
  valor: number;
}
