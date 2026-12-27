import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Consultation, MedicalRecord } from '../core/models';
import { NamesService } from '../core/names.service';
import { dateTime } from '../core/format';
import { ImagingComponent } from '../shared/imaging.component';

/** Patient : son dossier médical (MongoDB) et ses consultations. */
@Component({
  selector: 'app-my-record',
  standalone: true,
  imports: [ImagingComponent],
  template: `
  <header class="page-head"><div><h1>Mon dossier médical</h1><p class="muted">Rempli par vos médecins après chaque consultation.</p></div></header>
  @if (record(); as r) {
    <div class="stats">
      <div class="stat"><span>Tension</span><strong>{{ r.bloodPressure || '–' }}</strong></div>
      <div class="stat"><span>Groupe sanguin</span><strong>{{ (me?.bloodType || '–').replace('_POS', '+').replace('_NEG', '−') }}</strong></div>
      <div class="stat"><span>Consultations</span><strong>{{ consultations().length }}</strong></div>
    </div>
    <div class="grid2">
      <section class="card block"><h3>Antécédents</h3>
        @for (x of r.antecedents; track x) { <span class="tag">{{ x }}</span> } @empty { <span class="muted">Aucun</span> }
      </section>
      <section class="card block"><h3>Allergies</h3>
        @for (x of r.allergies; track x) { <span class="tag warn">{{ x }}</span> } @empty { <span class="muted">Aucune</span> }
      </section>
    </div>
    <section class="panel" style="margin: 20px 0">
      <h2>Imagerie médicale</h2>
      <p class="muted small" style="margin-bottom:12px">Scanners, IRM, radiographies et échographies ajoutés par vos médecins.</p>
      <app-imaging [record]="r" [patientId]="r.patientId" />
    </section>
    <h2>Consultations</h2>
    @for (c of consultations(); track c.id) {
      <article class="card block">
        <div class="row-between"><strong>{{ c.diagnosis }}</strong><span class="muted">{{ dt(c.date) }}</span></div>
        <p class="muted">{{ names.name(c.doctorId) }}</p>
        @if (c.notes) { <p>{{ c.notes }}</p> }
      </article>
    } @empty { <div class="empty small">Aucune consultation enregistrée.</div> }
  } @else if (loaded()) {
    <div class="empty">Vous n'avez pas encore de dossier médical. Il sera créé par votre médecin lors de votre première consultation.</div>
  }`
})
export class MyRecordComponent implements OnInit {
  private api = inject(ApiService);
  names = inject(NamesService);
  me = inject(AuthService).user();
  dt = dateTime;
  record = signal<MedicalRecord | null>(null);
  consultations = signal<Consultation[]>([]);
  loaded = signal(false);

  ngOnInit(): void {
    this.api.recordOfPatient(this.me!.id).subscribe({
      next: r => {
        this.record.set(r);
        this.loaded.set(true);
        this.api.consultations(r.id).subscribe(c => { this.consultations.set(c); this.names.ensure(c.map(x => x.doctorId)); });
      },
      error: () => this.loaded.set(true)
    });
  }
}
