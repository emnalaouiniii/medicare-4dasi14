import { Injectable, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';

export interface Toast { id: number; text: string; kind: 'ok' | 'error'; }

/** Petits messages en bas de l'écran (succès / erreur de l'API). */
@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly toasts = signal<Toast[]>([]);
  private seq = 0;

  ok(text: string): void { this.push(text, 'ok'); }

  error(err: unknown, fallback = 'Une erreur est survenue'): void {
    this.push(errorMessage(err, fallback), 'error');
  }

  private push(text: string, kind: Toast['kind']): void {
    const id = ++this.seq;
    this.toasts.update(list => [...list, { id, text, kind }]);
    setTimeout(() => this.toasts.update(list => list.filter(t => t.id !== id)), 4500);
  }
}

/** Lit le message JSON renvoyé par le GlobalExceptionHandler des microservices. */
export function errorMessage(err: unknown, fallback = 'Une erreur est survenue'): string {
  if (err instanceof HttpErrorResponse) {
    const body = err.error;
    if (body?.fieldErrors) return Object.values(body.fieldErrors).join(' · ');
    if (body?.message) return body.message;
    if (err.status === 0) return 'Serveur injoignable : la gateway (port 5000) est-elle démarrée ?';
    if (err.status === 503) return 'Service indisponible, réessayez dans quelques secondes';
  }
  return fallback;
}
