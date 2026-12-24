# MediCare – Front Angular

Angular 18 (composants standalone). Toutes les requêtes passent par la gateway (`/api/...`).

## Lancer
- **Avec Docker** : `scripts\docker-demarrer.bat` puis http://localhost:4200
- **En développement** : `npm install` puis `npm start` (ng serve sur http://localhost:4200,
  `proxy.conf.json` redirige `/api` vers la gateway `localhost:5000`).

## Pages
| Rôle | Page | Microservices appelés |
|---|---|---|
| Tous | Connexion / Inscription / Déconnexion | user-service (`/api/auth/login`, `/api/auth/signup`, `/api/auth/logout`) → Keycloak (JWT) |
| Patient | Prendre RDV | user-service (médecins, créneaux), appointment-service, notification-service |
| Patient | Mes rendez-vous | appointment-service (annuler, historique), form-service (questionnaire patient, compte rendu) |
| Patient | Mon dossier | medical-record-service (dossier + consultations) |
| Patient | Ordonnances / Factures | prescription-service / billing-service (paiement) |
| Patient | Notifications | notification-service |
| Médecin | Agenda | user-service (créneaux), appointment-service, form-service |
| Médecin | Consultation | form-service, medical-record-service, prescription-service, billing-service, appointment-service, notification-service |
| Médecin | Questionnaires / Ordonnances / Factures | form-service / prescription-service / billing-service |

## Structure
```
src/app/core      api.service (appels HTTP), auth.service (session dans le localStorage : medicare.token, medicare.refreshToken, medicare.user), auth.interceptor (en-tête Bearer), auth.guard (rôles)
src/app/pages     login, signup, shell (menu)
src/app/patient   pages du patient
src/app/doctor    pages du médecin
```

## Session (Keycloak)

- Inscription : le compte est créé dans Keycloak **et** dans MySQL par user-service (le front n'appelle jamais Keycloak directement).
- Connexion (email + mot de passe) : le token JWT Keycloak est enregistré dans le localStorage
  (F12 > Application > Local Storage > http://localhost:4200).
- Déconnexion : `POST /api/auth/logout` (session Keycloak fermée) puis le localStorage est vidé.
- Tous les appels passent par `/api` → API Gateway **5000** (nginx en Docker, `proxy.conf.json` avec `npm start`).
