import { Injectable, computed, signal } from '@angular/core';
import { AuthResponse, User } from './models';

/**
 * Session de l'utilisateur, gardée dans le localStorage du navigateur
 * (visible dans F12 > Application > Local Storage > http://localhost:4200) :
 *   - medicare.token        : access token JWT délivré par Keycloak (envoyé dans Authorization: Bearer ...)
 *   - medicare.refreshToken : refresh token Keycloak (sert à fermer la session au logout)
 *   - medicare.user         : profil (id, nom, rôle PATIENT / DOCTOR...)
 * Au logout, la session Keycloak est fermée et ces 3 clés sont supprimées.
 */
const TOKEN = 'medicare.token';
const REFRESH = 'medicare.refreshToken';
const USER = 'medicare.user';
const EXPIRES = 'medicare.expiresAt';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private state = signal<AuthResponse | null>(read());

  readonly user = computed(() => this.state()?.user ?? null);
  readonly token = computed(() => this.state()?.token ?? null);
  readonly refreshToken = computed(() => this.state()?.refreshToken ?? null);
  readonly isLoggedIn = computed(() => !!this.state());

  /** Après signup ou login : on enregistre le token Keycloak dans le localStorage. */
  save(auth: AuthResponse): void {
    this.state.set(auth);
    try {
      localStorage.setItem(TOKEN, auth.token);
      localStorage.setItem(REFRESH, auth.refreshToken ?? '');
      localStorage.setItem(USER, JSON.stringify(auth.user));
      localStorage.setItem(EXPIRES, String(Date.now() + (auth.expiresInMs || 0)));
    } catch { /* stockage indisponible */ }
  }

  updateUser(user: User): void {
    const s = this.state();
    if (s) this.save({ ...s, user });
  }

  /** Supprime la session locale (le shell appelle aussi /api/auth/logout pour Keycloak). */
  logout(): void {
    this.state.set(null);
    try {
      [TOKEN, REFRESH, USER, EXPIRES, 'medicare.auth'].forEach(k => localStorage.removeItem(k));
    } catch { /* rien */ }
  }

  /** Page d'accueil selon le rôle. */
  home(): string {
    return this.user()?.role === 'DOCTOR' ? '/medecin' : '/patient';
  }
}

/** Relit la session au démarrage (F5) ; ignorée si le token a expiré. */
function read(): AuthResponse | null {
  try {
    const token = localStorage.getItem(TOKEN);
    const user = localStorage.getItem(USER);
    const expiresAt = Number(localStorage.getItem(EXPIRES) || 0);
    if (!token || !user || (expiresAt && Date.now() > expiresAt)) return null;
    return {
      token,
      refreshToken: localStorage.getItem(REFRESH) ?? '',
      tokenType: 'Bearer',
      expiresInMs: expiresAt - Date.now(),
      user: JSON.parse(user) as User
    };
  } catch {
    return null;
  }
}
