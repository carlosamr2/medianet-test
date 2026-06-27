import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Cliente, ClienteRequest } from '../../shared/models/cliente.model';

@Injectable({ providedIn: 'root' })
export class ClienteService {
  private readonly base = `${environment.clienteApi}/clientes`;

  constructor(private http: HttpClient) {}

  list(): Observable<Cliente[]> {
    return this.http.get<Cliente[]>(this.base);
  }

  get(clienteId: string): Observable<Cliente> {
    return this.http.get<Cliente>(`${this.base}/${clienteId}`);
  }

  create(req: ClienteRequest): Observable<Cliente> {
    return this.http.post<Cliente>(this.base, req);
  }

  update(clienteId: string, req: ClienteRequest): Observable<Cliente> {
    return this.http.put<Cliente>(`${this.base}/${clienteId}`, req);
  }

  delete(clienteId: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/${clienteId}`);
  }
}
