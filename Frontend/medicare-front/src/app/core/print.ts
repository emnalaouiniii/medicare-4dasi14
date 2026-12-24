import { Certificate, Invoice, User } from './models';
import { CERT_TYPE_LABEL } from './format';

/**
 * Impression : on ouvre une fenêtre avec un document A4 propre (en-tête MediCare,
 * médecin, patient, contenu, signature) puis on lance window.print().
 * Le navigateur propose alors "Imprimer" ou "Enregistrer en PDF".
 */
export function printDocument(title: string, body: string): boolean {
  const w = window.open('', '_blank', 'width=860,height=1000');
  if (!w) return false;
  w.document.open();
  w.document.write(`<!doctype html><html lang="fr"><head><meta charset="utf-8"><title>${esc(title)}</title>
<style>${CSS}</style></head><body><div class="page">${body}</div></body></html>`);
  w.document.close();
  setTimeout(() => { w.focus(); w.print(); }, 400);
  return true;
}

/** Échappe le texte venant de la base avant de l'insérer dans le HTML. */
export function esc(v: unknown): string {
  return String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]!));
}

const longDate = (d?: string) => d ? new Date(d.length === 10 ? d + 'T00:00:00' : d).toLocaleDateString('fr-FR', { day: '2-digit', month: 'long', year: 'numeric' }) : '';
const fullName = (u?: User) => u ? `${u.firstName} ${u.lastName}` : '';
const civil = (u?: User) => u?.gender === 'FEMALE' ? 'Mme' : u?.gender === 'MALE' ? 'M.' : 'M./Mme';
const money = (n: number | string) => Number(n).toFixed(3) + ' DT';

function header(doctor: User | undefined, docTitle: string, number: string, date: string): string {
  return `
  <header class="head">
    <div>
      <div class="brand"><span>✚</span> MediCare</div>
      <div class="doc">Dr ${esc(fullName(doctor))}</div>
      <div class="muted">${esc(doctor?.speciality || 'Médecin')}</div>
      ${doctor?.phone ? `<div class="muted">Tél. ${esc(doctor.phone)}</div>` : ''}
      ${doctor?.email ? `<div class="muted">${esc(doctor.email)}</div>` : ''}
    </div>
    <div class="right">
      <h1>${esc(docTitle)}</h1>
      <div><b>N° ${esc(number)}</b></div>
      <div class="muted">${esc(date)}</div>
    </div>
  </header>`;
}

function patientBox(patient?: User): string {
  return `
  <section class="box">
    <div class="label">Patient</div>
    <div><b>${esc(civil(patient))} ${esc(fullName(patient))}</b></div>
    ${patient?.birthDate ? `<div class="muted">Né(e) le ${esc(longDate(patient.birthDate))}</div>` : ''}
    ${patient?.phone ? `<div class="muted">Tél. ${esc(patient.phone)}</div>` : ''}
    ${patient?.email ? `<div class="muted">${esc(patient.email)}</div>` : ''}
  </section>`;
}

const signature = (doctor?: User) => `
  <footer class="sign">
    <div>Fait à Tunis, le ${esc(longDate(new Date().toISOString()))}</div>
    <div class="stamp">Signature et cachet<br><b>Dr ${esc(fullName(doctor))}</b></div>
  </footer>
  <div class="foot">Document généré par MediCare — ESPRIT 4DAS-I14</div>`;

/** Facture imprimable (côté patient et côté médecin). */
export function printInvoice(i: Invoice, doctor?: User, patient?: User): boolean {
  const paid = i.status === 'PAID';
  const body = `
  ${header(doctor, 'Facture', 'FAC-' + String(i.id).padStart(5, '0'), 'Émise le ' + longDate(i.issueDate))}
  ${patientBox(patient)}
  <table>
    <thead><tr><th>Désignation</th><th>Rendez-vous</th><th class="num">Montant</th></tr></thead>
    <tbody>
      <tr><td>Consultation${doctor?.speciality ? ' – ' + esc(doctor.speciality) : ''}</td><td>#${esc(i.appointmentId)}</td><td class="num">${money(i.amount)}</td></tr>
    </tbody>
    <tfoot><tr><td colspan="2">Total à payer</td><td class="num">${money(i.amount)}</td></tr></tfoot>
  </table>
  <p class="state ${paid ? 'ok' : i.status === 'CANCELLED' ? 'ko' : 'wait'}">
    ${paid ? `PAYÉE${i.payment ? ` — ${i.payment.method === 'CARD' ? 'carte bancaire' : 'espèces'}, le ${esc(longDate(i.payment.paidAt))}` : ''}`
           : i.status === 'CANCELLED' ? 'ANNULÉE' : 'EN ATTENTE DE PAIEMENT'}
  </p>
  ${signature(doctor)}`;
  return printDocument(`Facture FAC-${i.id}`, body);
}

/** Certificat imprimable (texte officiel selon le type). */
export function printCertificate(c: Certificate, doctor?: User, patient?: User): boolean {
  const title = CERT_TYPE_LABEL[c.type] || 'Certificat';
  const rest = c.restDays && c.restDays > 0
    ? `<p>Son état de santé nécessite un <b>repos de ${c.restDays} jour${c.restDays > 1 ? 's' : ''}</b>,
       du <b>${esc(longDate(c.startDate))}</b> au <b>${esc(longDate(c.endDate))}</b> inclus.</p>` : '';
  const body = `
  ${header(doctor, title, c.number, 'Délivré le ' + longDate(c.issuedAt))}
  ${patientBox(patient)}
  <section class="text">
    <p>Je soussigné(e), <b>Dr ${esc(fullName(doctor))}</b>${doctor?.speciality ? ', ' + esc(doctor.speciality) : ''},
       certifie avoir examiné ${esc(civil(patient))} <b>${esc(fullName(patient))}</b>${patient?.birthDate ? ', né(e) le ' + esc(longDate(patient.birthDate)) : ''}.</p>
    <p class="content">${esc(c.content).replace(/\n/g, '<br>')}</p>
    ${rest}
    <p>Certificat délivré à la demande de l'intéressé(e) et remis en main propre pour servir et valoir ce que de droit.</p>
  </section>
  ${signature(doctor)}`;
  return printDocument(`${title} ${c.number}`, body);
}

const CSS = `
@page { size: A4; margin: 16mm; }
* { box-sizing: border-box; }
body { font-family: "Segoe UI", Arial, sans-serif; color: #0f172a; margin: 0; background: #f1f5f9; }
.page { max-width: 780px; margin: 20px auto; background: #fff; padding: 36px 42px; border-radius: 8px; }
.head { display: flex; justify-content: space-between; gap: 20px; border-bottom: 3px solid #0f766e; padding-bottom: 18px; margin-bottom: 22px; }
.brand { font-size: 22px; font-weight: 800; color: #0f766e; margin-bottom: 8px; }
.brand span { background: #0f766e; color: #fff; border-radius: 6px; padding: 0 6px; margin-right: 4px; }
.doc { font-weight: 700; font-size: 16px; }
.right { text-align: right; }
h1 { margin: 0 0 6px; font-size: 24px; color: #0f766e; text-transform: uppercase; letter-spacing: .5px; }
.muted { color: #64748b; font-size: 13px; }
.box { border: 1px solid #cbd5e1; border-radius: 8px; padding: 12px 16px; margin-bottom: 22px; width: 60%; }
.label { font-size: 11px; text-transform: uppercase; color: #64748b; font-weight: 700; letter-spacing: .5px; margin-bottom: 4px; }
table { width: 100%; border-collapse: collapse; margin-bottom: 18px; }
th, td { padding: 10px 12px; border-bottom: 1px solid #e2e8f0; text-align: left; font-size: 14px; }
th { background: #f0fdfa; color: #0f766e; font-size: 12px; text-transform: uppercase; }
tfoot td { font-weight: 800; font-size: 16px; border-top: 2px solid #0f766e; border-bottom: none; }
.num { text-align: right; white-space: nowrap; }
.state { display: inline-block; font-weight: 800; padding: 6px 14px; border-radius: 6px; border: 2px solid; }
.state.ok { color: #15803d; } .state.wait { color: #b45309; } .state.ko { color: #b91c1c; }
.text { font-size: 15px; line-height: 1.7; margin: 10px 0 30px; }
.content { background: #f8fafc; border-left: 4px solid #0f766e; padding: 12px 16px; }
.sign { display: flex; justify-content: space-between; align-items: flex-end; margin-top: 40px; font-size: 14px; }
.stamp { text-align: center; border-top: 1px dashed #94a3b8; padding-top: 8px; min-width: 220px; min-height: 90px; }
.foot { margin-top: 40px; text-align: center; color: #94a3b8; font-size: 11px; }
@media print { body { background: #fff; } .page { margin: 0; padding: 0; max-width: none; } }
`;
