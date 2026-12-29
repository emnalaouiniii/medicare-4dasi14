/** Modèles TypeScript : mêmes champs que les DTO Java des microservices. */

export type Role = 'PATIENT' | 'DOCTOR';

export interface User {
  id: number;
  keycloakId?: string;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  role: Role;
  birthDate?: string;
  gender?: 'MALE' | 'FEMALE';
  bloodType?: string;
  speciality?: string;
  consultationFee?: number;
  /** URL de la photo de profil (user-service), absente si pas de photo */
  photoUrl?: string | null;
}

export interface AuthResponse {
  token: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  user: User;
}

export interface Slot {
  id: number;
  doctorId: number;
  date: string;
  startTime: string;
  endTime: string;
  status: 'FREE' | 'BOOKED';
}

export type AppointmentStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED';

export interface Appointment {
  notificationQueued?: boolean;
  id: number;
  patientId: number;
  doctorId: number;
  availabilityId: number;
  dateTime: string;
  reason?: string;
  status: AppointmentStatus;
}

export interface AppointmentHistory {
  id: number;
  oldStatus?: AppointmentStatus;
  newStatus: AppointmentStatus;
  comment?: string;
  changedAt: string;
}

export interface MedicalRecord {
  id: string;
  patientId: number;
  bloodPressure?: string;
  antecedents: string[];
  allergies: string[];
  images?: MedicalImage[];
}

export type ImageType = 'SCANNER' | 'IRM' | 'RADIOGRAPHIE' | 'ECHOGRAPHIE' | 'AUTRE';

/** Résultat d'imagerie (fichier dans MongoDB GridFS). */
export interface MedicalImage {
  id: string;
  fileId: string;
  type: ImageType;
  title: string;
  description?: string;
  fileName?: string;
  contentType: string;
  size: number;
  doctorId: number;
  takenAt?: string;
  uploadedAt: string;
}

export interface Consultation {
  id: string;
  recordId: string;
  doctorId: number;
  appointmentId?: number;
  date: string;
  diagnosis: string;
  notes?: string;
}

export interface PrescriptionItem {
  id?: number;
  medicationName: string;
  dosage: string;
  duration: string;
}

export interface Prescription {
  id: number;
  patientId: number;
  doctorId: number;
  appointmentId?: number;
  issueDate: string;
  status: 'ISSUED' | 'DISPENSED';
  notes?: string;
  items: PrescriptionItem[];
}

export interface Invoice {
  notificationQueued?: boolean;
  id: number;
  patientId: number;
  doctorId: number;
  appointmentId: number;
  amount: number;
  issueDate: string;
  status: 'UNPAID' | 'PAID' | 'CANCELLED';
  payment?: { method: 'CARD' | 'CASH'; amount: number; paidAt: string };
}

export interface AppNotification {
  id: string;
  recipientId: string;
  type: string;
  channel: string;
  subject: string;
  message: string;
  sentAt: string;
  read: boolean;
}

export interface PatientQuestionnaire {
  id?: number;
  patientId: number;
  doctorId: number;
  appointmentId?: number;
  symptoms: string;
  symptomDuration?: string;
  painLevel?: number;
  currentTreatments?: string;
  allergies?: string;
  comments?: string;
  submittedAt?: string;
}

export interface DoctorQuestionnaire {
  id?: number;
  doctorId: number;
  patientId: number;
  appointmentId?: number;
  examination?: string;
  diagnosis: string;
  treatmentPlan?: string;
  recommendations?: string;
  followUpRequired: boolean;
  followUpDate?: string | null;
  createdAt?: string;
}

// ---------- certificate-service
export type CertificateType = 'MEDICAL' | 'ARRET_TRAVAIL' | 'APTITUDE_SPORT' | 'PRESENCE';

export interface CertificateRequest {
  id: number;
  patientId: number;
  doctorId: number;
  appointmentId?: number;
  type: CertificateType;
  reason: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  doctorComment?: string;
  requestedAt: string;
  processedAt?: string;
}

export interface Certificate {
  notificationQueued?: boolean;
  id: number;
  number: string;
  requestId: number;
  patientId: number;
  doctorId: number;
  type: CertificateType;
  content: string;
  restDays?: number;
  startDate?: string;
  endDate?: string;
  issuedAt: string;
}
