import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Appointment, Certificate, CertificateRequest, CertificateType, User } from '../core/models';
import { NamesService } from '../core/names.service';
import { ToastService } from '../core/toast.service';
import { CERT_TYPE_LABEL, STATUS_LABEL, dateTime, day, today } from '../core/format';
import { printCertificate } from '../core/print';
import { IconComponent } from '../shared/icon.component';

/** Texte proposé au médecin selon le type de certificat (modifiable). */
const TEMPLATES: Record<CertificateType, string> = {
  MEDICAL: "Ne présente à ce jour aucun signe clinique de maladie contagieuse et son état de santé est satisfaisant.",
  ARRET_TRAVAIL: "Présente un état de santé nécessitant un arrêt de travail.",
  APTITUDE_SPORT: "Ne présente aucune contre-indication cliniquement décelable à la pratique du sport.",
  PRESENCE: "S'est présenté(e) à mon cabinet ce jour pour une consultation médicale."
};

interface IssueDraft { content: string; restDays: number | null; startDate: string; rejecting: boolean; comment: string; }

/**
 * Certificats (certificate-service) :
 *  - patient : demande un certificat à un médecin, suit la demande, imprime le certificat délivré ;
 *  - médecin : délivre (texte, jours de repos) ou refuse les demandes, imprime les certificats.
 */
@Component({
  selector: 'app-certificates',
  standalone: true,
  imports: [FormsModule, IconComponent],
  template: `
  <header class="page-head"><div>
    <h1>Certificats</h1>
    <p class="muted">{{ doctor ? 'Demandes de certificats de vos patients.' : 'Demandez un certificat à votre médecin, puis imprimez-le.' }}</p>
  </div></header>

  @if (!doctor) {
    <!-- ================= PATIENT : nouvelle demande ================= -->
    <section class="card block">
      <h3>Nouvelle demande</h3>
      <form (ngSubmit)="send()">
        <div class="grid2">
          <label>Médecin *
            <select name="doctor" [(ngModel)]="form.doctorId" (ngModelChange)="form.appointmentId = null" required>
              <option [ngValue]="null" disabled>Choisir un médecin</option>
              @for (d of doctors(); track d.id) { <option [ngValue]="d.id">Dr {{ d.firstName }} {{ d.lastName }} — {{ d.speciality }}</option> }
            </select>
          </label>
          <label>Type de certificat *
            <select name="type" [(ngModel)]="form.type" required>
              @for (t of types; track t) { <option [value]="t">{{ typeLabel[t] }}</option> }
            </select>
          </label>
        </div>
        <label>Rendez-vous concerné (optionnel)
          <select name="rdv" [(ngModel)]="form.appointmentId">
            <option [ngValue]="null">Aucun</option>
            @for (a of rdvWithDoctor(); track a.id) { <option [ngValue]="a.id">#{{ a.id }} — {{ dt(a.dateTime) }} ({{ label[a.status] }})</option> }
          </select>
        </label>
        <label>Motif de la demande *
          <textarea name="reason" rows="2" [(ngModel)]="form.reason" required placeholder="Ex. justificatif d'absence pour mon employeur"></textarea>
        </label>
        <div class="row-end"><button class="btn primary" [disabled]="sending() || !form.doctorId || !form.reason.trim()">Envoyer la demande</button></div>
      </form>
    </section>

    <h3>Mes demandes</h3>
    <table class="table">
      <thead><tr><th>Date</th><th>Type</th><th>Médecin</th><th>Motif</th><th>Statut</th><th></th></tr></thead>
      <tbody>
        @for (r of requests(); track r.id) {
          <tr>
            <td>{{ d(r.requestedAt) }}</td>
            <td>{{ typeLabel[r.type] }}</td>
            <td>{{ names.name(r.doctorId) }}</td>
            <td>{{ r.reason }}
              @if (r.status === 'REJECTED' && r.doctorComment) { <br><small class="muted">Réponse : {{ r.doctorComment }}</small> }</td>
            <td><span class="status s-{{ r.status }}">{{ label[r.status] }}</span></td>
            <td class="right">
              @if (certOf(r.id); as c) { <button class="btn primary small" (click)="print(c)"><app-icon name="printer" [size]="16" />Imprimer</button> }
              @if (r.status === 'PENDING') { <button class="btn ghost small" (click)="cancel(r)">Annuler</button> }
            </td>
          </tr>
        } @empty { <tr><td colspan="6" class="empty small">Aucune demande pour le moment.</td></tr> }
      </tbody>
    </table>
  } @else {
    <!-- ================= MÉDECIN ================= -->
    <div class="chips">
      <button class="chip" [class.on]="tab() === 'pending'" (click)="tab.set('pending')">À traiter ({{ pending().length }})</button>
      <button class="chip" [class.on]="tab() === 'done'" (click)="tab.set('done')">Historique ({{ done().length }})</button>
    </div>

    @if (tab() === 'pending') {
      <div class="cards">
        @for (r of pending(); track r.id) {
          <article class="card block">
            <div class="row-between">
              <strong>{{ names.name(r.patientId) }} — {{ typeLabel[r.type] }}</strong>
              <small class="muted">demandé le {{ dt(r.requestedAt) }}</small>
            </div>
            <p>« {{ r.reason }} »@if (r.appointmentId) { <small class="muted"> · RDV #{{ r.appointmentId }}</small> }</p>
            @if (drafts[r.id]; as f) {
              @if (!f.rejecting) {
                <form class="inline-form" (ngSubmit)="issue(r)">
                  <label>Texte du certificat *<textarea name="content{{ r.id }}" rows="3" [(ngModel)]="f.content" required></textarea></label>
                  <div class="grid2">
                    <label>Jours de repos {{ r.type === 'ARRET_TRAVAIL' ? '*' : '' }}<input name="days{{ r.id }}" type="number" min="0" max="365" [(ngModel)]="f.restDays"></label>
                    <label>À partir du {{ r.type === 'ARRET_TRAVAIL' ? '*' : '' }}<input name="start{{ r.id }}" type="date" [(ngModel)]="f.startDate"></label>
                  </div>
                  <div class="row-end">
                    <button type="button" class="btn ghost small" (click)="f.rejecting = true">Refuser</button>
                    <button class="btn primary small" [disabled]="!f.content.trim()">Délivrer le certificat</button>
                  </div>
                </form>
              } @else {
                <form class="inline-form" (ngSubmit)="reject(r)">
                  <label>Raison du refus *<textarea name="comment{{ r.id }}" rows="2" [(ngModel)]="f.comment" required placeholder="Ex. une consultation est nécessaire avant de délivrer ce certificat"></textarea></label>
                  <div class="row-end">
                    <button type="button" class="btn ghost small" (click)="f.rejecting = false">Retour</button>
                    <button class="btn danger small" [disabled]="!f.comment.trim()">Confirmer le refus</button>
                  </div>
                </form>
              }
            }
          </article>
        } @empty { <div class="empty">Aucune demande en attente.</div> }
      </div>
    } @else {
      <table class="table">
        <thead><tr><th>Date</th><th>Patient</th><th>Type</th><th>Statut</th><th>N°</th><th></th></tr></thead>
        <tbody>
          @for (r of done(); track r.id) {
            <tr>
              <td>{{ d(r.processedAt || r.requestedAt) }}</td>
              <td>{{ names.name(r.patientId) }}</td>
              <td>{{ typeLabel[r.type] }}</td>
              <td><span class="status s-{{ r.status }}">{{ label[r.status] }}</span>
                @if (r.status === 'REJECTED') { <br><small class="muted">{{ r.doctorComment }}</small> }</td>
              <td>{{ certOf(r.id)?.number || '–' }}</td>
              <td class="right">@if (certOf(r.id); as c) { <button class="btn ghost small" (click)="print(c)"><app-icon name="printer" [size]="16" />Imprimer</button> }</td>
            </tr>
          } @empty { <tr><td colspan="6" class="empty small">Aucune demande traitée.</td></tr> }
        </tbody>
      </table>
    }
  }`
})
export class CertificatesComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private me = inject(AuthService).user()!;
  names = inject(NamesService);
  doctor = this.me.role === 'DOCTOR';
  d = day; dt = dateTime; label = STATUS_LABEL; typeLabel = CERT_TYPE_LABEL;
  types: CertificateType[] = ['MEDICAL', 'ARRET_TRAVAIL', 'APTITUDE_SPORT', 'PRESENCE'];

  requests = signal<CertificateRequest[]>([]);
  certs = signal<Certificate[]>([]);
  doctors = signal<User[]>([]);
  appointments = signal<Appointment[]>([]);
  sending = signal(false);
  tab = signal<'pending' | 'done'>('pending');
  drafts: Record<number, IssueDraft> = {};

  form: { doctorId: number | null; type: CertificateType; appointmentId: number | null; reason: string } =
    { doctorId: null, type: 'MEDICAL', appointmentId: null, reason: '' };

  pending = computed(() => this.requests().filter(r => r.status === 'PENDING'));
  done = computed(() => this.requests().filter(r => r.status !== 'PENDING'));
  /** Rendez-vous du patient avec le médecin choisi (méthode : form n'est pas un signal). */
  rdvWithDoctor(): Appointment[] { return this.appointments().filter(a => a.doctorId === this.form.doctorId); }

  ngOnInit(): void {
    if (!this.doctor) {
      this.api.users('DOCTOR').subscribe(l => this.doctors.set(l));
      this.api.appointmentsOfPatient(this.me.id).subscribe(l => this.appointments.set(l));
    }
    this.load();
  }

  load(): void {
    const by = this.doctor ? { doctorId: this.me.id } : { patientId: this.me.id };
    forkJoin({ r: this.api.certificateRequests(by), c: this.api.certificates(by) }).subscribe({
      next: ({ r, c }) => {
        this.requests.set(r);
        this.certs.set(c);
        this.names.ensure(r.map(x => this.doctor ? x.patientId : x.doctorId));
        r.filter(x => x.status === 'PENDING' && !this.drafts[x.id]).forEach(x => this.drafts[x.id] = {
          content: TEMPLATES[x.type], restDays: x.type === 'ARRET_TRAVAIL' ? 3 : null,
          startDate: x.type === 'ARRET_TRAVAIL' ? today() : '', rejecting: false, comment: ''
        });
      },
      error: e => this.toast.error(e)
    });
  }

  certOf(requestId: number): Certificate | undefined { return this.certs().find(c => c.requestId === requestId); }

  // ---------- patient
  send(): void {
    if (!this.form.doctorId) return;
    this.sending.set(true);
    this.api.requestCertificate({ patientId: this.me.id, doctorId: this.form.doctorId, appointmentId: this.form.appointmentId,
      type: this.form.type, reason: this.form.reason.trim() }).subscribe({
      next: () => {
        this.toast.ok('Demande envoyée au médecin');
        this.form = { doctorId: null, type: 'MEDICAL', appointmentId: null, reason: '' };
        this.sending.set(false);
        this.load();
      },
      error: e => { this.toast.error(e); this.sending.set(false); }
    });
  }

  cancel(r: CertificateRequest): void {
    this.api.deleteCertificateRequest(r.id).subscribe({
      next: () => { this.toast.ok('Demande annulée'); this.load(); },
      error: e => this.toast.error(e)
    });
  }

  // ---------- médecin
  issue(r: CertificateRequest): void {
    const f = this.drafts[r.id];
    this.api.issueCertificate(r.id, { content: f.content.trim(), restDays: f.restDays, startDate: f.startDate || null }).subscribe({
      next: c => {
        this.toast.ok(`Certificat ${c.number} délivré`);
        if (!c.notificationQueued) this.notifyPatient(r, 'Certificat disponible', `Votre ${CERT_TYPE_LABEL[r.type].toLowerCase()} (${c.number}) est prêt : vous pouvez l'imprimer dans "Certificats".`);
        delete this.drafts[r.id];
        this.load();
      },
      error: e => this.toast.error(e)
    });
  }

  reject(r: CertificateRequest): void {
    const f = this.drafts[r.id];
    this.api.rejectCertificate(r.id, f.comment.trim()).subscribe({
      next: () => {
        this.toast.ok('Demande refusée');
        this.notifyPatient(r, 'Demande de certificat refusée', `Votre demande (${CERT_TYPE_LABEL[r.type]}) a été refusée : ${f.comment.trim()}`);
        delete this.drafts[r.id];
        this.load();
      },
      error: e => this.toast.error(e)
    });
  }

  private notifyPatient(r: CertificateRequest, subject: string, message: string): void {
    this.api.notify({ recipientId: String(r.patientId), recipientEmail: this.names.user(r.patientId)?.email,
      type: 'OTHER', channel: 'IN_APP', subject, message }).subscribe({ error: () => {} });
  }

  // ---------- impression (patient et médecin)
  print(c: Certificate): void {
    const doctor = this.doctor ? this.me : this.names.user(c.doctorId);
    const patient = this.doctor ? this.names.user(c.patientId) : this.me;
    if (!printCertificate(c, doctor, patient)) this.toast.error(null, 'Autorisez les fenêtres pop-up pour imprimer');
  }
}
