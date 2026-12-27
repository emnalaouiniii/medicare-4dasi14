import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/toast.service';
import { ThemeService } from '../core/theme.service';
import { IconComponent } from '../shared/icon.component';
import { LogoComponent, PulseComponent } from '../shared/logo.component';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink, IconComponent, LogoComponent, PulseComponent],
  template: `
  <div class="auth">
    <section class="auth-brand">
      <app-logo [big]="true" />
      <div>
        <h1>Votre santé, simplement.</h1>
        <app-pulse class="brand-pulse" />
        <p>Rendez-vous, questionnaires, ordonnances, factures et certificats : patients et médecins sur une seule plateforme.</p>
      </div>
      <ul class="brand-points">
        <li><app-icon name="calendar" />Réservez un créneau en quelques clics</li>
        <li><app-icon name="clipboard" />Remplissez votre questionnaire avant la consultation</li>
        <li><app-icon name="printer" />Imprimez ordonnances, factures et certificats</li>
      </ul>
    </section>
    <section class="auth-form" style="position:relative">
      <div class="auth-tools">
        <button class="btn ghost small" type="button" (click)="theme.toggle()" [attr.aria-label]="theme.theme() === 'dark' ? 'Passer en mode clair' : 'Passer en mode sombre'">
          <app-icon [name]="theme.theme() === 'dark' ? 'sun' : 'moon'" [size]="18" />
        </button>
      </div>
      <form (ngSubmit)="submit()" #f="ngForm">
        <h2>Connexion</h2>
        <p class="lead">Connectez-vous à votre espace avec votre email.</p>
        <label>Email
          <input name="email" type="email" [(ngModel)]="email" required autocomplete="email" placeholder="vous@exemple.tn">
        </label>
        <label>Mot de passe
          <input name="password" type="password" [(ngModel)]="password" required autocomplete="current-password" placeholder="••••••">
        </label>
        @if (error()) { <p class="alert">{{ error() }}</p> }
        <button class="btn primary wide" [disabled]="loading() || !f.valid">{{ loading() ? 'Connexion…' : 'Se connecter' }}</button>
        <p class="switch">Pas encore de compte ? <a routerLink="/signup">Créer un compte</a></p>
      </form>
    </section>
  </div>`
})
export class LoginComponent {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private router = inject(Router);
  theme = inject(ThemeService);
  email = '';
  password = '';
  loading = signal(false);
  error = signal('');

  submit(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.login(this.email.trim(), this.password).subscribe({
      next: res => { this.auth.save(res); this.router.navigateByUrl(this.auth.home()); },
      error: err => { this.error.set(errorMessage(err)); this.loading.set(false); }
    });
  }
}
