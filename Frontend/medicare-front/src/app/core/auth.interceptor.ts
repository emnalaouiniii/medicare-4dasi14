import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Ajoute "Authorization: Bearer <token>" à chaque requête, et renvoie au login si le token est refusé (401). */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.token();
  const api = req.url.startsWith('/api/');
  const gateway = window.location.origin === 'http://localhost:4200' ? 'http://localhost:5000' : '';
  const secured = token && !['/api/auth/login', '/api/auth/signup'].includes(req.url);
  const request = api ? req.clone({
    url: gateway + req.url,
    setHeaders: secured ? { Authorization: `Bearer ${token}` } : {}
  }) : req;
  return next(request).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && !req.url.includes('/api/auth/login')) {
        auth.logout();
        router.navigateByUrl('/login');
      }
      return throwError(() => err);
    })
  );
};
