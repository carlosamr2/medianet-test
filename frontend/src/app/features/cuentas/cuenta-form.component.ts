import { Component, EventEmitter, Output } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { MatSnackBar } from '@angular/material/snack-bar';
import { CuentaService } from '../../core/services/cuenta.service';

@Component({
  selector: 'app-cuenta-form',
  template: `
    <mat-card>
      <mat-card-title>Nueva cuenta</mat-card-title>
      <mat-card-content>
        <form [formGroup]="form" (ngSubmit)="onSubmit()">
          <div class="row g-2">
            <div class="col-md-4">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Número de cuenta</mat-label>
                <input matInput formControlName="numeroCuenta">
              </mat-form-field>
            </div>
            <div class="col-md-4">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Tipo de cuenta</mat-label>
                <mat-select formControlName="tipoCuenta">
                  <mat-option value="Ahorros">Ahorros</mat-option>
                  <mat-option value="Corriente">Corriente</mat-option>
                </mat-select>
              </mat-form-field>
            </div>
            <div class="col-md-4">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Saldo inicial</mat-label>
                <input matInput type="number" formControlName="saldoInicial">
              </mat-form-field>
            </div>
            <div class="col-md-6">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Cliente ID (ej CLI001)</mat-label>
                <input matInput formControlName="clienteId">
              </mat-form-field>
            </div>
          </div>
          <button mat-raised-button color="primary" type="submit" [disabled]="form.invalid || cargando">
            <mat-icon>save</mat-icon> Crear
          </button>
        </form>
      </mat-card-content>
    </mat-card>
  `
})
export class CuentaFormComponent {
  @Output() creado = new EventEmitter<void>();

  cargando = false;

  form = this.fb.group({
    numeroCuenta: ['', Validators.required],
    tipoCuenta: ['Ahorros', Validators.required],
    saldoInicial: [0, [Validators.required, Validators.min(0)]],
    clienteId: ['', Validators.required]
  });

  constructor(
    private fb: FormBuilder,
    private svc: CuentaService,
    private snack: MatSnackBar
  ) {}

  onSubmit(): void {
    if (this.form.invalid) { return; }
    this.cargando = true;
    const v = this.form.value;
    const req = {
      numeroCuenta: v.numeroCuenta!,
      tipoCuenta: v.tipoCuenta!,
      saldoInicial: v.saldoInicial!,
      clienteId: v.clienteId!,
      estado: true
    };
    this.svc.create(req).subscribe({
      next: () => { this.cargando = false; this.creado.emit(); },
      error: e => {
        this.cargando = false;
        this.snack.open('Error: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 5000 });
      }
    });
  }
}
