import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DoctorQuestionnaire, PatientQuestionnaire } from '../core/models';
import { NamesService } from '../core/names.service';
import { dateTime, day } from '../core/format';

/** Médecin : questionnaires reçus des patients + ses propres comptes rendus (form-service). */
@Component({
  selector: 'app-questionnaires',
  standalone: true,
  template: `
  <header class="page-head"><div><h1>Questionnaires</h1><p class="muted">form-service : questionnaires patients et comptes rendus médecin.</p></div></header>
  <div class="chips">
    <button class="chip" [class.on]="tab() === 'patient'" (click)="tab.set('patient')">Reçus des patients ({{ patientForms().length }})</button>
    <button class="chip" [class.on]="tab() === 'doctor'" (click)="tab.set('doctor')">Mes comptes rendus ({{ doctorForms().length }})</button>
  </div>
  <div class="cards">
    @if (tab() === 'patient') {
      @for (q of patientForms(); track q.id) {
        <article class="card block">
          <div class="row-between"><strong>{{ names.name(q.patientId) }}</strong><small class="muted">{{ dt(q.submittedAt || '') }}</small></div>
          <p>{{ q.symptoms }}</p>
          <p class="muted small">Depuis {{ q.symptomDuration || '–' }} · douleur {{ q.painLevel ?? '–' }}/10 · allergies : {{ q.allergies || '–' }}</p>
        </article>
      } @empty { <div class="empty">Aucun questionnaire reçu.</div> }
    } @else {
      @for (q of doctorForms(); track q.id) {
        <article class="card block">
          <div class="row-between"><strong>{{ names.name(q.patientId) }} — {{ q.diagnosis }}</strong><small class="muted">{{ dt(q.createdAt || '') }}</small></div>
          @if (q.treatmentPlan) { <p>{{ q.treatmentPlan }}</p> }
          @if (q.followUpRequired) { <span class="tag warn">Contrôle le {{ d(q.followUpDate || '') }}</span> }
        </article>
      } @empty { <div class="empty">Aucun compte rendu.</div> }
    }
  </div>`
})
export class QuestionnairesComponent implements OnInit {
  private api = inject(ApiService);
  private me = inject(AuthService).user()!;
  names = inject(NamesService);
  dt = dateTime; d = day;
  tab = signal<'patient' | 'doctor'>('patient');
  patientForms = signal<PatientQuestionnaire[]>([]);
  doctorForms = signal<DoctorQuestionnaire[]>([]);

  ngOnInit(): void {
    forkJoin({ p: this.api.patientForms({ doctorId: this.me.id }), d: this.api.doctorForms({ doctorId: this.me.id }) }).subscribe(r => {
      this.patientForms.set(r.p); this.doctorForms.set(r.d);
      this.names.ensure([...r.p.map(x => x.patientId), ...r.d.map(x => x.patientId)]);
    });
  }
}
