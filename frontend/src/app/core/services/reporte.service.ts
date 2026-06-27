import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ReporteRow, ResumenIaResponse } from '../../shared/models/reporte.model';

@Injectable({ providedIn: 'root' })
export class ReporteService {
  private readonly base = `${environment.cuentaApi}/reportes`;

  constructor(private http: HttpClient) {}

  // La prueba exige el rango como un solo parámetro: fecha=dd/mm/yyyy-dd/mm/yyyy.
  // desde/hasta llegan ya formateados como dd/mm/yyyy desde el componente.
  reporte(cliente: string, desde: string, hasta: string): Observable<ReporteRow[]> {
    const params = new HttpParams()
      .set('cliente', cliente)
      .set('fecha', `${desde}-${hasta}`);
    return this.http.get<ReporteRow[]>(this.base, { params });
  }

  resumenIa(cliente: string, desde: string, hasta: string): Observable<ResumenIaResponse> {
    const params = new HttpParams().set('fecha', `${desde}-${hasta}`);
    return this.http.get<ResumenIaResponse>(`${this.base}/${cliente}/resumen-ia`, { params });
  }
}
