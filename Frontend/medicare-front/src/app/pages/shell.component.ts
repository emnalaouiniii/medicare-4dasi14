import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ThemeService } from '../core/theme.service';
import { IconComponent } from '../shared/icon.component';
import { LogoComponent, PulseComponent } from '../shared/logo.component';
import { AvatarComponent } from '../shared/avatar.component';

interface NavLink { path: string; label: string; icon: string; exact: boolean; badge?: boolean; }

/** Mise en page commune : menu latéral selon le rôle + contenu de la page. */
@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent, LogoComponent, PulseComponent, AvatarComponent],
  template: `
  <div class="shell">
    <aside class="side">
      <div>
        <app-logo />
        <app-pulse class="side-pulse" />
      </div>
      <nav aria-label="Menu principal">
        @for (l of links(); track l.path) {
          <a [routerLink]="l.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: l.exact }">
            <app-icon [name]="l.icon" />{{ l.label }}
            @if (l.badge && unread() > 0) { <b class="badge">{{ unread() }}</b> }
          </a>
        }
      </nav>
      <div class="side-foot">
        <button class="theme-btn" (click)="theme.toggle()" [attr.aria-label]="dark() ? 'Passer en mode clair' : 'Passer en mode sombre'">
          <app-icon [name]="dark() ? 'sun' : 'moon'" [size]="18" />{{ dark() ? 'Mode clair' : 'Mode sombre' }}
        </button>
        <div class="me">
          <a class="me-link" [routerLink]="profilePath()" title="Mon profil">
            <app-avatar [user]="user()" />
            <span>
              <strong>{{ displayName() }}</strong>
              <small>{{ isDoctor() ? (user()?.speciality || 'Médecin') : 'Patient' }}</small>
            </span>
          </a>
          <button class="icon-btn" (click)="logout()" title="Se déconnecter" aria-label="Se déconnecter"><app-icon name="logout" [size]="18" /></button>
        </div>
      </div>
    </aside>
    <main class="content"><router-outlet /></main>
  </div>`
})
export class ShellComponent implements OnInit {
  private auth = inject(AuthService);
  private api = inject(ApiService);
  private router = inject(Router);
  theme = inject(ThemeService);
  dark = computed(() => this.theme.theme() === 'dark');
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

  profilePath = computed(() => this.isDoctor() ? '/medecin/profil' : '/patient/profil');

  links = computed<NavLink[]>(() => this.isDoctor()
    ? [
        { path: '/medecin', label: 'Accueil', icon: 'home', exact: true },
        { path: '/medecin/agenda', label: 'Agenda', icon: 'agenda', exact: false },
        { path: '/medecin/questionnaires', label: 'Questionnaires', icon: 'clipboard', exact: false },
        { path: '/medecin/ordonnances', label: 'Ordonnances', icon: 'pill', exact: false },
        { path: '/medecin/factures', label: 'Factures', icon: 'receipt', exact: false },
        { path: '/medecin/certificats', label: 'Certificats', icon: 'certificate', exact: false },
        { path: '/medecin/profil', label: 'Mon profil', icon: 'user', exact: false }
      ]
    : [
        { path: '/patient', label: 'Accueil', icon: 'home', exact: true },
        { path: '/patient/prendre-rdv', label: 'Prendre RDV', icon: 'search', exact: false },
        { path: '/patient/rendez-vous', label: 'Mes rendez-vous', icon: 'calendar', exact: false },
        { path: '/patient/dossier', label: 'Mon dossier', icon: 'folder', exact: false },
        { path: '/patient/ordonnances', label: 'Ordonnances', icon: 'pill', exact: false },
        { path: '/patient/factures', label: 'Factures', icon: 'receipt', exact: false },
        { path: '/patient/certificats', label: 'Certificats', icon: 'certificate', exact: false },
        { path: '/patient/notifications', label: 'Notifications', icon: 'bell', exact: false, badge: true },
        { path: '/patient/profil', label: 'Mon profil', icon: 'user', exact: false }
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
