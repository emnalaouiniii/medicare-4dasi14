import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Appointment, PatientQuestionnaire, Slot } from '../core/models';
import { NamesService } from '../core/names.service';
import { ToastService } from '../core/toast.service';
import { STATUS_LABEL, dateTime, day, time, today } from '../core/format';

/** Médecin : ses créneaux (ajout / suppression) et ses rendez-vous. */
@Component({
  selector: 'app-agenda',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
  <header class="page-head">
    <div><h1>Bonjour Dr {{ me.lastName }} 👋</h1><p class="muted">{{ me.speciality }} · {{ me.consultationFee }} DT la consultation</p></div>
  </header>
  <div class="stats">
    <div class="stat"><span>Rendez-vous à venir</span><strong>{{ upcoming().length }}</strong></div>
    <div class="stat"><span>Créneaux libres</span><strong>{{ freeCount() }}</strong></div>
    <div class="stat"><span>Consultations terminées</span><strong>{{ doneCount() }}</strong></div>
  </div>

  <div class="split wide-right">
    <section class="panel">
      <h2>Mes créneaux</h2>
      <form class="slot-form" (ngSubmit)="addSlot()">
        <input type="date" name="date" [(ngModel)]="newSlot.date" [min]="min" required>
        <input type="time" name="start" [(ngModel)]="newSlot.startTime" required>
        <input type="time" name="end" [(ngModel)]="newSlot.endTime" required>
        <button class="btn primary">Ajouter</button>
      </form>
      @for (s of slots(); track s.id) {
        <div class="slot-row">
          <span>{{ d(s.date) }}</span><strong>{{ t(s.startTime) }} – {{ t(s.endTime) }}</strong>
          <span class="status s-{{ s.status }}">{{ label[s.status] }}</span>
          @if (s.status === 'FREE') { <button class="icon-btn" title="Supprimer" (click)="deleteSlot(s)">✕</button> }
        </div>
      } @empty { <div class="empty small">Ajoutez vos premiers créneaux.</div> }
    </section>

    <section class="panel">
      <h2>Rendez-vous</h2>
      <div class="chips">
        <button class="chip" [class.on]="filter() === 'upcoming'" (click)="filter.set('upcoming')">À venir</button>
        <button class="chip" [class.on]="filter() === 'all'" (click)="filter.set('all')">Tous</button>
      </div>
      @for (a of shown(); track a.id) {
        <article class="card rdv">
          <div class="rdv-date"><strong>{{ dt(a.dateTime) }}</strong><span class="status s-{{ a.status }}">{{ label[a.status] }}</span></div>
          <div class="grow">
            <strong>{{ names.name(a.patientId) }}</strong>
            <span class="muted">{{ a.reason }}</span>
            @if (formOf(a.id); as q) { <span class="tag ok">📝 Questionnaire reçu · douleur {{ q.painLevel ?? '–' }}/10</span> }
            @else if (a.status === 'CONFIRMED') { <span class="tag">Questionnaire non rempli</span> }
          </div>
          <div class="actions">
            @if (a.status === 'CONFIRMED') {
              <a class="btn primary small" [routerLink]="['/medecin/consultation', a.id]">Démarrer la consultation</a>
              <button class="btn ghost small danger" (click)="cancel(a)">Annuler</button>
            }
          </div>
        </article>
      } @empty { <div class="empty small">Aucun rendez-vous.</div> }
    </section>
  </div>`
})
export class AgendaComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  me = inject(AuthService).user()!;
  names = inject(NamesService);
  label = STATUS_LABEL; d = day; t = time; dt = dateTime; min = today();

  slots = signal<Slot[]>([]);
  appointments = signal<Appointment[]>([]);
  forms = signal<PatientQuestionnaire[]>([]);
  filter = signal<'upcoming' | 'all'>('upcoming');
  newSlot = { date: today(), startTime: '09:00', endTime: '09:30' };

  upcoming = computed(() => this.appointments().filter(a => a.status === 'CONFIRMED'));
  freeCount = computed(() => this.slots().filter(s => s.status === 'FREE').length);
  doneCount = computed(() => this.appointments().filter(a => a.status === 'COMPLETED').length);
  shown = computed(() => (this.filter() === 'upcoming' ? this.upcoming() : this.appointments())
    .slice().sort((a, b) => a.dateTime.localeCompare(b.dateTime)));

  ngOnInit(): void { this.load(); }

  load(): void {
    forkJoin({
      slots: this.api.slots(this.me.id),
      rdv: this.api.appointmentsOfDoctor(this.me.id),
      forms: this.api.patientForms({ doctorId: this.me.id })
    }).subscribe({
      next: r => {
        this.slots.set(r.slots); this.appointments.set(r.rdv); this.forms.set(r.forms);
        this.names.ensure(r.rdv.map(a => a.patientId));
      },
      error: e => this.toast.error(e)
    });
  }

  formOf(id: number) { return this.forms().find(f => f.appointmentId === id); }

  addSlot(): void {
    this.api.addSlot(this.me.id, this.newSlot).subscribe({
      next: () => {
        this.toast.ok('Créneau ajouté');
        const [h, m] = this.newSlot.endTime.split(':').map(Number);
        const end = new Date(0, 0, 0, h, m + 30);
        this.newSlot = { ...this.newSlot, startTime: this.newSlot.endTime,
          endTime: `${String(end.getHours()).padStart(2, '0')}:${String(end.getMinutes()).padStart(2, '0')}` };
        this.load();
      },
      error: e => this.toast.error(e)
    });
  }

  deleteSlot(s: Slot): void {
    this.api.deleteSlot(s.id).subscribe({ next: () => { this.toast.ok('Créneau supprimé'); this.load(); }, error: e => this.toast.error(e) });
  }

  cancel(a: Appointment): void {
    if (!confirm('Annuler ce rendez-vous ?')) return;
    this.api.cancelAppointment(a.id).subscribe({
      next: () => {
        this.toast.ok('Rendez-vous annulé');
        this.api.notify({ recipientId: String(a.patientId), type: 'APPOINTMENT_CANCELLED', channel: 'IN_APP',
          subject: 'Rendez-vous annulé', message: `Dr ${this.me.lastName} a annulé votre rendez-vous du ${dateTime(a.dateTime)}.` }).subscribe({ error: () => {} });
        this.load();
      },
      error: e => this.toast.error(e)
    });
  }
}
