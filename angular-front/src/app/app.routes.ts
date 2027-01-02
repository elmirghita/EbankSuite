import { Routes } from '@angular/router';
import { Account } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { roleGuard } from './guards/role-guard';
import { Releves } from './releves/releves';
import { Credits } from './credits/credits';
import { Dashboard } from './dashboard/dashboard';
import { TelegramLink } from './telegram-link/telegram-link';
import { AnalyticsDashboard } from './analytics-dashboard/analytics-dashboard';

export const routes: Routes = [
  { path: 'releves', component: Releves, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Account, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: 'bot', component: BotUi, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: 'credits', component: Credits, canActivate: [roleGuard], data: { roles: ['CLIENT', 'CONSEILLER'] } },
  { path: 'dashboard', component: Dashboard, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
  { path: 'telegram', component: TelegramLink, canActivate: [roleGuard], data: { roles: ['CLIENT'] } },
  { path: 'analytics', component: AnalyticsDashboard, canActivate: [roleGuard], data: { roles: ['CONSEILLER'] } },
  { path: '**', redirectTo: 'accounts' },
];
