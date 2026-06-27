import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Cuenta, CuentaRequest } from '../../shared/models/cuenta.model';

@Injectable({ providedIn: 'root' })
export class CuentaService {
  private readonly base = `${environment.cuentaApi}/cuentas`;

  constructor(private http: HttpClient) {}

  list(): Observable<Cuenta[]> {
    return this.http.get<Cuenta[]>(this.base);
  }

  create(req: CuentaRequest): Observable<Cuenta> {
    return this.http.post<Cuenta>(this.base, req);
  }
}
