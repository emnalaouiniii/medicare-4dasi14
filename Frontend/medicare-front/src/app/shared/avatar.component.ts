import { Component, computed, input, signal } from '@angular/core';
import { User } from '../core/models';

/** Photo de profil si elle existe, sinon les initiales. */
@Component({
  selector: 'app-avatar',
  standalone: true,
  template: `
  <span class="avatar" [class.lg]="size() === 'lg'" [class.xl]="size() === 'xl'" [class.has-photo]="showPhoto()">
    @if (showPhoto()) {
      <img [src]="user()!.photoUrl" [alt]="'Photo de ' + user()!.firstName" (error)="broken.set(true)">
    } @else { {{ initials() }} }
  </span>`,
  host: { style: 'display:inline-flex' }
})
export class AvatarComponent {
  user = input<User | undefined | null>();
  size = input<'sm' | 'lg' | 'xl'>('sm');
  broken = signal(false);
  showPhoto = computed(() => !!this.user()?.photoUrl && !this.broken());
  initials = computed(() => {
    const u = this.user();
    return u ? ((u.firstName?.[0] ?? '') + (u.lastName?.[0] ?? '')).toUpperCase() : '';
  });
}
