import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth';


export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const roles: string[] = route.data?.['roles'] ?? [];
  if (roles.length === 0 || roles.some(r => auth.hasRole(r))) {
    return true;
  }
  return inject(Router).parseUrl('/accounts');
};
