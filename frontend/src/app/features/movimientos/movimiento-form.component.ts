import { Component, EventEmitter, Output } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MovimientoService } from '../../core/services/movimiento.service';
import { TipoMovimiento } from '../../shared/models/movimiento.model';

@Component({
  selector: 'app-movimiento-form',
  template: `
    <mat-card>
      <mat-card-title>Nuevo movimiento</mat-card-title>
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
                <mat-label>Tipo de movimiento</mat-label>
                <mat-select formControlName="tipoMovimiento">
                  <mat-option value="DEPOSITO">DEPOSITO</mat-option>
                  <mat-option value="RETIRO">RETIRO</mat-option>
                </mat-select>
              </mat-form-field>
            </div>
            <div class="col-md-4">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Valor</mat-label>
                <input matInput type="number" formControlName="valor">
              </mat-form-field>
            </div>
          </div>
          <button mat-raised-button color="primary" type="submit" [disabled]="form.invalid || cargando">
            <mat-icon>save</mat-icon> Registrar
          </button>
        </form>
      </mat-card-content>
    </mat-card>
  `
})
export class MovimientoFormComponent {
  @Output() creado = new EventEmitter<void>();

  cargando = false;

  form = this.fb.group({
    numeroCuenta: ['', Validators.required],
    tipoMovimiento: ['DEPOSITO' as TipoMovimiento, Validators.required],
    valor: [0, [Validators.required, Validators.min(0.01)]]
  });

  constructor(
    private fb: FormBuilder,
    private svc: MovimientoService,
    private snack: MatSnackBar
  ) {}

  onSubmit(): void {
    if (this.form.invalid) { return; }
    this.cargando = true;
    const v = this.form.value;
    const req = {
      numeroCuenta: v.numeroCuenta!,
      tipoMovimiento: v.tipoMovimiento! as TipoMovimiento,
      valor: v.valor!
    };
    // Idempotency-Key garantiza que un reintento accidental no duplique el movimiento.
    const key = (typeof crypto !== 'undefined' && (crypto as any).randomUUID)
      ? (crypto as any).randomUUID()
      : `${Date.now()}-${Math.random().toString(36).slice(2)}`;
    this.svc.create(req, key).subscribe({
      next: () => { this.cargando = false; this.creado.emit(); },
      error: e => {
        this.cargando = false;
        this.snack.open('Error: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 5000 });
      }
    });
  }
}
