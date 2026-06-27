import { Component, OnInit } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { CuentaService } from '../../core/services/cuenta.service';
import { Cuenta } from '../../shared/models/cuenta.model';

@Component({
  selector: 'app-cuentas-list',
  template: `
    <mat-card class="mb-3">
      <mat-card-title>Cuentas</mat-card-title>
      <mat-card-content>
        <div *ngIf="cargando" style="display:flex; justify-content:center; padding:24px;">
          <mat-spinner diameter="40"></mat-spinner>
        </div>

        <table mat-table [dataSource]="cuentas" class="full-width mat-elevation-z1" *ngIf="!cargando">
          <ng-container matColumnDef="numeroCuenta">
            <th mat-header-cell *matHeaderCellDef>Número</th>
            <td mat-cell *matCellDef="let c">{{ c.numeroCuenta }}</td>
          </ng-container>
          <ng-container matColumnDef="tipoCuenta">
            <th mat-header-cell *matHeaderCellDef>Tipo</th>
            <td mat-cell *matCellDef="let c">{{ c.tipoCuenta }}</td>
          </ng-container>
          <ng-container matColumnDef="saldo">
            <th mat-header-cell *matHeaderCellDef>Saldo</th>
            <td mat-cell *matCellDef="let c">{{ c.saldo }}</td>
          </ng-container>
          <ng-container matColumnDef="estado">
            <th mat-header-cell *matHeaderCellDef>Estado</th>
            <td mat-cell *matCellDef="let c">{{ c.estado ? 'Activa' : 'Inactiva' }}</td>
          </ng-container>
          <ng-container matColumnDef="clienteId">
            <th mat-header-cell *matHeaderCellDef>Cliente ID</th>
            <td mat-cell *matCellDef="let c">{{ c.clienteId }}</td>
          </ng-container>
          <ng-container matColumnDef="nombreCliente">
            <th mat-header-cell *matHeaderCellDef>Nombre Cliente</th>
            <td mat-cell *matCellDef="let c">{{ c.nombreCliente }}</td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="columnas"></tr>
          <tr mat-row *matRowDef="let row; columns: columnas"></tr>
        </table>
      </mat-card-content>
      <mat-card-actions class="d-flex justify-content-start px-2">
        <button mat-raised-button color="primary" (click)="nuevo()">
          <mat-icon>add</mat-icon>
          {{ mostrarForm ? 'Cancelar' : 'Nueva cuenta' }}
        </button>
      </mat-card-actions>
    </mat-card>

    <app-cuenta-form
      *ngIf="mostrarForm"
      (creado)="onCreado()"></app-cuenta-form>
  `
})
export class CuentasListComponent implements OnInit {
  cuentas: Cuenta[] = [];
  columnas = ['numeroCuenta', 'tipoCuenta', 'saldo', 'estado', 'clienteId', 'nombreCliente'];
  cargando = false;
  mostrarForm = false;

  constructor(private svc: CuentaService, private snack: MatSnackBar) { }

  ngOnInit(): void { this.cargar(); }

  cargar(): void {
    this.cargando = true;
    this.svc.list().subscribe({
      next: c => { this.cuentas = c; this.cargando = false; },
      error: e => {
        this.cargando = false;
        this.snack.open('Error cargando cuentas: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 4000 });
      }
    });
  }

  nuevo(): void {
    this.mostrarForm = !this.mostrarForm;
  }

  onCreado(): void {
    this.mostrarForm = false;
    this.cargar();
    this.snack.open('Cuenta creada', 'OK', { duration: 2000 });
  }
}
