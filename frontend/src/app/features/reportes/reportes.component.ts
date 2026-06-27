import { Component } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ReporteService } from '../../core/services/reporte.service';
import { ReporteRow, ResumenIaResponse } from '../../shared/models/reporte.model';

@Component({
  selector: 'app-reportes',
  template: `
    <mat-card class="mb-3">
      <mat-card-title>Estado de cuenta</mat-card-title>
      <mat-card-content>
        <form [formGroup]="form" (ngSubmit)="cargar()" class="row g-2 align-items-center">
          <div class="col-md-3">
            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Cliente ID</mat-label>
              <input matInput formControlName="cliente" placeholder="CLI002">
            </mat-form-field>
          </div>
          <div class="col-md-3">
            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Desde</mat-label>
              <input matInput [matDatepicker]="picker1" formControlName="desde">
              <mat-datepicker-toggle matSuffix [for]="picker1"></mat-datepicker-toggle>
              <mat-datepicker #picker1></mat-datepicker>
            </mat-form-field>
          </div>
          <div class="col-md-3">
            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Hasta</mat-label>
              <input matInput [matDatepicker]="picker2" formControlName="hasta">
              <mat-datepicker-toggle matSuffix [for]="picker2"></mat-datepicker-toggle>
              <mat-datepicker #picker2></mat-datepicker>
            </mat-form-field>
          </div>
          <div class="col-md-3 d-flex align-items-center">
            <button mat-raised-button color="primary" type="submit" [disabled]="form.invalid || cargando">
              <mat-icon>search</mat-icon> Consultar
            </button>
          </div>
        </form>

        <div *ngIf="cargando" style="display:flex; justify-content:center; padding:24px;">
          <mat-spinner diameter="40"></mat-spinner>
        </div>

        <table mat-table [dataSource]="filas" class="full-width mat-elevation-z1" *ngIf="!cargando && filas.length > 0">
          <ng-container matColumnDef="Fecha">
            <th mat-header-cell *matHeaderCellDef>Fecha</th>
            <td mat-cell *matCellDef="let r">{{ r.Fecha }}</td>
          </ng-container>
          <ng-container matColumnDef="Cliente">
            <th mat-header-cell *matHeaderCellDef>Cliente</th>
            <td mat-cell *matCellDef="let r">{{ r.Cliente }}</td>
          </ng-container>
          <ng-container matColumnDef="NumeroCuenta">
            <th mat-header-cell *matHeaderCellDef>N° Cuenta</th>
            <td mat-cell *matCellDef="let r">{{ r['Numero Cuenta'] }}</td>
          </ng-container>
          <ng-container matColumnDef="Tipo">
            <th mat-header-cell *matHeaderCellDef>Tipo</th>
            <td mat-cell *matCellDef="let r">{{ r.Tipo }}</td>
          </ng-container>
          <ng-container matColumnDef="SaldoInicial">
            <th mat-header-cell *matHeaderCellDef class="text-end">Saldo Inicial</th>
            <td mat-cell *matCellDef="let r" class="text-end">{{ r['Saldo Inicial'] | number:'1.2-2' }}</td>
          </ng-container>
          <ng-container matColumnDef="Estado">
            <th mat-header-cell *matHeaderCellDef>Estado</th>
            <td mat-cell *matCellDef="let r">{{ r.Estado ? 'Activo' : 'Inactivo' }}</td>
          </ng-container>
          <ng-container matColumnDef="Movimiento">
            <th mat-header-cell *matHeaderCellDef class="text-end">Movimiento</th>
            <td mat-cell *matCellDef="let r" class="text-end" [style.color]="r.Movimiento < 0 ? '#c62828' : '#2e7d32'">
              {{ r.Movimiento | number:'1.2-2' }}
            </td>
          </ng-container>
          <ng-container matColumnDef="SaldoDisponible">
            <th mat-header-cell *matHeaderCellDef class="text-end">Saldo Disponible</th>
            <td mat-cell *matCellDef="let r" class="text-end"><b>{{ r['Saldo Disponible'] | number:'1.2-2' }}</b></td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="columnas"></tr>
          <tr mat-row *matRowDef="let row; columns: columnas"></tr>
        </table>

        <p *ngIf="!cargando && filas.length === 0 && consultado">Sin movimientos en el periodo.</p>
      </mat-card-content>
      <mat-card-actions *ngIf="filas.length > 0" class="d-flex justify-content-start align-items-center px-2">
        <button mat-raised-button color="accent" (click)="resumenIa()" [disabled]="cargandoResumen">
          <mat-icon>auto_awesome</mat-icon> Explicar mi estado de cuenta
        </button>
      </mat-card-actions>
    </mat-card>

    <mat-card *ngIf="resumen" class="mb-3">
      <mat-card-title>Resumen narrativo</mat-card-title>
      <mat-card-subtitle>
        Proveedor: <code>{{ resumen.proveedor }}</code>
        <span *ngIf="resumen.usoFallback" style="color:#ef6c00; margin-left:8px;">(fallback)</span>
      </mat-card-subtitle>
      <mat-card-content>
        <p style="font-size:1.05rem; line-height:1.5;">{{ resumen.resumen }}</p>
        <div class="row g-2" style="font-size:.9rem; color:#555;">
          <div class="col-md-3">Movimientos: <b>{{ resumen.contexto.totalMovimientos }}</b></div>
          <div class="col-md-3">Depósitos: <b>{{ resumen.contexto.cantidadDepositos }}</b></div>
          <div class="col-md-3">Retiros: <b>{{ resumen.contexto.cantidadRetiros }}</b></div>
          <div class="col-md-3">Saldo neto: <b>{{ resumen.contexto.saldoNeto | number:'1.2-2' }}</b></div>
        </div>
      </mat-card-content>
    </mat-card>
  `,
  styles: [`.text-end { text-align: right; }`]
})
export class ReportesComponent {
  filas: ReporteRow[] = [];
  resumen: ResumenIaResponse | null = null;
  cargando = false;
  cargandoResumen = false;
  consultado = false;
  columnas = ['Fecha', 'Cliente', 'NumeroCuenta', 'Tipo', 'SaldoInicial', 'Estado', 'Movimiento', 'SaldoDisponible'];

  form = this.fb.group({
    cliente: ['CLI002', Validators.required],
    desde: [new Date('2022-02-01'), Validators.required],
    hasta: [new Date('2022-02-28'), Validators.required]
  });

  constructor(private fb: FormBuilder, private svc: ReporteService, private snack: MatSnackBar) { }

  // La prueba exige el rango como dd/mm/yyyy (ej: 10/10/2010-25/10/2010).
  private formatFecha(d: Date | string | null): string {
    if (!d) return '';
    const date = d instanceof Date ? d : new Date(d);
    const dd = String(date.getDate()).padStart(2, '0');
    const mm = String(date.getMonth() + 1).padStart(2, '0');
    const yyyy = date.getFullYear();
    return `${dd}/${mm}/${yyyy}`;
  }

  cargar(): void {
    if (this.form.invalid) return;
    this.cargando = true;
    this.resumen = null;
    const v = this.form.value;
    this.svc.reporte(v.cliente!, this.formatFecha(v.desde!), this.formatFecha(v.hasta!)).subscribe({
      next: rows => {
        this.filas = rows;
        this.cargando = false;
        this.consultado = true;
      },
      error: e => {
        this.cargando = false;
        this.snack.open('Error: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 5000 });
      }
    });
  }

  resumenIa(): void {
    const v = this.form.value;
    this.cargandoResumen = true;
    this.svc.resumenIa(v.cliente!, this.formatFecha(v.desde!), this.formatFecha(v.hasta!)).subscribe({
      next: r => { this.resumen = r; this.cargandoResumen = false; },
      error: e => {
        this.cargandoResumen = false;
        this.snack.open('Error resumen-IA: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 5000 });
      }
    });
  }
}
