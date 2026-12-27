import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { NamesService } from '../core/names.service';
import { ToastService } from '../core/toast.service';
import { day } from '../core/format';
import { AvatarComponent } from '../shared/avatar.component';
import { IconComponent } from '../shared/icon.component';
import { squareJpeg } from '../shared/image-resize';

/** Mon profil : photo (user-service, MySQL) + informations du compte. */
@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [AvatarComponent, IconComponent],
  template: `
  <header class="page-head"><div><h1>Mon profil</h1><p class="muted">Votre photo apparaît dans le menu et chez vos {{ doctor ? 'patients' : 'médecins' }}.</p></div></header>
  @if (user(); as u) {
    <div class="split">
      <section class="panel profile-photo">
        <app-avatar [user]="u" size="xl" />
        <div>
          <h2>{{ doctor ? 'Dr ' : '' }}{{ u.firstName }} {{ u.lastName }}</h2>
          <p class="muted">JPEG, PNG ou WebP. La photo est recadrée en carré.</p>
          <div class="row-end" style="justify-content:flex-start">
            <input #file type="file" accept="image/jpeg,image/png,image/webp" hidden (change)="pick($event)">
            <button class="btn primary" (click)="file.click()" [disabled]="busy()">
              <app-icon name="camera" [size]="18" />{{ u.photoUrl ? 'Changer la photo' : 'Ajouter une photo' }}
            </button>
            @if (u.photoUrl) { <button class="btn danger" (click)="remove()" [disabled]="busy()">Supprimer</button> }
          </div>
        </div>
      </section>
      <section class="panel">
        <h2>Informations</h2>
        <dl class="kv">
          <dt>Email</dt><dd>{{ u.email }}</dd>
          <dt>Téléphone</dt><dd>{{ u.phone || '–' }}</dd>
          <dt>Rôle</dt><dd>{{ doctor ? 'Médecin' : 'Patient' }}</dd>
          @if (doctor) {
            <dt>Spécialité</dt><dd>{{ u.speciality }}</dd>
            <dt>Tarif</dt><dd>{{ u.consultationFee }} DT</dd>
          } @else {
            <dt>Naissance</dt><dd>{{ d(u.birthDate) || '–' }}</dd>
            <dt>Groupe sanguin</dt><dd>{{ (u.bloodType || '–').replace('_POS', '+').replace('_NEG', '−') }}</dd>
          }
        </dl>
      </section>
    </div>
  }`
})
export class ProfileComponent {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private toast = inject(ToastService);
  private names = inject(NamesService);
  fileInput = viewChild<ElementRef<HTMLInputElement>>('file');
  user = this.auth.user;
  doctor = this.auth.user()?.role === 'DOCTOR';
  busy = signal(false);
  d = day;

  async pick(e: Event): Promise<void> {
    const input = e.target as HTMLInputElement;
    const f = input.files?.[0];
    input.value = '';
    if (!f) return;
    if (!/^image\/(jpeg|png|webp)$/.test(f.type)) { this.toast.error(null, 'Choisissez une image JPEG, PNG ou WebP'); return; }
    this.busy.set(true);
    try {
      const blob = await squareJpeg(f);
      this.api.setPhoto(this.user()!.id, blob).subscribe({
        next: u => { this.saved(u); this.toast.ok('Photo enregistrée'); },
        error: err => { this.toast.error(err); this.busy.set(false); }
      });
    } catch {
      this.toast.error(null, 'Image illisible'); this.busy.set(false);
    }
  }

  remove(): void {
    this.busy.set(true);
    this.api.deletePhoto(this.user()!.id).subscribe({
      next: u => { this.saved(u); this.toast.ok('Photo supprimée'); },
      error: err => { this.toast.error(err); this.busy.set(false); }
    });
  }

  private saved(u: import('../core/models').User): void {
    this.auth.updateUser({ ...this.user()!, photoUrl: u.photoUrl ?? null });
    this.names.put(u);
    this.busy.set(false);
  }
}
