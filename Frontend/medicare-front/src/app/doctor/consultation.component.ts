import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Observable, catchError, concatMap, map, of } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Appointment, MedicalRecord, PatientQuestionnaire, PrescriptionItem, User } from '../core/models';
import { ToastService, errorMessage } from '../core/toast.service';
import { dateTime, day } from '../core/format';
import { AvatarComponent } from '../shared/avatar.component';
import { ImagingComponent } from '../shared/imaging.component';

/**
 * Médecin : écran de consultation. En un clic, il appelle 5 microservices :
 * form-service (questionnaire médecin), medical-record-service (consultation dans le dossier),
 * prescription-service (ordonnance), billing-service (facture), appointment-service (terminé)
 * + notification-service pour prévenir le patient.
 */
@Component({
  selector: 'app-consultation',
  standalone: true,
  imports: [FormsModule, RouterLink, AvatarComponent, ImagingComponent],
  template: `
  <header class="page-head">
    <div><a routerLink="/medecin/agenda" class="back">← Agenda</a><h1>Consultation</h1>
      @if (rdv(); as a) { <p class="muted">{{ dt(a.dateTime) }} · motif : {{ a.reason }}</p> }</div>
  </header>

  @if (patient(); as p) {
    <div class="split wide-right">
      <section class="panel">
        <div class="patient-head">
          <app-avatar [user]="p" size="lg" />
          <div><h2>{{ p.firstName }} {{ p.lastName }}</h2>
            <p class="muted">{{ p.gender === 'FEMALE' ? 'Femme' : 'Homme' }} · né(e) le {{ d(p.birthDate || '') }} · {{ (p.bloodType || '').replace('_POS', '+').replace('_NEG', '−') }}</p></div>
        </div>
        <h3>Questionnaire du patient</h3>
        @if (pform(); as q) {
          <dl class="kv">
            <dt>Symptômes</dt><dd>{{ q.symptoms }}</dd>
            <dt>Depuis</dt><dd>{{ q.symptomDuration || '–' }}</dd>
            <dt>Douleur</dt><dd><span class="pain"><i [style.width.%]="(q.painLevel || 0) * 10"></i></span> {{ q.painLevel }}/10</dd>
            <dt>Traitements</dt><dd>{{ q.currentTreatments || '–' }}</dd>
            <dt>Allergies</dt><dd>{{ q.allergies || '–' }}</dd>
            <dt>Commentaires</dt><dd>{{ q.comments || '–' }}</dd>
          </dl>
        } @else { <p class="empty small">Le patient n'a pas rempli de questionnaire.</p> }
        <h3>Dossier médical</h3>
        @if (record(); as r) {
          <p><b>Tension :</b> {{ r.bloodPressure || '–' }}</p>
          <p><b>Antécédents :</b> {{ r.antecedents.join(', ') || '–' }}</p>
          <p><b>Allergies :</b> {{ r.allergies.join(', ') || '–' }}</p>
        } @else { <p class="muted">Pas encore de dossier : il sera créé à la fin de la consultation (ou avec la première image).</p> }
        <h3>Imagerie (scanner, IRM, radio…)</h3>
        <app-imaging [record]="record()" [patientId]="p.id" [doctorId]="me.id" (recordCreated)="record.set($event)" />
      </section>

      <form class="panel" (ngSubmit)="finish()">
        <h2>Questionnaire médecin</h2>
        <label>Examen clinique<textarea name="exam" rows="2" [(ngModel)]="f.examination"></textarea></label>
        <label>Diagnostic *<input name="diag" [(ngModel)]="f.diagnosis" required></label>
        <div class="grid2">
          <label>Plan de traitement<textarea name="plan" rows="2" [(ngModel)]="f.treatmentPlan"></textarea></label>
          <label>Recommandations<textarea name="reco" rows="2" [(ngModel)]="f.recommendations"></textarea></label>
        </div>
        <div class="grid2">
          <label>Tension mesurée<input name="bp" [(ngModel)]="bloodPressure" placeholder="12/8"></label>
          <label class="check"><input type="checkbox" name="fu" [(ngModel)]="f.followUpRequired"> Contrôle à prévoir
            @if (f.followUpRequired) { <input type="date" name="fud" [(ngModel)]="f.followUpDate" required> }</label>
        </div>

        <h3>Ordonnance</h3>
        @for (it of items; track $index) {
          <div class="med-row">
            <input [name]="'m' + $index" [(ngModel)]="it.medicationName" placeholder="Médicament">
            <input [name]="'d' + $index" [(ngModel)]="it.dosage" placeholder="Posologie">
            <input [name]="'u' + $index" [(ngModel)]="it.duration" placeholder="Durée">
            <button type="button" class="icon-btn" (click)="items.splice($index, 1)">✕</button>
          </div>
        }
        <button type="button" class="btn ghost small" (click)="items.push({ medicationName: '', dosage: '', duration: '' })">+ Ajouter un médicament</button>

        <h3>Facture</h3>
        <label class="inline">Montant (DT) <input name="amount" type="number" min="1" [(ngModel)]="amount"></label>

        @if (steps().length) {
          <ul class="steps">@for (s of steps(); track $index) { <li [class.err]="s.startsWith('✗')">{{ s }}</li> }</ul>
        }
        <div class="row-end">
          <button class="btn primary" [disabled]="saving() || !f.diagnosis || done()">{{ done() ? 'Consultation terminée ✓' : saving() ? 'Enregistrement…' : 'Terminer la consultation' }}</button>
        </div>
      </form>
    </div>
  }`
})
export class ConsultationComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  me = inject(AuthService).user()!;
  dt = dateTime; d = day;

  rdv = signal<Appointment | null>(null);
  patient = signal<User | null>(null);
  pform = signal<PatientQuestionnaire | null>(null);
  record = signal<MedicalRecord | null>(null);
  saving = signal(false);
  done = signal(false);
  steps = signal<string[]>([]);

  f = { examination: '', diagnosis: '', treatmentPlan: '', recommendations: '', followUpRequired: false, followUpDate: '' };
  bloodPressure = '';
  items: PrescriptionItem[] = [{ medicationName: '', dosage: '', duration: '' }];
  amount = this.me.consultationFee ?? 60;

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.api.appointment(id).subscribe({
      next: a => {
        this.rdv.set(a);
        this.api.user(a.patientId).subscribe(p => this.patient.set(p));
        this.api.patientForms({ patientId: a.patientId }).subscribe(l => this.pform.set(l.find(q => q.appointmentId === a.id) ?? null));
        this.api.recordOfPatient(a.patientId).subscribe({ next: r => { this.record.set(r); this.bloodPressure = r.bloodPressure || ''; }, error: () => {} });
      },
      error: e => this.toast.error(e)
    });
  }

  /** Enchaîne les appels aux microservices, chaque étape est affichée. */
  finish(): void {
    const a = this.rdv()!;
    const p = this.patient()!;
    this.saving.set(true);
    this.steps.set([]);
    const log = (s: string) => this.steps.update(l => [...l, s]);
    const meds = this.items.filter(i => i.medicationName.trim());

    this.api.createDoctorForm({
      doctorId: this.me.id, patientId: a.patientId, appointmentId: a.id, examination: this.f.examination,
      diagnosis: this.f.diagnosis, treatmentPlan: this.f.treatmentPlan, recommendations: this.f.recommendations,
      followUpRequired: this.f.followUpRequired, followUpDate: this.f.followUpRequired ? this.f.followUpDate : null
    }).pipe(
      map(() => log('✓ Questionnaire médecin enregistré (form-service)')),
      concatMap(() => this.ensureRecord(a.patientId)),
      concatMap(r => this.api.addConsultation(r.id, {
        appointmentId: a.id, doctorId: this.me.id, date: a.dateTime, diagnosis: this.f.diagnosis,
        notes: [this.f.treatmentPlan, this.f.recommendations].filter(Boolean).join(' — ')
      })),
      map(() => log('✓ Consultation ajoutée au dossier (medical-record-service)')),
      concatMap(() => meds.length
        ? this.api.createPrescription({ patientId: a.patientId, doctorId: this.me.id, appointmentId: a.id, notes: this.f.diagnosis, items: meds })
            .pipe(map(() => log(`✓ Ordonnance de ${meds.length} médicament(s) (prescription-service)`)))
        : of(log("– Pas d'ordonnance"))),
      concatMap(() => this.api.createInvoice({ patientId: a.patientId, doctorId: this.me.id, appointmentId: a.id, amount: this.amount })),
      map(inv => log(`✓ Facture #${inv.id} de ${inv.amount} DT (billing-service)`)),
      concatMap(() => this.api.completeAppointment(a.id)),
      map(() => log('✓ Rendez-vous terminé (appointment-service)')),
      concatMap(() => this.api.notify({
        recipientId: String(p.id), recipientEmail: p.email, type: 'OTHER', channel: 'IN_APP',
        subject: 'Compte rendu disponible',
        message: `Dr ${this.me.lastName} a terminé votre consultation : compte rendu et facture sont disponibles.`
      }).pipe(catchError(() => of(null)))),
      map(notification => log(notification ? '✓ Compte rendu notifié' : 'Compte rendu enregistré. Notification directe indisponible.'))
    ).subscribe({
      next: () => { this.done.set(true); this.saving.set(false); this.toast.ok('Consultation terminée'); },
      error: e => { log('✗ ' + errorMessage(e)); this.saving.set(false); }
    });
  }

  private ensureRecord(patientId: number): Observable<MedicalRecord> {
    const r = this.record();
    if (r) {
      return this.api.updateRecord(r.id, { bloodPressure: this.bloodPressure || r.bloodPressure, antecedents: r.antecedents, allergies: r.allergies })
        .pipe(map(x => { log2(this, '✓ Dossier médical mis à jour'); return x; }));
    }
    const allergies = (this.pform()?.allergies || '').split(',').map(s => s.trim()).filter(s => s && s.toLowerCase() !== 'aucune');
    return this.api.createRecord({ patientId, bloodPressure: this.bloodPressure, antecedents: [], allergies })
      .pipe(map(x => { this.record.set(x); log2(this, '✓ Dossier médical créé (MongoDB)'); return x; }));
  }
}

function log2(c: ConsultationComponent, s: string): void { c.steps.update(l => [...l, s]); }
