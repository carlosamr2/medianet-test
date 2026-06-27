// Las claves JSON respetan EXACTAMENTE el contrato del backend (F4), incluyendo
// espacios y mayúsculas. No renombrar.
export interface ReporteRow {
  Fecha: string;
  Cliente: string;
  'Numero Cuenta': string;
  Tipo: string;
  'Saldo Inicial': number;
  Estado: boolean;
  Movimiento: number;
  'Saldo Disponible': number;
}

export interface ResumenIaResponse {
  clienteId: string;
  nombreCliente: string;
  desde: string;
  hasta: string;
  proveedor: string;
  resumen: string;
  usoFallback: boolean;
  contexto: {
    totalMovimientos: number;
    cantidadDepositos: number;
    cantidadRetiros: number;
    sumaDepositos: number;
    sumaRetiros: number;
    saldoNeto: number;
    saldoActual: number;
  };
}
