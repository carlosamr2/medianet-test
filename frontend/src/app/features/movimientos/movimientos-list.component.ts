import { Component, OnInit } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MovimientoService } from '../../core/services/movimiento.service';
import { Movimiento } from '../../shared/models/movimiento.model';

@Component({
  selector: 'app-movimientos-list',
  template: `
    <mat-card class="mb-3">
      <mat-card-title>Movimientos</mat-card-title>
      <mat-card-content>
        <div *ngIf="cargando" style="display:flex; justify-content:center; padding:24px;">
          <mat-spinner diameter="40"></mat-spinner>
        </div>

        <table mat-table [dataSource]="movimientos" class="full-width mat-elevation-z1" *ngIf="!cargando">
          <ng-container matColumnDef="id">
            <th mat-header-cell *matHeaderCellDef>ID</th>
            <td mat-cell *matCellDef="let m">{{ m.id }}</td>
          </ng-container>
          <ng-container matColumnDef="numeroCuenta">
            <th mat-header-cell *matHeaderCellDef>Número Cuenta</th>
            <td mat-cell *matCellDef="let m">{{ m.numeroCuenta }}</td>
          </ng-container>
          <ng-container matColumnDef="fecha">
            <th mat-header-cell *matHeaderCellDef>Fecha</th>
            <td mat-cell *matCellDef="let m">{{ m.fecha }}</td>
          </ng-container>
          <ng-container matColumnDef="tipoMovimiento">
            <th mat-header-cell *matHeaderCellDef>Tipo</th>
            <td mat-cell *matCellDef="let m">{{ m.tipoMovimiento }}</td>
          </ng-container>
          <ng-container matColumnDef="valor">
            <th mat-header-cell *matHeaderCellDef>Valor</th>
            <td mat-cell *matCellDef="let m">{{ m.valor }}</td>
          </ng-container>
          <ng-container matColumnDef="saldo">
            <th mat-header-cell *matHeaderCellDef>Saldo</th>
            <td mat-cell *matCellDef="let m">{{ m.saldo }}</td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="columnas"></tr>
          <tr mat-row *matRowDef="let row; columns: columnas"></tr>
        </table>
      </mat-card-content>
      <mat-card-actions class="d-flex justify-content-start px-2">
        <button mat-raised-button color="primary" (click)="nuevo()">
          <mat-icon>add</mat-icon>
          {{ mostrarForm ? 'Cancelar' : 'Nuevo movimiento' }}
        </button>
      </mat-card-actions>
    </mat-card>

    <app-movimiento-form
      *ngIf="mostrarForm"
      (creado)="onCreado()"></app-movimiento-form>
  `
})
export class MovimientosListComponent implements OnInit {
  movimientos: Movimiento[] = [];
  columnas = ['id', 'numeroCuenta', 'fecha', 'tipoMovimiento', 'valor', 'saldo'];
  cargando = false;
  mostrarForm = false;

  constructor(private svc: MovimientoService, private snack: MatSnackBar) { }

  ngOnInit(): void { this.cargar(); }

  cargar(): void {
    this.cargando = true;
    this.svc.list().subscribe({
      next: m => { this.movimientos = m; this.cargando = false; },
      error: e => {
        this.cargando = false;
        this.snack.open('Error cargando movimientos: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 4000 });
      }
    });
  }

  nuevo(): void {
    this.mostrarForm = !this.mostrarForm;
  }

  onCreado(): void {
    this.mostrarForm = false;
    this.cargar();
    this.snack.open('Movimiento registrado', 'OK', { duration: 2000 });
  }
}
