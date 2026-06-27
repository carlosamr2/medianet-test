import { Component } from '@angular/core';

@Component({
  selector: 'app-root',
  template: `
    <mat-toolbar color="primary">
      <span>Banco Prueba</span>
      <span class="spacer"></span>
      <a mat-button disableRipple routerLink="/clientes" routerLinkActive="active">
        <mat-icon>people</mat-icon> Clientes
      </a>
      <a mat-button disableRipple routerLink="/cuentas" routerLinkActive="active">
        <mat-icon>account_balance</mat-icon> Cuentas
      </a>
      <a mat-button disableRipple routerLink="/movimientos" routerLinkActive="active">
        <mat-icon>swap_horiz</mat-icon> Movimientos
      </a>
      <a mat-button disableRipple routerLink="/reportes" routerLinkActive="active">
        <mat-icon>receipt_long</mat-icon> Reportes
      </a>
    </mat-toolbar>

    <main class="app-shell">
      <router-outlet></router-outlet>
    </main>
  `,
  styles: [`
    .spacer { flex: 1 1 auto; }
    a[routerLinkActive].active { font-weight: 700; border-bottom: 2px solid #fff; border-radius: 0; }
    :host ::ng-deep mat-toolbar a.mat-button .mat-button-focus-overlay { opacity: 0 !important; }
    /* Bootstrap define a:hover { color } global; como los links del toolbar son <a>,
       el texto cambiaba de color al hover. Lo fijamos en blanco en todos los estados. */
    :host ::ng-deep mat-toolbar a.mat-button,
    :host ::ng-deep mat-toolbar a.mat-button:hover,
    :host ::ng-deep mat-toolbar a.mat-button:focus,
    :host ::ng-deep mat-toolbar a.mat-button:active { color: #fff !important; }
  `]
})
export class AppComponent { }
