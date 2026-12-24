# MediCare – Backend (microservices Spring Boot + Keycloak + Docker)

| Service | Port | Base | Rôle |
|---|---|---|---|
| eureka-server | 8761 | – | annuaire des services |
| api-gateway | 5000 | – | point d'entrée unique + Swagger centralisé |
| user-service | 8081 | MySQL `medicare_user_db` | inscription / login / logout (Keycloak), patients, médecins, créneaux |
| appointment-service | 8083 | MySQL `medicare_appointment_db` | rendez-vous + historique |
| medical-record-service | 8084 | MongoDB `medicare_record_db` | dossiers médicaux + consultations |
| prescription-service | 8085 | PostgreSQL `medicare_prescription_db` | ordonnances + médicaments |
| billing-service | 8086 | PostgreSQL `medicare_billing_db` | factures + paiements |
| notification-service | 8087 | MongoDB `medicare_notification_db` | notifications + modèles |
| form-service | 8088 | MySQL `medicare_form_db` | questionnaire patient + questionnaire médecin |
| certificate-service | 8089 | MySQL `medicare_certificate_db` | demandes de certificat (patient) + certificats délivrés (médecin) |
| keycloak | 8180 | – | comptes, mots de passe, rôles, tokens JWT (realm `medicare`) |
| frontend | 4200 | – | Angular servi par nginx, `/api` → gateway 5000 |

Chaque microservice a 2 entités (ou 2 documents MongoDB).
Le front permet d'**imprimer** les factures (patient et médecin) et les certificats.

## Lancer avec Docker (recommandé)

Prérequis : Docker Desktop. Pas besoin de Java ni de Maven sur le PC : chaque
`Dockerfile` compile le service avec Maven **dans l'image** (build multi-étapes).

```
scripts\docker-demarrer.bat        # docker compose build (11 images) puis docker compose up -d
scripts\test-docker.bat            # test complet via la gateway (résultat : test-docker.log)
scripts\docker-partager.bat        # docker tag + docker push vers Docker Hub
scripts\docker-arreter.bat         # docker compose down
```

- Front : http://localhost:4200
- Swagger : http://localhost:5000/swagger-ui.html
- Eureka : http://localhost:8761
- Keycloak : http://localhost:8180 (admin / admin)

## Authentification (Keycloak)

- `POST /api/auth/signup` : user-service crée le compte dans Keycloak (mot de passe + rôle PATIENT/DOCTOR) **et** le profil dans MySQL (`keycloak_id`).
- `POST /api/auth/login` : Keycloak vérifie email + mot de passe → `token` (JWT), `refreshToken`, profil.
- `POST /api/auth/logout` `{ "refreshToken": "..." }` : ferme la session Keycloak (204).
- `GET /api/auth/me` (`Authorization: Bearer <token>`) : profil de l'utilisateur connecté.

Le realm est importé au démarrage depuis `docker/keycloak/medicare-realm.json`
(realm `medicare`, rôles `PATIENT`/`DOCTOR`, clients `medicare-app` et `user-service`).
Le front garde la session dans le localStorage (`medicare.token`, `medicare.refreshToken`, `medicare.user`).

## Lancer sans Docker (IntelliJ)

1. `docker compose up -d keycloak` (Keycloak sur 8180)
2. XAMPP MySQL (3306) + `scripts\start-databases.bat` (PostgreSQL, MongoDB)
3. Configuration IntelliJ « MediCare - Tout lancer » (Eureka, gateway, puis les 8 services)
