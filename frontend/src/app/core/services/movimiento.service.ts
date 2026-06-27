import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Movimiento, MovimientoRequest } from '../../shared/models/movimiento.model';

@Injectable({ providedIn: 'root' })
export class MovimientoService {
  private readonly base = `${environment.cuentaApi}/movimientos`;

  constructor(private http: HttpClient) {}

  list(numeroCuenta?: string): Observable<Movimiento[]> {
    if (numeroCuenta) {
      return this.http.get<Movimiento[]>(this.base, { params: { numeroCuenta } });
    }
    return this.http.get<Movimiento[]>(this.base);
  }

  create(req: MovimientoRequest, idempotencyKey: string): Observable<Movimiento> {
    const headers = new HttpHeaders({ 'Idempotency-Key': idempotencyKey });
    return this.http.post<Movimiento>(this.base, req, { headers });
  }
}
