/** Petites fonctions d'affichage (dates en français). */
export function day(d?: string): string {
  if (!d) return '';
  return new Date(d.length === 10 ? d + 'T00:00:00' : d).toLocaleDateString('fr-FR', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' });
}
export function time(t?: string): string { return t ? t.slice(0, 5) : ''; }
export function dateTime(d?: string): string {
  if (!d) return '';
  const x = new Date(d);
  return `${x.toLocaleDateString('fr-FR', { day: '2-digit', month: 'short', year: 'numeric' })} à ${x.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })}`;
}
export const STATUS_LABEL: Record<string, string> = {
  PENDING: 'En attente', CONFIRMED: 'Confirmé', CANCELLED: 'Annulé', COMPLETED: 'Terminé',
  ISSUED: 'Délivrable', DISPENSED: 'Délivrée', UNPAID: 'À payer', PAID: 'Payée', FREE: 'Libre', BOOKED: 'Réservé',
  APPROVED: 'Délivré', REJECTED: 'Refusé'
};
export const CERT_TYPE_LABEL: Record<string, string> = {
  MEDICAL: 'Certificat médical', ARRET_TRAVAIL: 'Arrêt de travail', APTITUDE_SPORT: 'Aptitude au sport', PRESENCE: 'Attestation de présence'
};
export function today(): string { return new Date().toISOString().slice(0, 10); }
