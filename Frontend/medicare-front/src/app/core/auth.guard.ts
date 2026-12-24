import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Role } from './models';

/** Autorise la page seulement si l'utilisateur est connecté avec le bon rôle. */
export function roleGuard(role: Role): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isLoggedIn()) return router.parseUrl('/login');
    return auth.user()?.role === role ? true : router.parseUrl(auth.home());
  };
}

/** Pages login / inscription : si déjà connecté, on va directement à l'accueil. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isLoggedIn() ? inject(Router).parseUrl(auth.home()) : true;
};
