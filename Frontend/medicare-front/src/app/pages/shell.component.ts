import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';

interface NavLink { path: string; label: string; icon: string; exact: boolean; badge?: boolean; }

/** Mise en page commune : menu latéral selon le rôle + contenu de la page. */
@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
  <div class="shell">
    <aside class="side">
      <div class="logo"><span>✚</span> MediCare</div>
      <nav>
        @for (l of links(); track l.path) {
          <a [routerLink]="l.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: l.exact }">
            <span class="ico">{{ l.icon }}</span>{{ l.label }}
            @if (l.badge && unread() > 0) { <b class="badge">{{ unread() }}</b> }
          </a>
        }
      </nav>
      <div class="me">
        <div class="avatar">{{ initials() }}</div>
        <div>
          <strong>{{ displayName() }}</strong>
          <small>{{ isDoctor() ? (user()?.speciality || 'Médecin') : 'Patient' }}</small>
        </div>
        <button class="btn ghost small" (click)="logout()" title="Se déconnecter">⎋</button>
      </div>
    </aside>
    <main class="content"><router-outlet /></main>
  </div>`
})
export class ShellComponent implements OnInit {
  private auth = inject(AuthService);
  private api = inject(ApiService);
  private router = inject(Router);
  user = this.auth.user;
  isDoctor = computed(() => this.user()?.role === 'DOCTOR');
  unread = signal(0);

  displayName = computed(() => {
    const u = this.user();
    return u ? (u.role === 'DOCTOR' ? 'Dr ' : '') + u.firstName + ' ' + u.lastName : '';
  });
  initials = computed(() => {
    const u = this.user();
    return u ? (u.firstName[0] + u.lastName[0]).toUpperCase() : '';
  });

  links = computed<NavLink[]>(() => this.isDoctor()
    ? [
        { path: '/medecin', label: 'Agenda', icon: '📅', exact: true },
        { path: '/medecin/questionnaires', label: 'Questionnaires', icon: '📝', exact: false },
        { path: '/medecin/ordonnances', label: 'Ordonnances', icon: '💊', exact: false },
        { path: '/medecin/factures', label: 'Factures', icon: '💳', exact: false },
        { path: '/medecin/certificats', label: 'Certificats', icon: '📄', exact: false }
      ]
    : [
        { path: '/patient', label: 'Prendre RDV', icon: '🔍', exact: true },
        { path: '/patient/rendez-vous', label: 'Mes rendez-vous', icon: '📅', exact: false },
        { path: '/patient/dossier', label: 'Mon dossier', icon: '🩺', exact: false },
        { path: '/patient/ordonnances', label: 'Ordonnances', icon: '💊', exact: false },
        { path: '/patient/factures', label: 'Factures', icon: '💳', exact: false },
        { path: '/patient/certificats', label: 'Certificats', icon: '📄', exact: false },
        { path: '/patient/notifications', label: 'Notifications', icon: '🔔', exact: false, badge: true }
      ]);

  ngOnInit(): void {
    const u = this.user();
    if (u?.role === 'PATIENT') {
      this.api.unreadCount(u.id).subscribe({ next: r => this.unread.set(r.unread), error: () => {} });
    }
  }

  /** Déconnexion : ferme la session Keycloak (via la gateway), vide le localStorage, retour au login. */
  logout(): void {
    const refresh = this.auth.refreshToken();
    const done = () => { this.auth.logout(); this.router.navigateByUrl('/login'); };
    if (!refresh) { done(); return; }
    this.api.logout(refresh).subscribe({ next: done, error: done });
  }
}
