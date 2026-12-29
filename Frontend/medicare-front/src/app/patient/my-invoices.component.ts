import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Invoice } from '../core/models';
import { NamesService } from '../core/names.service';
import { ToastService } from '../core/toast.service';
import { STATUS_LABEL, day, dateTime } from '../core/format';
import { printInvoice } from '../core/print';
import { IconComponent } from '../shared/icon.component';

/** Factures : le patient paie, le médecin voit son chiffre d'affaires ; les deux peuvent imprimer. */
@Component({
  selector: 'app-invoices',
  standalone: true,
  imports: [IconComponent],
  template: `
  <header class="page-head"><div><h1>Factures</h1><p class="muted">{{ doctor ? 'Factures de vos consultations.' : 'Payez vos consultations en ligne.' }}</p></div></header>
  <div class="stats">
    <div class="stat"><span>{{ doctor ? 'Encaissé' : 'Payé' }}</span><strong>{{ total('PAID') }} DT</strong></div>
    <div class="stat"><span>En attente</span><strong>{{ total('UNPAID') }} DT</strong></div>
    <div class="stat"><span>Factures</span><strong>{{ list().length }}</strong></div>
  </div>
  <table class="table">
    <thead><tr><th>N°</th><th>Date</th><th>{{ doctor ? 'Patient' : 'Médecin' }}</th><th>Montant</th><th>Statut</th><th></th></tr></thead>
    <tbody>
      @for (i of list(); track i.id) {
        <tr>
          <td>#{{ i.id }}</td>
          <td>{{ d(i.issueDate) }}</td>
          <td>{{ names.name(doctor ? i.patientId : i.doctorId) }}</td>
          <td><strong>{{ i.amount }} DT</strong></td>
          <td><span class="status s-{{ i.status }}">{{ label[i.status] }}</span>
            @if (i.payment) { <small class="muted"> {{ i.payment.method === 'CARD' ? 'carte' : 'espèces' }}, {{ dt(i.payment.paidAt) }}</small> }</td>
          <td class="right">
            <button class="btn ghost small" (click)="print(i)" title="Imprimer ou enregistrer en PDF"><app-icon name="printer" [size]="16" />Imprimer</button>
            @if (!doctor && i.status === 'UNPAID') {
              <button class="btn primary small" (click)="pay(i, 'CARD')">Payer par carte</button>
              <button class="btn ghost small" (click)="pay(i, 'CASH')">Espèces</button>
            }
          </td>
        </tr>
      } @empty { <tr><td colspan="6" class="empty small">Aucune facture.</td></tr> }
    </tbody>
  </table>`
})
export class InvoicesComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private me = inject(AuthService).user()!;
  names = inject(NamesService);
  label = STATUS_LABEL; d = day; dt = dateTime;
  doctor = this.me.role === 'DOCTOR';
  list = signal<Invoice[]>([]);
  total = (s: string) => this.list().filter(i => i.status === s).reduce((t, i) => t + Number(i.amount), 0);
  sortedList = computed(() => this.list());

  ngOnInit(): void { this.load(); }

  load(): void {
    const obs = this.doctor ? this.api.invoicesOfDoctor(this.me.id) : this.api.invoicesOfPatient(this.me.id);
    obs.subscribe(l => {
      const mine = [...l].sort((a, b) => b.id - a.id);
      this.list.set(mine);
      this.names.ensure(mine.map(i => this.doctor ? i.patientId : i.doctorId));
    });
  }

  /** Imprime la facture (médecin + patient + montant + statut du paiement). */
  print(i: Invoice): void {
    const doctor = this.doctor ? this.me : this.names.user(i.doctorId);
    const patient = this.doctor ? this.names.user(i.patientId) : this.me;
    if (!printInvoice(i, doctor, patient)) this.toast.error(null, 'Autorisez les fenêtres pop-up pour imprimer');
  }

  pay(i: Invoice, method: 'CARD' | 'CASH'): void {
    this.api.payInvoice(i.id, method).subscribe({
      next: paid => {
        this.toast.ok(`Facture #${i.id} payée`);
        if (!paid.notificationQueued) this.api.notify({ recipientId: String(this.me.id), recipientEmail: this.me.email, type: 'PAYMENT_COMPLETED', channel: 'IN_APP',
          subject: 'Paiement reçu', message: `Paiement de ${i.amount} DT reçu pour la facture #${i.id}.` }).subscribe({ error: () => {} });
        this.load();
      },
      error: e => this.toast.error(e)
    });
  }
}
