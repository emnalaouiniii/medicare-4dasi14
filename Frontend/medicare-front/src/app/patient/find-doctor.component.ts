import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { concatMap, of, catchError } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { AvatarComponent } from '../shared/avatar.component';
import { Slot, User } from '../core/models';
import { ToastService } from '../core/toast.service';
import { day, time } from '../core/format';

/** Patient : chercher un médecin, voir ses créneaux libres et réserver. */
@Component({
  selector: 'app-find-doctor',
  standalone: true,
  imports: [FormsModule, AvatarComponent],
  template: `
  <header class="page-head">
    <div><h1>Prendre rendez-vous</h1><p class="muted">Choisissez un médecin puis un créneau libre.</p></div>
  </header>

  <div class="toolbar">
    <input class="search" placeholder="Rechercher un médecin ou une spécialité…" [ngModel]="query()" (ngModelChange)="query.set($event)">
    <div class="chips">
      <button class="chip" [class.on]="!speciality()" (click)="speciality.set('')">Toutes</button>
      @for (s of specialities(); track s) {
        <button class="chip" [class.on]="speciality() === s" (click)="speciality.set(s)">{{ s }}</button>
      }
    </div>
  </div>

  <div class="split">
    <section class="list">
      @for (d of filtered(); track d.id) {
        <button class="card doctor" [class.selected]="selected()?.id === d.id" (click)="select(d)">
          <app-avatar [user]="d" size="lg" />
          <div class="grow">
            <strong>Dr {{ d.firstName }} {{ d.lastName }}</strong>
            <span class="muted">{{ d.speciality }}</span>
          </div>
          <span class="price">{{ d.consultationFee }} DT</span>
        </button>
      } @empty {
        <div class="empty">Aucun médecin trouvé.</div>
      }
    </section>

    <section class="panel">
      @if (selected(); as d) {
        <h2>Dr {{ d.firstName }} {{ d.lastName }}</h2>
        <p class="muted">{{ d.speciality }} · {{ d.consultationFee }} DT · {{ d.phone }}</p>
        <h3>Créneaux libres</h3>
        @for (g of slotsByDay(); track g.date) {
          <div class="day-group">
            <div class="day-label">{{ day(g.date) }}</div>
            <div class="slots">
              @for (s of g.slots; track s.id) {
                <button class="slot" [class.on]="slot()?.id === s.id" (click)="slot.set(s)">{{ time(s.startTime) }}</button>
              }
            </div>
          </div>
        } @empty {
          <div class="empty small">Aucun créneau libre pour ce médecin.</div>
        }
        @if (slot(); as s) {
          <div class="booking">
            <p><strong>{{ day(s.date) }}</strong> de {{ time(s.startTime) }} à {{ time(s.endTime) }}</p>
            <label>Motif de la consultation
              <textarea rows="2" [(ngModel)]="reason" placeholder="Ex. douleur, contrôle, renouvellement…"></textarea>
            </label>
            <button class="btn primary wide" [disabled]="saving()" (click)="book(d, s)">{{ saving() ? 'Réservation…' : 'Confirmer le rendez-vous' }}</button>
          </div>
        }
      } @else {
        <div class="empty">Sélectionnez un médecin pour voir ses disponibilités.</div>
      }
    </section>
  </div>`
})
export class FindDoctorComponent implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private toast = inject(ToastService);
  private router = inject(Router);
  day = day; time = time;

  doctors = signal<User[]>([]);
  query = signal('');
  speciality = signal('');
  selected = signal<User | null>(null);
  slots = signal<Slot[]>([]);
  slot = signal<Slot | null>(null);
  saving = signal(false);
  reason = '';

  specialities = computed(() => [...new Set(this.doctors().map(d => d.speciality).filter(Boolean) as string[])].sort());
  filtered = computed(() => {
    const q = this.query().toLowerCase();
    return this.doctors().filter(d =>
      (!this.speciality() || d.speciality === this.speciality()) &&
      (!q || `${d.firstName} ${d.lastName} ${d.speciality}`.toLowerCase().includes(q)));
  });
  slotsByDay = computed(() => {
    const groups: { date: string; slots: Slot[] }[] = [];
    for (const s of this.slots()) {
      const g = groups.find(x => x.date === s.date);
      g ? g.slots.push(s) : groups.push({ date: s.date, slots: [s] });
    }
    return groups;
  });

  ngOnInit(): void {
    this.api.users('DOCTOR').subscribe({ next: d => this.doctors.set(d), error: e => this.toast.error(e) });
  }

  select(d: User): void {
    this.selected.set(d);
    this.slot.set(null);
    this.slots.set([]);
    this.api.slots(d.id, true).subscribe({ next: s => this.slots.set(s), error: e => this.toast.error(e) });
  }

  book(d: User, s: Slot): void {
    const me = this.auth.user()!;
    this.saving.set(true);
    this.api.book({ patientId: me.id, doctorId: d.id, availabilityId: s.id, reason: this.reason || 'Consultation' }).pipe(
      // En mode RabbitMQ, le serveur a deja programme la notification.
      concatMap(rdv => rdv.notificationQueued ? of(rdv) : this.api.notify({
        recipientId: String(me.id), recipientEmail: me.email, type: 'APPOINTMENT_CONFIRMED', channel: 'IN_APP',
        subject: 'Rendez-vous confirmé',
        message: `Votre rendez-vous avec Dr ${d.lastName} le ${day(s.date)} à ${time(s.startTime)} est confirmé.`
      }).pipe(catchError(() => of(null)), concatMap(() => of(rdv))))
    ).subscribe({
      next: rdv => {
        this.toast.ok('Rendez-vous confirmé ! Pensez à remplir votre questionnaire.');
        this.router.navigate(['/patient/rendez-vous'], { queryParams: { questionnaire: rdv.id } });
      },
      error: e => { this.toast.error(e); this.saving.set(false); this.select(d); }
    });
  }
}
