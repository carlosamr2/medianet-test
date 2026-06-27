import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { ClientesListComponent } from './features/clientes/clientes-list.component';
import { CuentasListComponent } from './features/cuentas/cuentas-list.component';
import { MovimientosListComponent } from './features/movimientos/movimientos-list.component';
import { ReportesComponent } from './features/reportes/reportes.component';

const routes: Routes = [
  { path: '', redirectTo: '/clientes', pathMatch: 'full' },
  { path: 'clientes', component: ClientesListComponent },
  { path: 'cuentas', component: CuentasListComponent },
  { path: 'movimientos', component: MovimientosListComponent },
  { path: 'reportes', component: ReportesComponent }
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
