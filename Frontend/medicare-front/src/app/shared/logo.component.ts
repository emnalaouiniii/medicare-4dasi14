import { Component, input } from '@angular/core';

/** Logo MediCare : croix médicale + nom en Fraunces. */
@Component({
  selector: 'app-logo',
  standalone: true,
  template: `
  <div class="logo" [class.big]="big()">
    <span class="logo-mark">
      <svg viewBox="0 0 24 24" [attr.width]="big() ? 24 : 18" [attr.height]="big() ? 24 : 18" fill="currentColor" aria-hidden="true">
        <path d="M9.5 3.5h5v6h6v5h-6v6h-5v-6h-6v-5h6z"/>
      </svg>
    </span>
    MediCare
  </div>`
})
export class LogoComponent {
  big = input(false);
}

/** Tracé de pouls (ECG) : se dessine une seule fois. */
@Component({
  selector: 'app-pulse',
  standalone: true,
  template: `
  <svg [attr.viewBox]="'0 0 ' + w + ' 40'" preserveAspectRatio="none" fill="none" stroke="currentColor" stroke-width="2"
       stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="width:100%;height:100%;display:block">
    <path [attr.d]="d" vector-effect="non-scaling-stroke"/>
  </svg>`,
  host: { style: 'display:block' }
})
export class PulseComponent {
  w = 600;
  /** ligne plate, puis 2 battements */
  d = 'M0 22 H150 l10 -6 l8 6 H210 l8 -18 l12 34 l10 -24 l6 8 H360 l10 -6 l8 6 H420 l8 -18 l12 34 l10 -24 l6 8 H600';
}
