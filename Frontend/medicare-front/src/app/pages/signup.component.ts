import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Role } from '../core/models';
import { errorMessage } from '../core/toast.service';
import { ThemeService } from '../core/theme.service';
import { IconComponent } from '../shared/icon.component';
import { LogoComponent, PulseComponent } from '../shared/logo.component';

@Component({
  selector: 'app-signup',
  standalone: true,
  imports: [FormsModule, RouterLink, IconComponent, LogoComponent, PulseComponent],
  template: `
  <div class="auth">
    <section class="auth-brand">
      <app-logo [big]="true" />
      <div>
        <h1>Créez votre compte.</h1>
        <app-pulse class="brand-pulse" />
        <p>Patient : réservez et suivez vos consultations. Médecin : gérez votre agenda, vos patients, vos ordonnances et vos certificats.</p>
      </div>
      <ul class="brand-points">
        <li><app-icon name="user" />Un seul compte, sécurisé par Keycloak</li>
        <li><app-icon name="stethoscope" />Espace patient ou espace médecin</li>
      </ul>
    </section>
    <section class="auth-form" style="position:relative">
      <div class="auth-tools">
        <button class="btn ghost small" type="button" (click)="theme.toggle()" [attr.aria-label]="theme.theme() === 'dark' ? 'Passer en mode clair' : 'Passer en mode sombre'">
          <app-icon [name]="theme.theme() === 'dark' ? 'sun' : 'moon'" [size]="18" />
        </button>
      </div>
      <form (ngSubmit)="submit()" #f="ngForm">
        <h2>Inscription</h2>
        <div class="segmented">
          <button type="button" [class.on]="role === 'PATIENT'" (click)="role = 'PATIENT'"><app-icon name="user" [size]="18" />Je suis patient</button>
          <button type="button" [class.on]="role === 'DOCTOR'" (click)="role = 'DOCTOR'"><app-icon name="stethoscope" [size]="18" />Je suis médecin</button>
        </div>
        <div class="grid2">
          <label>Prénom <input name="firstName" [(ngModel)]="m.firstName" required></label>
          <label>Nom <input name="lastName" [(ngModel)]="m.lastName" required></label>
        </div>
        <label>Email <input name="email" type="email" [(ngModel)]="m.email" required autocomplete="email"></label>
        <div class="grid2">
          <label>Mot de passe <input name="password" type="password" [(ngModel)]="m.password" required minlength="6" autocomplete="new-password" placeholder="6 caractères min."></label>
          <label>Téléphone <input name="phone" [(ngModel)]="m.phone" placeholder="+21622123456"></label>
        </div>
        @if (role === 'PATIENT') {
          <div class="grid3">
            <label>Naissance <input name="birthDate" type="date" [(ngModel)]="m.birthDate"></label>
            <label>Genre
              <select name="gender" [(ngModel)]="m.gender"><option value="FEMALE">Femme</option><option value="MALE">Homme</option></select>
            </label>
            <label>Groupe sanguin
              <select name="bloodType" [(ngModel)]="m.bloodType">
                @for (b of bloodTypes; track b) { <option [value]="b">{{ b.replace('_POS', '+').replace('_NEG', '−') }}</option> }
              </select>
            </label>
          </div>
        } @else {
          <div class="grid2">
            <label>Spécialité <input name="speciality" [(ngModel)]="m.speciality" required placeholder="Cardiologie"></label>
            <label>Tarif consultation (DT) <input name="fee" type="number" min="1" [(ngModel)]="m.consultationFee" required></label>
          </div>
        }
        @if (error()) { <p class="alert">{{ error() }}</p> }
        <button class="btn primary wide" [disabled]="loading() || !f.valid">{{ loading() ? 'Création…' : 'Créer mon compte' }}</button>
        <p class="switch">Déjà inscrit ? <a routerLink="/login">Se connecter</a></p>
      </form>
    </section>
  </div>`
})
export class SignupComponent {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private router = inject(Router);
  theme = inject(ThemeService);
  role: Role = 'PATIENT';
  bloodTypes = ['A_POS', 'A_NEG', 'B_POS', 'B_NEG', 'AB_POS', 'AB_NEG', 'O_POS', 'O_NEG'];
  m = { firstName: '', lastName: '', email: '', password: '', phone: '', birthDate: '', gender: 'FEMALE', bloodType: 'O_POS', speciality: '', consultationFee: 60 };
  loading = signal(false);
  error = signal('');

  submit(): void {
    this.loading.set(true);
    this.error.set('');
    const body: Record<string, unknown> = {
      firstName: this.m.firstName, lastName: this.m.lastName, email: this.m.email.trim(),
      password: this.m.password, phone: this.m.phone || null, role: this.role
    };
    if (this.role === 'PATIENT') {
      Object.assign(body, { birthDate: this.m.birthDate || null, gender: this.m.gender, bloodType: this.m.bloodType });
    } else {
      Object.assign(body, { speciality: this.m.speciality, consultationFee: this.m.consultationFee });
    }
    this.api.signup(body).subscribe({
      next: res => { this.auth.save(res); this.router.navigateByUrl(this.auth.home()); },
      error: err => { this.error.set(errorMessage(err)); this.loading.set(false); }
    });
  }
}
