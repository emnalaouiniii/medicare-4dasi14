import { HttpClient } from '@angular/common/http';
import { AsyncPipe } from '@angular/common';
import { SecureMediaPipe } from './secure-media.pipe';
import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { ImageType, MedicalImage, MedicalRecord } from '../core/models';
import { NamesService } from '../core/names.service';
import { ToastService } from '../core/toast.service';
import { day, today } from '../core/format';
import { IconComponent } from './icon.component';

export const IMAGE_TYPE_LABEL: Record<ImageType, string> = {
  SCANNER: 'Scanner', IRM: 'IRM', RADIOGRAPHIE: 'Radiographie', ECHOGRAPHIE: 'Échographie', AUTRE: 'Autre'
};

/**
 * Imagerie médicale (medical-record-service, fichiers dans GridFS).
 * - médecin (canEdit) : ajoute un résultat (image ou PDF), supprime ;
 * - patient : consulte et agrandit ses images.
 */
@Component({
  selector: 'app-imaging',
  standalone: true,
  imports: [SecureMediaPipe, AsyncPipe, FormsModule, IconComponent],
  template: `
  @if (canEdit()) {
    @if (!open()) {
      <button type="button" class="btn small" (click)="open.set(true)"><app-icon name="upload" [size]="16" />Ajouter un résultat (scanner, IRM…)</button>
    } @else {
      <form class="inline-form imaging-form" (ngSubmit)="send()">
        <input type="file" accept="image/jpeg,image/png,image/webp,application/pdf" (change)="pick($event)" hidden #f>
        <div class="drop" [class.has]="file()" role="button" tabindex="0" (click)="f.click()" (keydown.enter)="f.click()"
             (dragover)="$event.preventDefault()" (drop)="drop($event)">
          @if (preview(); as p) { <img [src]="p" alt="Aperçu"> }
          @else if (file()) { <app-icon name="pdf" [size]="28" /> }
          @else { <app-icon name="image" [size]="28" /> }
          <span>{{ file()?.name || 'Glissez le fichier ici ou cliquez pour le choisir' }}</span>
          <small class="muted">JPEG, PNG, WebP ou PDF, 10 Mo max</small>
        </div>
        <div class="grid2">
          <label>Type d'examen
            <select name="type" [(ngModel)]="form.type">
              @for (t of types; track t) { <option [value]="t">{{ typeLabel[t] }}</option> }
            </select>
          </label>
          <label>Date de l'examen<input name="takenAt" type="date" [(ngModel)]="form.takenAt"></label>
        </div>
        <label>Titre *<input name="title" [(ngModel)]="form.title" required placeholder="Ex. IRM du genou droit"></label>
        <label>Compte rendu<textarea name="desc" rows="2" [(ngModel)]="form.description" placeholder="Ce que montre l'examen (optionnel)"></textarea></label>
        <div class="row-end">
          <button type="button" class="btn ghost small" (click)="reset()">Annuler</button>
          <button class="btn primary small" [disabled]="sending() || !file() || !form.title.trim()">{{ sending() ? 'Envoi…' : 'Ajouter au dossier' }}</button>
        </div>
      </form>
    }
  }

  <div class="gallery">
    @for (img of images(); track img.id) {
      <figure class="shot">
        <button type="button" class="thumb" (click)="show(img)" [attr.aria-label]="'Ouvrir ' + img.title">
          @if (isImage(img)) { <img [attr.src]="url(img) | secureMedia | async" [alt]="img.title" loading="lazy"> }
          @else { <span class="pdf"><app-icon name="pdf" [size]="34" />PDF</span> }
          <span class="badge-type">{{ typeLabel[img.type] }}</span>
        </button>
        <figcaption>
          <strong>{{ img.title }}</strong>
          <small class="muted">{{ d(img.takenAt || img.uploadedAt) }}, {{ names.name(img.doctorId) }}</small>
          @if (canEdit()) {
            <button type="button" class="icon-btn" (click)="remove(img)" [attr.aria-label]="'Supprimer ' + img.title"><app-icon name="trash" [size]="16" /></button>
          }
        </figcaption>
      </figure>
    } @empty {
      <p class="empty small">Aucun résultat d'imagerie{{ canEdit() ? '' : ' pour le moment' }}.</p>
    }
  </div>

  @if (viewing(); as v) {
    <div class="viewer" (click)="viewing.set(null)" role="dialog" aria-modal="true" [attr.aria-label]="v.title">
      <div class="viewer-box" (click)="$event.stopPropagation()">
        <header>
          <div><strong>{{ typeLabel[v.type] }} — {{ v.title }}</strong><small class="muted">{{ d(v.takenAt || v.uploadedAt) }}, {{ names.name(v.doctorId) }}</small></div>
          <a class="btn small" [attr.href]="url(v) | secureMedia | async" target="_blank" rel="noopener">Ouvrir en grand</a>
          <button type="button" class="icon-btn" (click)="viewing.set(null)" aria-label="Fermer"><app-icon name="close" [size]="20" /></button>
        </header>
        <img [attr.src]="url(v) | secureMedia | async" [alt]="v.title">
        @if (v.description) { <p>{{ v.description }}</p> }
      </div>
    </div>
  }`
})
export class ImagingComponent {
  private api = inject(ApiService);
  private http = inject(HttpClient);
  private toast = inject(ToastService);
  names = inject(NamesService);

  /** dossier du patient (null = pas encore de dossier) */
  record = input<MedicalRecord | null>(null);
  patientId = input.required<number>();
  /** médecin connecté : peut ajouter / supprimer */
  doctorId = input<number | null>(null);
  /** émis quand le dossier a dû être créé pour la première image */
  recordCreated = output<MedicalRecord>();

  canEdit = computed(() => this.doctorId() != null);
  images = signal<MedicalImage[]>([]);
  open = signal(false);
  sending = signal(false);
  file = signal<File | null>(null);
  preview = signal<string | null>(null);
  viewing = signal<MedicalImage | null>(null);
  types: ImageType[] = ['SCANNER', 'IRM', 'RADIOGRAPHIE', 'ECHOGRAPHIE', 'AUTRE'];
  typeLabel = IMAGE_TYPE_LABEL;
  d = day;
  form = { type: 'SCANNER' as ImageType, title: '', description: '', takenAt: today() };

  constructor() {
    effect(() => {
      const r = this.record();
      if (r) {
        this.api.images(r.id).subscribe({ next: l => { this.images.set(l); this.names.ensure(l.map(i => i.doctorId)); }, error: () => {} });
      } else {
        this.images.set([]);
      }
    }, { allowSignalWrites: true });
  }

  url(img: MedicalImage): string { return this.api.imageUrl(this.recordId(img), img.id); }
  isImage(img: MedicalImage): boolean { return img.contentType.startsWith('image/'); }

  show(img: MedicalImage): void {
    if (this.isImage(img)) this.viewing.set(img);
    else {
      const tab = window.open('about:blank', '_blank');
      if (!tab) return;
      tab.opener = null;
      this.http.get(this.url(img), { responseType: 'blob' }).subscribe({
        next: blob => {
          if (blob.type !== 'application/pdf') { tab.close(); return; }
          const url = URL.createObjectURL(blob);
          tab.location.replace(url);
          setTimeout(() => URL.revokeObjectURL(url), 60000);
        },
        error: e => { tab.close(); this.toast.error(e); }
      });
    }
  }

  pick(e: Event): void {
    const input = e.target as HTMLInputElement;
    this.setFile(input.files?.[0] ?? null);
    input.value = '';
  }

  drop(e: DragEvent): void {
    e.preventDefault();
    this.setFile(e.dataTransfer?.files?.[0] ?? null);
  }

  private setFile(f: File | null): void {
    if (this.preview()) URL.revokeObjectURL(this.preview()!);
    this.preview.set(null);
    if (f && !/^(image\/(jpeg|png|webp)|application\/pdf)$/.test(f.type)) {
      this.toast.error(null, 'Format accepté : JPEG, PNG, WebP ou PDF (exportez les fichiers DICOM en image)');
      this.file.set(null);
      return;
    }
    if (f && f.size > 10 * 1024 * 1024) { this.toast.error(null, 'Le fichier doit faire 10 Mo maximum'); this.file.set(null); return; }
    this.file.set(f);
    if (f && f.type.startsWith('image/')) this.preview.set(URL.createObjectURL(f));
    if (f && !this.form.title) this.form.title = f.name.replace(/\.[^.]+$/, '');
  }

  send(): void {
    const f = this.file();
    if (!f) return;
    this.sending.set(true);
    const upload = (recordId: string) => this.api.uploadImage(recordId, {
      file: f, type: this.form.type, title: this.form.title.trim(), doctorId: this.doctorId()!,
      description: this.form.description.trim(), takenAt: this.form.takenAt
    }).subscribe({
      next: img => {
        this.images.update(l => [img, ...l]);
        this.names.ensure([img.doctorId]);
        this.toast.ok(`${IMAGE_TYPE_LABEL[img.type]} ajouté au dossier`);
        this.reset();
      },
      error: e => { this.toast.error(e); this.sending.set(false); }
    });
    const r = this.record();
    if (r) { upload(r.id); return; }
    // pas encore de dossier : on le crée d'abord
    this.api.createRecord({ patientId: this.patientId(), antecedents: [], allergies: [] }).subscribe({
      next: created => { this.recordCreated.emit(created); this.createdId = created.id; upload(created.id); },
      error: e => { this.toast.error(e); this.sending.set(false); }
    });
  }

  remove(img: MedicalImage): void {
    this.api.deleteImage(this.recordId(img), img.id).subscribe({
      next: () => { this.images.update(l => l.filter(i => i.id !== img.id)); this.toast.ok('Résultat supprimé'); },
      error: e => this.toast.error(e)
    });
  }

  reset(): void {
    this.setFile(null);
    this.form = { type: 'SCANNER', title: '', description: '', takenAt: today() };
    this.open.set(false);
    this.sending.set(false);
  }

  private createdId: string | null = null;
  private recordId(_: MedicalImage): string { return this.record()?.id ?? this.createdId!; }
}
