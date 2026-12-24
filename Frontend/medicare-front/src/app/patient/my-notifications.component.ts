import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { AppNotification } from '../core/models';
import { dateTime } from '../core/format';

/** Patient : notifications (notification-service), marquer comme lue. */
@Component({
  selector: 'app-my-notifications',
  standalone: true,
  template: `
  <header class="page-head"><div><h1>Notifications</h1></div>
    @if (unread() > 0) { <button class="btn ghost" (click)="readAll()">Tout marquer comme lu</button> }
  </header>
  @for (n of list(); track n.id) {
    <article class="card notif" [class.unread]="!n.read" (click)="read(n)">
      <div class="dot"></div>
      <div class="grow"><strong>{{ n.subject }}</strong><p>{{ n.message }}</p></div>
      <small class="muted">{{ dt(n.sentAt) }}</small>
    </article>
  } @empty { <div class="empty">Aucune notification.</div> }`
})
export class MyNotificationsComponent implements OnInit {
  private api = inject(ApiService);
  private me = inject(AuthService).user()!;
  dt = dateTime;
  list = signal<AppNotification[]>([]);
  unread = () => this.list().filter(n => !n.read).length;

  ngOnInit(): void {
    this.api.notifications(this.me.id).subscribe(l => this.list.set(l.sort((a, b) => b.sentAt.localeCompare(a.sentAt))));
  }

  read(n: AppNotification): void {
    if (n.read) return;
    this.api.markRead(n.id).subscribe(u => this.list.update(l => l.map(x => x.id === u.id ? u : x)));
  }

  readAll(): void { this.list().filter(n => !n.read).forEach(n => this.read(n)); }
}
