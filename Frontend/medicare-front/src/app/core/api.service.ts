import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Appointment, AppointmentHistory, ImageType, MedicalImage, AppNotification, AuthResponse, Certificate, CertificateRequest, CertificateType,
  Consultation, DoctorQuestionnaire,
  Invoice, MedicalRecord, PatientQuestionnaire, Prescription, Role, Slot, User
} from './models';

/**
 * Tous les appels HTTP passent par la gateway (chemin relatif /api).
 * - En Docker : nginx redirige /api vers api-gateway:5000.
 * - En développement (ng serve) : proxy.conf.json redirige /api vers localhost:5000.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // ---------- user-service : authentification
  signup(body: Record<string, unknown>): Observable<AuthResponse> { return this.http.post<AuthResponse>('/api/auth/signup', body); }
  login(email: string, password: string): Observable<AuthResponse> { return this.http.post<AuthResponse>('/api/auth/login', { email, password }); }
  logout(refreshToken: string): Observable<void> { return this.http.post<void>('/api/auth/logout', { refreshToken }); }
  me(): Observable<User> { return this.http.get<User>('/api/auth/me'); }

  // ---------- user-service : utilisateurs et créneaux
  users(role?: Role, speciality?: string): Observable<User[]> {
    const params: Record<string, string> = {};
    if (role) params['role'] = role;
    if (speciality) params['speciality'] = speciality;
    return this.http.get<User[]>('/api/users', { params });
  }
  user(id: number): Observable<User> { return this.http.get<User>(`/api/users/${id}`); }
  /** Photo de profil : multipart/form-data, champ "file". */
  setPhoto(id: number, file: Blob, name = 'photo.jpg'): Observable<User> {
    const fd = new FormData(); fd.append('file', file, name);
    return this.http.put<User>(`/api/users/${id}/photo`, fd);
  }
  deletePhoto(id: number): Observable<User> { return this.http.delete<User>(`/api/users/${id}/photo`); }
  updateUser(id: number, body: Partial<User>): Observable<User> { return this.http.put<User>(`/api/users/${id}`, body); }
  slots(doctorId: number, onlyFree = false): Observable<Slot[]> {
    return this.http.get<Slot[]>(`/api/users/${doctorId}/availabilities`, { params: { onlyFree } });
  }
  addSlot(doctorId: number, body: { date: string; startTime: string; endTime: string }): Observable<Slot> {
    return this.http.post<Slot>(`/api/users/${doctorId}/availabilities`, body);
  }
  deleteSlot(slotId: number): Observable<void> { return this.http.delete<void>(`/api/availabilities/${slotId}`); }

  // ---------- appointment-service
  book(body: { patientId: number; doctorId: number; availabilityId: number; reason: string }): Observable<Appointment> {
    return this.http.post<Appointment>('/api/appointments', body);
  }
  appointmentsOfPatient(id: number): Observable<Appointment[]> { return this.http.get<Appointment[]>(`/api/appointments/patient/${id}`); }
  appointmentsOfDoctor(id: number): Observable<Appointment[]> { return this.http.get<Appointment[]>(`/api/appointments/doctor/${id}`); }
  appointment(id: number): Observable<Appointment> { return this.http.get<Appointment>(`/api/appointments/${id}`); }
  cancelAppointment(id: number): Observable<Appointment> { return this.http.patch<Appointment>(`/api/appointments/${id}/cancel`, {}); }
  completeAppointment(id: number): Observable<Appointment> { return this.http.patch<Appointment>(`/api/appointments/${id}/complete`, {}); }
  history(id: number): Observable<AppointmentHistory[]> { return this.http.get<AppointmentHistory[]>(`/api/appointments/${id}/history`); }

  // ---------- medical-record-service
  recordOfPatient(patientId: number): Observable<MedicalRecord> { return this.http.get<MedicalRecord>(`/api/medical-records/patient/${patientId}`); }
  createRecord(body: { patientId: number; bloodPressure?: string; antecedents: string[]; allergies: string[] }): Observable<MedicalRecord> {
    return this.http.post<MedicalRecord>('/api/medical-records', body);
  }
  updateRecord(id: string, body: { bloodPressure?: string; antecedents: string[]; allergies: string[] }): Observable<MedicalRecord> {
    return this.http.put<MedicalRecord>(`/api/medical-records/${id}`, body);
  }
  // imagerie (scanner, IRM...) : fichiers dans GridFS
  images(recordId: string): Observable<MedicalImage[]> { return this.http.get<MedicalImage[]>(`/api/medical-records/${recordId}/images`); }
  uploadImage(recordId: string, b: { file: File; type: ImageType; title: string; doctorId: number; description?: string; takenAt?: string }): Observable<MedicalImage> {
    const fd = new FormData();
    fd.append('file', b.file, b.file.name);
    fd.append('type', b.type); fd.append('title', b.title); fd.append('doctorId', String(b.doctorId));
    if (b.description) fd.append('description', b.description);
    if (b.takenAt) fd.append('takenAt', b.takenAt);
    return this.http.post<MedicalImage>(`/api/medical-records/${recordId}/images`, fd);
  }
  deleteImage(recordId: string, imageId: string): Observable<void> { return this.http.delete<void>(`/api/medical-records/${recordId}/images/${imageId}`); }
  imageUrl(recordId: string, imageId: string): string { return `/api/medical-records/${recordId}/images/${imageId}/file`; }
  consultations(recordId: string): Observable<Consultation[]> { return this.http.get<Consultation[]>(`/api/medical-records/${recordId}/consultations`); }
  addConsultation(recordId: string, body: Partial<Consultation>): Observable<Consultation> {
    return this.http.post<Consultation>(`/api/medical-records/${recordId}/consultations`, body);
  }

  // ---------- prescription-service
  prescriptionsOfPatient(id: number): Observable<Prescription[]> { return this.http.get<Prescription[]>(`/api/prescriptions/patient/${id}`); }
  prescriptions(): Observable<Prescription[]> { return this.http.get<Prescription[]>('/api/prescriptions'); }
  createPrescription(body: Partial<Prescription>): Observable<Prescription> { return this.http.post<Prescription>('/api/prescriptions', body); }

  // ---------- billing-service
  invoicesOfPatient(id: number): Observable<Invoice[]> { return this.http.get<Invoice[]>(`/api/invoices/patient/${id}`); }
  invoices(): Observable<Invoice[]> { return this.http.get<Invoice[]>('/api/invoices'); }
  invoicesOfDoctor(id: number): Observable<Invoice[]> { return this.http.get<Invoice[]>(`/api/invoices/doctor/${id}`); }
  createInvoice(body: { patientId: number; doctorId: number; appointmentId: number; amount?: number }): Observable<Invoice> {
    return this.http.post<Invoice>('/api/invoices', body);
  }
  payInvoice(id: number, method: 'CARD' | 'CASH'): Observable<Invoice> { return this.http.post<Invoice>(`/api/invoices/${id}/pay`, { method }); }

  // ---------- notification-service
  notifications(recipientId: number): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>('/api/notifications', { params: { recipientId } });
  }
  unreadCount(recipientId: number): Observable<{ unread: number }> {
    return this.http.get<{ unread: number }>(`/api/notifications/recipient/${recipientId}/unread-count`);
  }
  notify(body: { recipientId: string; recipientEmail?: string; type: string; channel: string; subject: string; message: string }): Observable<AppNotification> {
    return this.http.post<AppNotification>('/api/notifications', body);
  }
  markRead(id: string): Observable<AppNotification> { return this.http.patch<AppNotification>(`/api/notifications/${id}/read`, {}); }

  // ---------- form-service
  patientForms(params: { patientId?: number; doctorId?: number }): Observable<PatientQuestionnaire[]> {
    return this.http.get<PatientQuestionnaire[]>('/api/forms/patient', { params: clean(params) });
  }
  createPatientForm(body: PatientQuestionnaire): Observable<PatientQuestionnaire> { return this.http.post<PatientQuestionnaire>('/api/forms/patient', body); }
  doctorForms(params: { patientId?: number; doctorId?: number }): Observable<DoctorQuestionnaire[]> {
    return this.http.get<DoctorQuestionnaire[]>('/api/forms/doctor', { params: clean(params) });
  }
  createDoctorForm(body: DoctorQuestionnaire): Observable<DoctorQuestionnaire> { return this.http.post<DoctorQuestionnaire>('/api/forms/doctor', body); }

  // ---------- certificate-service
  certificateRequests(params: { patientId?: number; doctorId?: number; status?: string }): Observable<CertificateRequest[]> {
    return this.http.get<CertificateRequest[]>('/api/certificates/requests', { params: clean(params) });
  }
  requestCertificate(body: { patientId: number; doctorId: number; appointmentId?: number | null; type: CertificateType; reason: string }): Observable<CertificateRequest> {
    return this.http.post<CertificateRequest>('/api/certificates/requests', body);
  }
  issueCertificate(requestId: number, body: { content: string; restDays?: number | null; startDate?: string | null }): Observable<Certificate> {
    return this.http.post<Certificate>(`/api/certificates/requests/${requestId}/issue`, body);
  }
  rejectCertificate(requestId: number, comment: string): Observable<CertificateRequest> {
    return this.http.patch<CertificateRequest>(`/api/certificates/requests/${requestId}/reject`, { comment });
  }
  deleteCertificateRequest(requestId: number): Observable<void> { return this.http.delete<void>(`/api/certificates/requests/${requestId}`); }
  certificates(params: { patientId?: number; doctorId?: number }): Observable<Certificate[]> {
    return this.http.get<Certificate[]>('/api/certificates', { params: clean(params) });
  }
}

function clean(p: Record<string, number | string | undefined>): Record<string, number | string> {
  const out: Record<string, number | string> = {};
  Object.entries(p).forEach(([k, v]) => { if (v != null) out[k] = v; });
  return out;
}
