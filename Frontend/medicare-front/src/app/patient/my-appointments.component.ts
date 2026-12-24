import { Component, OnInit, WritableSignal, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Appointment, AppointmentHistory, DoctorQuestionnaire, PatientQuestionnaire } from '../core/models';
import { NamesService } from '../core/names.service';
import { ToastService } from '../core/toast.service';
import { STATUS_LABEL, dateTime, day } from '../core/format';

/** Patient : ses rendez-vous, annulation, questionnaire avant consultation, compte rendu du médecin. */
@Component({
  selector: 'app-my-appointments',
  standalone: true,
  imports: [FormsModule],
  template: `
  <header class="page-head"><div><h1>Mes rendez-vous</h1><p class="muted">À venir et passés.</p></div></header>

  @for (a of sorted(); track a.id) {
    <article class="card rdv" [class.dim]="a.status === 'CANCELLED'">
      <div class="rdv-date">
        <strong>{{ dt(a.dateTime) }}</strong>
        <span class="status s-{{ a.status }}">{{ label[a.status] }}</span>
      </div>
      <div class="grow">
        <strong>{{ names.name(a.doctorId) }}</strong>
        <span class="muted">{{ names.user(a.doctorId)?.speciality }} · {{ a.reason }}</span>
        @if (formFor(a.id); as q) {
          <span class="tag ok">✓ Questionnaire envoyé (douleur {{ q.painLevel ?? '–' }}/10)</span>
        }
      </div>
      <div class="actions">
        @if (a.status === 'CONFIRMED') {
          @if (!formFor(a.id)) { <button class="btn primary small" (click)="openForm(a)">Remplir le questionnaire</button> }
          <button class="btn ghost small danger" (click)="cancel(a)">Annuler</button>
        }
        @if (reportFor(a.id)) { <button class="btn small" (click)="toggle(reportOpen, a.id)">Compte rendu</button> }
        <button class="btn ghost small" (click)="showHistory(a)">Historique</button>
      </div>

      @if (editing() === a.id) {
        <form class="inline-form" (ngSubmit)="sendForm(a)">
          <h3>Questionnaire avant consultation</h3>
          <label>Quels sont vos symptômes ? *<textarea name="symptoms" rows="2" [(ngModel)]="q.symptoms" required></textarea></label>
          <div class="grid2">
            <label>Depuis quand ?<input name="duration" [(ngModel)]="q.symptomDuration" placeholder="Ex. 3 jours"></label>
            <label>Douleur : {{ q.painLevel }}/10<input name="pain" type="range" min="0" max="10" [(ngModel)]="q.painLevel"></label>
          </div>
          <div class="grid2">
            <label>Traitements en cours<input name="treat" [(ngModel)]="q.currentTreatments"></label>
            <label>Allergies<input name="allergies" [(ngModel)]="q.allergies"></label>
          </div>
          <label>Commentaires<textarea name="comments" rows="2" [(ngModel)]="q.comments"></textarea></label>
          <div class="row-end">
            <button type="button" class="btn ghost" (click)="editing.set(null)">Fermer</button>
            <button class="btn primary" [disabled]="!q.symptoms">Envoyer au médecin</button>
          </div>
        </form>
      }

      @if (reportOpen().includes(a.id) && reportFor(a.id); as r) {
        <div class="report">
          <h3>Compte rendu du médecin</h3>
          <p><b>Diagnostic :</b> {{ r.diagnosis }}</p>
          @if (r.examination) { <p><b>Examen :</b> {{ r.examination }}</p> }
          @if (r.treatmentPlan) { <p><b>Traitement :</b> {{ r.treatmentPlan }}</p> }
          @if (r.recommendations) { <p><b>Conseils :</b> {{ r.recommendations }}</p> }
          @if (r.followUpRequired) { <p class="tag warn">Contrôle prévu le {{ d(r.followUpDate || '') }}</p> }
        </div>
      }

      @if (historyOf() === a.id) {
        <ol class="timeline">
          @for (h of history(); track h.id) {
            <li><b>{{ label[h.newStatus] }}</b> <span class="muted">{{ dt(h.changedAt) }} · {{ h.comment }}</span></li>
          }
        </ol>
      }
    </article>
  } @empty {
    <div class="empty">Aucun rendez-vous. Allez dans « Prendre RDV » pour en réserver un.</div>
  }`
})
export class MyAppointmentsComponent implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private toast = inject(ToastService);
  private route = inject(ActivatedRoute);
  names = inject(NamesService);
  label = STATUS_LABEL; dt = dateTime; d = day;

  appointments = signal<Appointment[]>([]);
  forms = signal<PatientQuestionnaire[]>([]);
  reports = signal<DoctorQuestionnaire[]>([]);
  editing = signal<number | null>(null);
  reportOpen = signal<number[]>([]);
  historyOf = signal<number | null>(null);
  history = signal<AppointmentHistory[]>([]);
  q = this.emptyForm();

  sorted = computed(() => [...this.appointments()].sort((a, b) => b.dateTime.localeCompare(a.dateTime)));

  ngOnInit(): void { this.load(); }

  load(): void {
    const id = this.auth.user()!.id;
    forkJoin({
      rdv: this.api.appointmentsOfPatient(id),
      forms: this.api.patientForms({ patientId: id }),
      reports: this.api.doctorForms({ patientId: id })
    }).subscribe({
      next: r => {
        this.appointments.set(r.rdv); this.forms.set(r.forms); this.reports.set(r.reports);
        this.names.ensure(r.rdv.map(a => a.doctorId));
        const open = Number(this.route.snapshot.queryParamMap.get('questionnaire'));
        const target = r.rdv.find(a => a.id === open);
        if (target && !this.formFor(open)) this.openForm(target);
      },
      error: e => this.toast.error(e)
    });
  }

  formFor(id: number) { return this.forms().find(f => f.appointmentId === id); }
  reportFor(id: number) { return this.reports().find(f => f.appointmentId === id); }
  toggle(list: WritableSignal<number[]>, id: number): void { list.update(l => l.includes(id) ? l.filter(x => x !== id) : [...l, id]); }

  openForm(a: Appointment): void { this.q = this.emptyForm(); this.editing.set(a.id); }

  sendForm(a: Appointment): void {
    this.api.createPatientForm({ ...this.q, patientId: a.patientId, doctorId: a.doctorId, appointmentId: a.id }).subscribe({
      next: f => { this.forms.update(l => [...l, f]); this.editing.set(null); this.toast.ok('Questionnaire envoyé au médecin'); },
      error: e => this.toast.error(e)
    });
  }

  cancel(a: Appointment): void {
    if (!confirm('Annuler ce rendez-vous ? Le créneau sera libéré.')) return;
    this.api.cancelAppointment(a.id).subscribe({
      next: () => { this.toast.ok('Rendez-vous annulé'); this.load(); },
      error: e => this.toast.error(e)
    });
  }

  showHistory(a: Appointment): void {
    if (this.historyOf() === a.id) { this.historyOf.set(null); return; }
    this.api.history(a.id).subscribe({ next: h => { this.history.set(h); this.historyOf.set(a.id); }, error: e => this.toast.error(e) });
  }

  private emptyForm(): PatientQuestionnaire {
    return { patientId: 0, doctorId: 0, symptoms: '', symptomDuration: '', painLevel: 3, currentTreatments: '', allergies: '', comments: '' };
  }
}
