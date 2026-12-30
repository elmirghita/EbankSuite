import { Routes } from '@angular/router';
import { Account } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { roleGuard } from './guards/role-guard';
import { Releves } from './releves/releves';
import { Credits } from './credits/credits';

export const routes: Routes = [
  { path: 'releves', component: Releves, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Account, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: 'bot', component: BotUi, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: 'credits', component: Credits, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: '**', redirectTo: 'accounts' },
];
