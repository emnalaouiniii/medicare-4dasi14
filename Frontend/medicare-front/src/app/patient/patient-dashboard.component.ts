import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Appointment, Certificate, CertificateRequest, Invoice, Prescription } from '../core/models';
import { NamesService } from '../core/names.service';
import { CERT_TYPE_LABEL, day } from '../core/format';
import { IconComponent } from '../shared/icon.component';
import { PulseComponent } from '../shared/logo.component';
import { dateParts, fromNow, greeting, longToday } from '../shared/date-parts';

/** Accueil patient : prochain rendez-vous, chiffres clés, raccourcis, dernières ordonnances. */
@Component({
  selector: 'app-patient-dashboard',
  standalone: true,
  imports: [RouterLink, IconComponent, PulseComponent],
  template: `
  <header class="dash-head">
    <div>
      <h1>{{ hello }}, {{ me.firstName }}</h1>
      <p class="date">{{ todayLabel }}</p>
    </div>
    <a class="btn primary" routerLink="/patient/prendre-rdv"><app-icon name="plus" [size]="18" />Prendre rendez-vous</a>
  </header>

  <div class="dash-grid">
    <div class="dash-col">
      @if (next(); as n) {
        <article class="ticket" aria-label="Prochain rendez-vous">
          <div class="ticket-date">
            <span class="num">{{ parts(n.dateTime).num }}</span>
            <span class="mon">{{ parts(n.dateTime).mon }}</span>
            <span class="wday">{{ parts(n.dateTime).wday }}</span>
          </div>
          <div class="ticket-body">
            <span class="kicker">Prochain rendez-vous, {{ rel(n.dateTime) }}</span>
            <h2>{{ names.name(n.doctorId) }}</h2>
            <span class="muted">{{ names.user(n.doctorId)?.speciality }}{{ n.reason ? ' — ' + n.reason : '' }}</span>
            <span class="when"><app-icon name="clock" [size]="18" />{{ parts(n.dateTime).hour }}</span>
            <div class="row-end">
              <a class="btn small" routerLink="/patient/rendez-vous" [queryParams]="{ questionnaire: n.id }"><app-icon name="clipboard" [size]="16" />Questionnaire</a>
              <a class="btn ghost small" routerLink="/patient/rendez-vous">Voir mes rendez-vous</a>
            </div>
          </div>
        </article>
      } @else {
        <article class="ticket empty-ticket">
          <div class="ticket-body">
            <h2>Aucun rendez-vous à venir</h2>
            <p class="muted">Choisissez un médecin et un créneau libre : la confirmation arrive dans vos notifications.</p>
            <div class="row-end"><a class="btn primary small" routerLink="/patient/prendre-rdv">Trouver un médecin</a></div>
          </div>
        </article>
      }

      <div class="kpis">
        <a class="kpi" routerLink="/patient/rendez-vous">
          <span class="k-top">À venir<app-icon name="calendar" [size]="18" /></span>
          <strong>{{ upcoming().length }}</strong><small>rendez-vous confirmés</small>
        </a>
        <a class="kpi" routerLink="/patient/factures">
          <span class="k-top">À payer<app-icon name="wallet" [size]="18" /></span>
          <strong>{{ toPay() }}</strong><small>DT, {{ unpaid().length }} facture{{ unpaid().length > 1 ? 's' : '' }}</small>
        </a>
        <a class="kpi" routerLink="/patient/certificats">
          <span class="k-top">Certificats<app-icon name="certificate" [size]="18" /></span>
          <strong>{{ certs().length }}</strong><small>délivré{{ certs().length > 1 ? 's' : '' }}, {{ pendingCerts() }} en attente</small>
        </a>
        <a class="kpi" routerLink="/patient/notifications">
          <span class="k-top">Notifications<app-icon name="bell" [size]="18" /></span>
          <strong>{{ unread() }}</strong><small>non lue{{ unread() > 1 ? 's' : '' }}</small>
        </a>
      </div>

      <section class="panel">
        <div class="panel-head"><h2>Dernières ordonnances</h2><a routerLink="/patient/ordonnances">Tout voir</a></div>
        <ul class="day-list icons">
          @for (p of lastRx(); track p.id) {
            <li>
              <span class="t"><app-icon name="pill" [size]="20" /></span>
              <span class="who">
                <strong>{{ medsOf(p) }}</strong>
                <small>{{ names.name(p.doctorId) }}, {{ d(p.issueDate) }}</small>
              </span>
              <span class="status s-{{ p.status }}">{{ p.status === 'ISSUED' ? 'À retirer' : 'Retirée' }}</span>
            </li>
          } @empty { <li class="empty small" style="display:block">Aucune ordonnance pour le moment.</li> }
        </ul>
      </section>
    </div>

    <div class="dash-col">
      <section class="panel">
        <h2>Accès rapide</h2>
        <div class="quick">
          <a routerLink="/patient/prendre-rdv"><app-icon name="search" />Trouver un médecin</a>
          <a routerLink="/patient/certificats"><app-icon name="certificate" />Demander un certificat</a>
          <a routerLink="/patient/dossier"><app-icon name="folder" />Mon dossier médical</a>
          <a routerLink="/patient/factures"><app-icon name="printer" />Imprimer une facture</a>
        </div>
      </section>

      <section class="panel">
        <div class="panel-head"><h2>Mes certificats</h2><a routerLink="/patient/certificats">Gérer</a></div>
        <ul class="day-list icons">
          @for (r of lastRequests(); track r.id) {
            <li>
              <span class="t"><app-icon name="certificate" [size]="20" /></span>
              <span class="who"><strong>{{ certLabel[r.type] }}</strong><small>{{ names.name(r.doctorId) }}, {{ d(r.requestedAt) }}</small></span>
              <span class="status s-{{ r.status }}">{{ r.status === 'APPROVED' ? 'Délivré' : r.status === 'REJECTED' ? 'Refusé' : 'En attente' }}</span>
            </li>
          } @empty { <li class="empty small" style="display:block">Aucune demande de certificat.</li> }
        </ul>
      </section>

      <app-pulse class="pulse-line" />
    </div>
  </div>`
})
export class PatientDashboardComponent implements OnInit {
  private api = inject(ApiService);
  me = inject(AuthService).user()!;
  names = inject(NamesService);
  hello = greeting(); todayLabel = longToday();
  d = day; parts = dateParts; rel = fromNow; certLabel = CERT_TYPE_LABEL;

  appointments = signal<Appointment[]>([]);
  invoices = signal<Invoice[]>([]);
  prescriptions = signal<Prescription[]>([]);
  requests = signal<CertificateRequest[]>([]);
  certs = signal<Certificate[]>([]);
  unread = signal(0);

  upcoming = computed(() => this.appointments()
    .filter(a => a.status === 'CONFIRMED' && new Date(a.dateTime).getTime() >= Date.now() - 3600000)
    .sort((a, b) => a.dateTime.localeCompare(b.dateTime)));
  next = computed(() => this.upcoming()[0]);
  unpaid = computed(() => this.invoices().filter(i => i.status === 'UNPAID'));
  toPay = computed(() => this.unpaid().reduce((t, i) => t + Number(i.amount), 0));
  pendingCerts = computed(() => this.requests().filter(r => r.status === 'PENDING').length);
  lastRx = computed(() => [...this.prescriptions()].sort((a, b) => b.id - a.id).slice(0, 3));
  lastRequests = computed(() => this.requests().slice(0, 3));

  ngOnInit(): void {
    const id = this.me.id;
    const safe = <T>(o: import('rxjs').Observable<T>, fallback: T) => o.pipe(catchError(() => of(fallback)));
    forkJoin({
      a: safe(this.api.appointmentsOfPatient(id), [] as Appointment[]),
      i: safe(this.api.invoicesOfPatient(id), [] as Invoice[]),
      p: safe(this.api.prescriptionsOfPatient(id), [] as Prescription[]),
      r: safe(this.api.certificateRequests({ patientId: id }), [] as CertificateRequest[]),
      c: safe(this.api.certificates({ patientId: id }), [] as Certificate[]),
      n: safe(this.api.unreadCount(id), { unread: 0 })
    }).subscribe(x => {
      this.appointments.set(x.a); this.invoices.set(x.i); this.prescriptions.set(x.p);
      this.requests.set(x.r); this.certs.set(x.c); this.unread.set(x.n.unread);
      this.names.ensure([...x.a.map(v => v.doctorId), ...x.p.map(v => v.doctorId), ...x.r.map(v => v.doctorId)]);
    });
  }

  medsOf(p: Prescription): string {
    const names = p.items.map(i => i.medicationName);
    return names.length ? names.slice(0, 2).join(', ') + (names.length > 2 ? ` +${names.length - 2}` : '') : 'Ordonnance';
  }
}
