import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/toast.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
  <div class="auth">
    <section class="auth-brand">
      <div class="logo big"><span>✚</span> MediCare</div>
      <h1>Votre santé, simplement.</h1>
      <p>Prise de rendez-vous, questionnaires, ordonnances et factures : patients et médecins sur une seule plateforme.</p>
      <ul class="brand-points">
        <li>Réservez un créneau en quelques clics</li>
        <li>Remplissez votre questionnaire avant la consultation</li>
        <li>Retrouvez ordonnances et factures au même endroit</li>
      </ul>
    </section>
    <section class="auth-form">
      <form (ngSubmit)="submit()" #f="ngForm">
        <h2>Connexion</h2>
        <p class="muted">Bienvenue ! Connectez-vous à votre espace.</p>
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
