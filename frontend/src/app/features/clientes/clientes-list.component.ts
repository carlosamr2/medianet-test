import { Component, OnInit } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ClienteService } from '../../core/services/cliente.service';
import { Cliente } from '../../shared/models/cliente.model';

@Component({
  selector: 'app-clientes-list',
  template: `
    <mat-card class="mb-3">
      <mat-card-title>Clientes</mat-card-title>
      <mat-card-content>
        <div *ngIf="cargando" style="display:flex; justify-content:center; padding:24px;">
          <mat-spinner diameter="40"></mat-spinner>
        </div>

        <table mat-table [dataSource]="clientes" class="full-width mat-elevation-z1" *ngIf="!cargando">
          <ng-container matColumnDef="clienteId">
            <th mat-header-cell *matHeaderCellDef>Cliente ID</th>
            <td mat-cell *matCellDef="let c">{{ c.clienteId }}</td>
          </ng-container>
          <ng-container matColumnDef="nombre">
            <th mat-header-cell *matHeaderCellDef>Nombre</th>
            <td mat-cell *matCellDef="let c">{{ c.nombre }}</td>
          </ng-container>
          <ng-container matColumnDef="identificacion">
            <th mat-header-cell *matHeaderCellDef>Identificación</th>
            <td mat-cell *matCellDef="let c">{{ c.identificacion }}</td>
          </ng-container>
          <ng-container matColumnDef="telefono">
            <th mat-header-cell *matHeaderCellDef>Teléfono</th>
            <td mat-cell *matCellDef="let c">{{ c.telefono }}</td>
          </ng-container>
          <ng-container matColumnDef="estado">
            <th mat-header-cell *matHeaderCellDef>Estado</th>
            <td mat-cell *matCellDef="let c">{{ c.estado ? 'Activo' : 'Inactivo' }}</td>
          </ng-container>
          <ng-container matColumnDef="acciones">
            <th mat-header-cell *matHeaderCellDef>Acciones</th>
            <td mat-cell *matCellDef="let c">
              <button mat-icon-button color="primary" (click)="editar(c)" title="Editar">
                <mat-icon>edit</mat-icon>
              </button>
              <button mat-icon-button color="warn" (click)="eliminar(c)" title="Eliminar">
                <mat-icon>delete</mat-icon>
              </button>
            </td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="columnas"></tr>
          <tr mat-row *matRowDef="let row; columns: columnas"></tr>
        </table>
      </mat-card-content>
      <mat-card-actions class="d-flex justify-content-start px-2">
        <button mat-raised-button color="primary" (click)="nuevo()">
          <mat-icon>add</mat-icon>
          {{ mostrarForm && !clienteEditar ? 'Cancelar' : 'Nuevo cliente' }}
        </button>
      </mat-card-actions>
    </mat-card>

    <app-cliente-form
      *ngIf="mostrarForm"
      [cliente]="clienteEditar"
      (guardado)="onGuardado()"></app-cliente-form>
  `
})
export class ClientesListComponent implements OnInit {
  clientes: Cliente[] = [];
  columnas = ['clienteId', 'nombre', 'identificacion', 'telefono', 'estado', 'acciones'];
  cargando = false;
  mostrarForm = false;
  clienteEditar: Cliente | null = null;

  constructor(private svc: ClienteService, private snack: MatSnackBar) { }

  ngOnInit(): void { this.cargar(); }

  cargar(): void {
    this.cargando = true;
    this.svc.list().subscribe({
      next: c => { this.clientes = c; this.cargando = false; },
      error: e => {
        this.cargando = false;
        this.snack.open('Error cargando clientes: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 4000 });
      }
    });
  }

  nuevo(): void {
    // Toggle del form en modo creación.
    if (this.mostrarForm && !this.clienteEditar) {
      this.mostrarForm = false;
    } else {
      this.clienteEditar = null;
      this.mostrarForm = true;
    }
  }

  editar(c: Cliente): void {
    this.clienteEditar = c;
    this.mostrarForm = true;
  }

  eliminar(c: Cliente): void {
    if (!confirm(`¿Eliminar al cliente ${c.clienteId} (${c.nombre})?`)) { return; }
    this.svc.delete(c.clienteId).subscribe({
      next: () => { this.cargar(); this.snack.open('Cliente eliminado', 'OK', { duration: 2000 }); },
      error: e => this.snack.open('Error eliminando: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 4000 })
    });
  }

  onGuardado(): void {
    const editaba = !!this.clienteEditar;
    this.mostrarForm = false;
    this.clienteEditar = null;
    this.cargar();
    this.snack.open(editaba ? 'Cliente actualizado' : 'Cliente creado', 'OK', { duration: 2000 });
  }
}
