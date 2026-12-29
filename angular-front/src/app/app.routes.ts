import { Routes } from '@angular/router';
import { Account } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { roleGuard } from './guards/role-guard';

export const routes: Routes = [
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Account, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: 'bot', component: BotUi, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: '**', redirectTo: 'accounts' },
];
