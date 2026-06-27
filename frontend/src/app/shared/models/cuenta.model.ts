export interface Cuenta {
  numeroCuenta: string;
  tipoCuenta: string;
  saldoInicial: number;
  saldo: number;
  estado: boolean;
  clienteId: string;
  nombreCliente: string;
}

export interface CuentaRequest {
  numeroCuenta: string;
  tipoCuenta: string;
  saldoInicial: number;
  estado: boolean;
  clienteId: string;
}
