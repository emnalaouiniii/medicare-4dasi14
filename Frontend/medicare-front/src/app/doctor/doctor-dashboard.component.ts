import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Observable, forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Appointment, CertificateRequest, Invoice, PatientQuestionnaire } from '../core/models';
import { NamesService } from '../core/names.service';
import { CERT_TYPE_LABEL, STATUS_LABEL, dateTime } from '../core/format';
import { IconComponent } from '../shared/icon.component';
import { PulseComponent } from '../shared/logo.component';
import { dateParts, fromNow, greeting, longToday } from '../shared/date-parts';

/** Accueil médecin : prochaine consultation, journée, chiffres clés, demandes à traiter. */
@Component({
  selector: 'app-doctor-dashboard',
  standalone: true,
  imports: [RouterLink, IconComponent, PulseComponent],
  template: `
  <header class="dash-head">
    <div>
      <h1>{{ hello }}, Dr {{ me.lastName }}</h1>
      <p class="date">{{ todayLabel }}</p>
    </div>
    <a class="btn primary" routerLink="/medecin/agenda"><app-icon name="plus" [size]="18" />Ajouter des créneaux</a>
  </header>

  <div class="dash-grid">
    <div class="dash-col">
      @if (next(); as n) {
        <article class="ticket" aria-label="Prochaine consultation">
          <div class="ticket-date">
            <span class="num">{{ parts(n.dateTime).num }}</span>
            <span class="mon">{{ parts(n.dateTime).mon }}</span>
            <span class="wday">{{ parts(n.dateTime).wday }}</span>
          </div>
          <div class="ticket-body">
            <span class="kicker">Prochaine consultation, {{ rel(n.dateTime) }}</span>
            <h2>{{ names.name(n.patientId) }}</h2>
            <span class="muted">{{ n.reason || 'Consultation' }}</span>
            <span class="when"><app-icon name="clock" [size]="18" />{{ parts(n.dateTime).hour }}
              @if (formOf(n.id)) { <span class="tag ok"><app-icon name="check" [size]="14" />Questionnaire reçu</span> }</span>
            <div class="row-end">
              <a class="btn primary small" [routerLink]="['/medecin/consultation', n.id]"><app-icon name="stethoscope" [size]="16" />Démarrer la consultation</a>
            </div>
          </div>
        </article>
      } @else {
        <article class="ticket empty-ticket">
          <div class="ticket-body">
            <h2>Aucune consultation à venir</h2>
            <p class="muted">Ouvrez des créneaux dans votre agenda : les patients pourront les réserver.</p>
            <div class="row-end"><a class="btn primary small" routerLink="/medecin/agenda">Ouvrir l'agenda</a></div>
          </div>
        </article>
      }

      <div class="kpis">
        <a class="kpi" routerLink="/medecin/agenda">
          <span class="k-top">Aujourd'hui<app-icon name="calendar" [size]="18" /></span>
          <strong>{{ today().length }}</strong><small>consultation{{ today().length > 1 ? 's' : '' }}</small>
        </a>
        <a class="kpi" routerLink="/medecin/agenda">
          <span class="k-top">À venir<app-icon name="clock" [size]="18" /></span>
          <strong>{{ upcoming().length }}</strong><small>rendez-vous confirmés</small>
        </a>
        <a class="kpi" routerLink="/medecin/certificats">
          <span class="k-top">Certificats<app-icon name="certificate" [size]="18" /></span>
          <strong>{{ pending().length }}</strong><small>demande{{ pending().length > 1 ? 's' : '' }} à traiter</small>
        </a>
        <a class="kpi" routerLink="/medecin/factures">
          <span class="k-top">Encaissé<app-icon name="wallet" [size]="18" /></span>
          <strong>{{ cashed() }}</strong><small>DT, {{ waiting() }} DT en attente</small>
        </a>
      </div>

      <section class="panel">
        <div class="panel-head"><h2>Ma journée</h2><a routerLink="/medecin/agenda">Agenda complet</a></div>
        <ul class="day-list">
          @for (a of today(); track a.id) {
            <li>
              <span class="t">{{ parts(a.dateTime).hour }}</span>
              <span class="who"><strong>{{ names.name(a.patientId) }}</strong><small>{{ a.reason || 'Consultation' }}</small></span>
              @if (a.status === 'CONFIRMED') {
                <a class="btn small" [routerLink]="['/medecin/consultation', a.id]">Consulter</a>
              } @else { <span class="status s-{{ a.status }}">{{ label[a.status] }}</span> }
            </li>
          } @empty { <li class="empty small" style="display:block">Aucune consultation prévue aujourd'hui.</li> }
        </ul>
      </section>
    </div>

    <div class="dash-col">
      <section class="panel">
        <div class="panel-head"><h2>Certificats à traiter</h2><a routerLink="/medecin/certificats">Tout voir</a></div>
        <ul class="day-list icons">
          @for (r of pending().slice(0, 4); track r.id) {
            <li>
              <span class="t"><app-icon name="certificate" [size]="20" /></span>
              <span class="who"><strong>{{ names.name(r.patientId) }}</strong><small>{{ certLabel[r.type] }}, {{ dt(r.requestedAt) }}</small></span>
              <a class="btn small" routerLink="/medecin/certificats">Traiter</a>
            </li>
          } @empty { <li class="empty small" style="display:block">Aucune demande en attente.</li> }
        </ul>
      </section>

      <section class="panel">
        <h2>Accès rapide</h2>
        <div class="quick">
          <a routerLink="/medecin/agenda"><app-icon name="agenda" />Agenda et créneaux</a>
          <a routerLink="/medecin/questionnaires"><app-icon name="clipboard" />Questionnaires</a>
          <a routerLink="/medecin/ordonnances"><app-icon name="pill" />Ordonnances</a>
          <a routerLink="/medecin/factures"><app-icon name="printer" />Imprimer une facture</a>
        </div>
      </section>

      <app-pulse class="pulse-line" />
    </div>
  </div>`
})
export class DoctorDashboardComponent implements OnInit {
  private api = inject(ApiService);
  me = inject(AuthService).user()!;
  names = inject(NamesService);
  hello = greeting(); todayLabel = longToday();
  parts = dateParts; rel = fromNow; dt = dateTime; label = STATUS_LABEL; certLabel = CERT_TYPE_LABEL;

  appointments = signal<Appointment[]>([]);
  invoices = signal<Invoice[]>([]);
  requests = signal<CertificateRequest[]>([]);
  forms = signal<PatientQuestionnaire[]>([]);

  private isToday = (iso: string) => new Date(iso).toDateString() === new Date().toDateString();
  today = computed(() => this.appointments().filter(a => this.isToday(a.dateTime) && a.status !== 'CANCELLED')
    .sort((a, b) => a.dateTime.localeCompare(b.dateTime)));
  upcoming = computed(() => this.appointments()
    .filter(a => a.status === 'CONFIRMED' && new Date(a.dateTime).getTime() >= Date.now() - 3600000)
    .sort((a, b) => a.dateTime.localeCompare(b.dateTime)));
  next = computed(() => this.upcoming()[0]);
  pending = computed(() => this.requests().filter(r => r.status === 'PENDING'));
  cashed = computed(() => this.sum('PAID'));
  waiting = computed(() => this.sum('UNPAID'));

  ngOnInit(): void {
    const id = this.me.id;
    const safe = <T>(o: Observable<T>, fallback: T) => o.pipe(catchError(() => of(fallback)));
    forkJoin({
      a: safe(this.api.appointmentsOfDoctor(id), [] as Appointment[]),
      i: safe(this.api.invoicesOfDoctor(id), [] as Invoice[]),
      r: safe(this.api.certificateRequests({ doctorId: id }), [] as CertificateRequest[]),
      f: safe(this.api.patientForms({ doctorId: id }), [] as PatientQuestionnaire[])
    }).subscribe(x => {
      this.appointments.set(x.a); this.invoices.set(x.i); this.requests.set(x.r); this.forms.set(x.f);
      this.names.ensure([...x.a.map(v => v.patientId), ...x.r.map(v => v.patientId)]);
    });
  }

  formOf(appointmentId: number) { return this.forms().find(f => f.appointmentId === appointmentId); }
  private sum(s: string): number { return this.invoices().filter(i => i.status === s).reduce((t, i) => t + Number(i.amount), 0); }
}
