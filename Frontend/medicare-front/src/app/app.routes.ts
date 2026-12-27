import { Routes } from '@angular/router';
import { guestGuard, roleGuard } from './core/auth.guard';
import { LoginComponent } from './pages/login.component';
import { SignupComponent } from './pages/signup.component';
import { ShellComponent } from './pages/shell.component';
import { FindDoctorComponent } from './patient/find-doctor.component';
import { MyAppointmentsComponent } from './patient/my-appointments.component';
import { MyRecordComponent } from './patient/my-record.component';
import { PrescriptionsComponent } from './patient/my-prescriptions.component';
import { InvoicesComponent } from './patient/my-invoices.component';
import { MyNotificationsComponent } from './patient/my-notifications.component';
import { CertificatesComponent } from './patient/certificates.component';
import { PatientDashboardComponent } from './patient/patient-dashboard.component';
import { DoctorDashboardComponent } from './doctor/doctor-dashboard.component';
import { ProfileComponent } from './pages/profile.component';
import { AgendaComponent } from './doctor/agenda.component';
import { ConsultationComponent } from './doctor/consultation.component';
import { QuestionnairesComponent } from './doctor/questionnaires.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent, canActivate: [guestGuard], title: 'Connexion · MediCare' },
  { path: 'signup', component: SignupComponent, canActivate: [guestGuard], title: 'Inscription · MediCare' },
  {
    path: 'patient', component: ShellComponent, canActivate: [roleGuard('PATIENT')],
    children: [
      { path: '', component: PatientDashboardComponent, title: 'Accueil · MediCare' },
      { path: 'prendre-rdv', component: FindDoctorComponent, title: 'Prendre RDV · MediCare' },
      { path: 'rendez-vous', component: MyAppointmentsComponent, title: 'Mes rendez-vous · MediCare' },
      { path: 'dossier', component: MyRecordComponent, title: 'Mon dossier · MediCare' },
      { path: 'ordonnances', component: PrescriptionsComponent, title: 'Ordonnances · MediCare' },
      { path: 'factures', component: InvoicesComponent, title: 'Factures · MediCare' },
      { path: 'certificats', component: CertificatesComponent, title: 'Certificats · MediCare' },
      { path: 'notifications', component: MyNotificationsComponent, title: 'Notifications · MediCare' },
      { path: 'profil', component: ProfileComponent, title: 'Mon profil · MediCare' }
    ]
  },
  {
    path: 'medecin', component: ShellComponent, canActivate: [roleGuard('DOCTOR')],
    children: [
      { path: '', component: DoctorDashboardComponent, title: 'Accueil · MediCare' },
      { path: 'agenda', component: AgendaComponent, title: 'Agenda · MediCare' },
      { path: 'consultation/:id', component: ConsultationComponent, title: 'Consultation · MediCare' },
      { path: 'questionnaires', component: QuestionnairesComponent, title: 'Questionnaires · MediCare' },
      { path: 'ordonnances', component: PrescriptionsComponent, title: 'Ordonnances · MediCare' },
      { path: 'factures', component: InvoicesComponent, title: 'Factures · MediCare' },
      { path: 'certificats', component: CertificatesComponent, title: 'Certificats · MediCare' },
      { path: 'profil', component: ProfileComponent, title: 'Mon profil · MediCare' }
    ]
  },
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: '**', redirectTo: 'login' }
];
