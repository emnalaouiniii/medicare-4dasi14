/** Morceaux de date pour la carte de rendez-vous (jour, mois, jour de semaine, heure). */
export function dateParts(iso: string) {
  const d = new Date(iso);
  return {
    num: d.toLocaleDateString('fr-FR', { day: '2-digit' }),
    mon: d.toLocaleDateString('fr-FR', { month: 'long' }),
    wday: d.toLocaleDateString('fr-FR', { weekday: 'long' }),
    hour: d.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }),
    year: d.getFullYear()
  };
}

/** "dans 3 jours", "aujourd'hui", "demain". */
export function fromNow(iso: string): string {
  const start = (x: Date) => new Date(x.getFullYear(), x.getMonth(), x.getDate()).getTime();
  const days = Math.round((start(new Date(iso)) - start(new Date())) / 86400000);
  if (days === 0) return "aujourd'hui";
  if (days === 1) return 'demain';
  if (days > 1) return `dans ${days} jours`;
  return `il y a ${-days} jour${days < -1 ? 's' : ''}`;
}

export function greeting(): string {
  const h = new Date().getHours();
  return h < 18 ? 'Bonjour' : 'Bonsoir';
}

export const longToday = () => new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
