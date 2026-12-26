import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';

export const authGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const user = auth.user();
  if (!user || !auth.token()) return router.createUrlTree(['/login']);
  const roles = route.data['roles'] as string[] | undefined;
  if (roles?.length && !roles.includes(user.role))
    return router.createUrlTree([user.role === 'CLIENT' ? '/films' : '/dashboard']);
  return true;
};
