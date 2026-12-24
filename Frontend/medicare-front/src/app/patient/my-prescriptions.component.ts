import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Prescription } from '../core/models';
import { NamesService } from '../core/names.service';
import { STATUS_LABEL, day } from '../core/format';

/** Liste d'ordonnances : utilisée par le patient et par le médecin. */
@Component({
  selector: 'app-prescriptions',
  standalone: true,
  template: `
  <header class="page-head"><div><h1>Ordonnances</h1><p class="muted">{{ doctor ? 'Ordonnances que vous avez rédigées.' : 'Vos ordonnances à présenter en pharmacie.' }}</p></div></header>
  <div class="cards">
    @for (p of list(); track p.id) {
      <article class="card rx">
        <div class="row-between">
          <strong>Ordonnance n° {{ p.id }}</strong>
          <span class="status s-{{ p.status }}">{{ label[p.status] }}</span>
        </div>
        <p class="muted">{{ d(p.issueDate) }} · {{ names.name(doctor ? p.patientId : p.doctorId) }}</p>
        <ul class="meds">
          @for (i of p.items; track $index) {
            <li><strong>{{ i.medicationName }}</strong><span>{{ i.dosage }} · {{ i.duration }}</span></li>
          }
        </ul>
        @if (p.notes) { <p class="muted small">{{ p.notes }}</p> }
      </article>
    } @empty { <div class="empty">Aucune ordonnance.</div> }
  </div>`
})
export class PrescriptionsComponent implements OnInit {
  private api = inject(ApiService);
  private me = inject(AuthService).user()!;
  names = inject(NamesService);
  label = STATUS_LABEL; d = day;
  doctor = this.me.role === 'DOCTOR';
  list = signal<Prescription[]>([]);

  ngOnInit(): void {
    const obs = this.doctor ? this.api.prescriptions() : this.api.prescriptionsOfPatient(this.me.id);
    obs.subscribe(l => {
      const mine = this.doctor ? l.filter(p => p.doctorId === this.me.id) : l;
      this.list.set(mine.sort((a, b) => b.id - a.id));
      this.names.ensure(mine.map(p => this.doctor ? p.patientId : p.doctorId));
    });
  }
}
