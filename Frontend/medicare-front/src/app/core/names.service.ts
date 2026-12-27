import { Injectable, inject, signal } from '@angular/core';
import { ApiService } from './api.service';
import { User } from './models';

/** Cache des utilisateurs (pour afficher "Dr Jlassi" au lieu de "médecin 3"). */
@Injectable({ providedIn: 'root' })
export class NamesService {
  private api = inject(ApiService);
  private cache = signal<Record<number, User>>({});
  private pending = new Set<number>();

  ensure(ids: number[]): void {
    [...new Set(ids)].filter(id => id != null && !this.cache()[id] && !this.pending.has(id)).forEach(id => {
      this.pending.add(id);
      this.api.user(id).subscribe({
        next: u => { this.cache.update(c => ({ ...c, [id]: u })); this.pending.delete(id); },
        error: () => this.pending.delete(id)
      });
    });
  }

  user(id: number): User | undefined { return this.cache()[id]; }

  /** Met à jour un utilisateur dans le cache (ex. nouvelle photo). */
  put(u: User): void { this.cache.update(c => ({ ...c, [u.id]: u })); }

  name(id: number): string {
    const u = this.cache()[id];
    if (!u) return '…';
    return u.role === 'DOCTOR' ? `Dr ${u.firstName} ${u.lastName}` : `${u.firstName} ${u.lastName}`;
  }
}
