import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ClienteService } from '../../core/services/cliente.service';
import { Cliente } from '../../shared/models/cliente.model';

@Component({
  selector: 'app-cliente-form',
  template: `
    <mat-card>
      <mat-card-title>{{ cliente ? 'Editar cliente ' + cliente.clienteId : 'Nuevo cliente' }}</mat-card-title>
      <mat-card-content>
        <form [formGroup]="form" (ngSubmit)="onSubmit()">
          <div class="row g-2">
            <div class="col-md-6">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Nombre</mat-label>
                <input matInput formControlName="nombre">
              </mat-form-field>
            </div>
            <div class="col-md-3">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Género</mat-label>
                <mat-select formControlName="genero">
                  <mat-option value="M">Masculino</mat-option>
                  <mat-option value="F">Femenino</mat-option>
                </mat-select>
              </mat-form-field>
            </div>
            <div class="col-md-3">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Edad</mat-label>
                <input matInput type="number" formControlName="edad">
              </mat-form-field>
            </div>
            <div class="col-md-6">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Identificación</mat-label>
                <input matInput formControlName="identificacion">
              </mat-form-field>
            </div>
            <div class="col-md-8">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Dirección</mat-label>
                <input matInput formControlName="direccion">
              </mat-form-field>
            </div>
            <div class="col-md-4">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Teléfono</mat-label>
                <input matInput formControlName="telefono">
              </mat-form-field>
            </div>
            <div class="col-md-6">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Contraseña</mat-label>
                <input matInput type="password" formControlName="contrasena">
              </mat-form-field>
            </div>
          </div>
          <button mat-raised-button color="primary" type="submit" [disabled]="form.invalid || cargando">
            <mat-icon>save</mat-icon> {{ cliente ? 'Guardar' : 'Crear' }}
          </button>
        </form>
      </mat-card-content>
    </mat-card>
  `
})
export class ClienteFormComponent implements OnChanges {
  /** Si se pasa un cliente, el form opera en modo edición (PUT); si no, crea (POST). */
  @Input() cliente: Cliente | null = null;
  @Output() guardado = new EventEmitter<void>();

  cargando = false;

  form = this.fb.group({
    nombre: ['', Validators.required],
    genero: ['M', Validators.required],
    edad: [25, [Validators.required, Validators.min(0)]],
    identificacion: ['', Validators.required],
    direccion: ['', Validators.required],
    telefono: ['', Validators.required],
    contrasena: ['', [Validators.required, Validators.minLength(4)]]
  });

  constructor(
    private fb: FormBuilder,
    private svc: ClienteService,
    private snack: MatSnackBar
  ) {}

  // ngOnChanges (no ngOnInit) para recargar el form cada vez que cambia el cliente
  // seleccionado: el componente no se recrea entre ediciones, así que hay que
  // reaccionar al cambio de @Input. Si solo se usara ngOnInit, al editar un
  // segundo cliente el form se quedaría con los datos del primero.
  ngOnChanges(changes: SimpleChanges): void {
    if (!changes['cliente']) { return; }
    // Reset a valores por defecto (limpia también la contraseña).
    this.form.reset({ genero: 'M', edad: 25, contrasena: '' });
    if (this.cliente) {
      // Modo edición: recarga TODO desde el cliente seleccionado. La contraseña
      // no viene del backend (BCrypt): se debe reingresar.
      this.form.patchValue({
        nombre: this.cliente.nombre,
        genero: this.cliente.genero,
        edad: this.cliente.edad,
        identificacion: this.cliente.identificacion,
        direccion: this.cliente.direccion,
        telefono: this.cliente.telefono
      });
    }
  }

  onSubmit(): void {
    if (this.form.invalid) { return; }
    this.cargando = true;
    const v = this.form.value;
    const req = {
      nombre: v.nombre!,
      genero: v.genero!,
      edad: v.edad!,
      identificacion: v.identificacion!,
      direccion: v.direccion!,
      telefono: v.telefono!,
      contrasena: v.contrasena!,
      estado: this.cliente ? this.cliente.estado : true
    };
    const op = this.cliente
      ? this.svc.update(this.cliente.clienteId, req)
      : this.svc.create(req);
    op.subscribe({
      next: () => { this.cargando = false; this.guardado.emit(); },
      error: e => {
        this.cargando = false;
        this.snack.open('Error: ' + (e?.error?.detail ?? e.message), 'OK', { duration: 5000 });
      }
    });
  }
}
