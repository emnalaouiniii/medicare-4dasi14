# MediCare – Plateforme distribuée de gestion de clinique

**Projet AWD (Architecture Web Distribuée)** · Classe **4DAS-I14** · Groupe **gX**

MediCare est une plateforme web basée sur une architecture microservices qui digitalise le parcours patient dans une clinique : prise de rendez-vous, gestion du planning des médecins, dossier médical, ordonnances, facturation et notifications.

---

## Démarrage AWD pour le groupe (Windows)

Installer Git et Docker Desktop en mode conteneurs Linux avec Docker Compose v2.24.4 ou supérieur. Démarrer Docker Desktop. Sur un poste neuf, cloner le dépôt puis ouvrir le dossier obtenu. Sur un poste qui possède déjà le projet, sauvegarder les modifications locales puis exécuter sur main :

```bat
git pull --ff-only origin main
docker compose up -d --build
```

On peut aussi double-cliquer sur **Lancer-Docker.cmd** à la racine. Le chemin du dépôt est libre. Fermer la version Windows de MediCare si elle occupe les mêmes ports. Le premier lancement télécharge les images et dépendances. Aucun lancement séparé de XAMPP, Java ou Node n’est nécessaire.

Le seul fichier est `docker-compose.yml` à la racine. La commande `docker compose up -d --build` lance les 24 conteneurs. Le démarrage se poursuit en arrière-plan. Contrôler avec `docker compose ps -a` puis vérifier les 17 instances UP dans Eureka. Pour arrêter sans supprimer les volumes, utiliser `docker compose down`.

- [Application](http://localhost:4200/) · [Eureka](http://localhost:8761/) · [Swagger des 8 services](http://localhost:5000/swagger-ui.html)
- [Keycloak](http://localhost:8180/) · [RabbitMQ](http://localhost:15672/) · [Démo de réservation](Documentation/RabbitMQ.md)
- Ports des services : 8081 et 8083 à 8089, puis 8091 et 8093 à 8099 pour les secondes instances.
- RabbitMQ local utilise `demo` et par défaut `medicare-local-demo` pour la démonstration. Pour réutiliser un volume RabbitMQ existant, conserver son ancien mot de passe dans un fichier `.env` à la racine avec `AWD_RABBIT_PASSWORD=valeur`. Ne pas publier ce fichier. Sur une installation neuve, aucun fichier supplémentaire à créer.
- Depuis CMD, utiliser `Lancer-Docker.cmd check` pour valider la configuration, `Lancer-Docker.cmd verify` pour vérifier le démarrage et `Lancer-Docker.cmd stop` pour arrêter sans supprimer les volumes.

Chaque PC dispose de ses propres bases. Git ne transfère ni les comptes créés localement ni les données des patients.

## Problématique

Dans beaucoup de cliniques, la prise de rendez-vous se fait par téléphone, les dossiers médicaux sont dispersés (papier, fichiers locaux) et la facturation est manuelle. Cela entraîne des pertes de temps, des erreurs et un manque de suivi pour le patient.

MediCare centralise ces processus dans une plateforme unique, scalable et sécurisée, où chaque domaine métier est géré par un microservice indépendant.

## Acteurs

| Acteur | Rôle |
|---|---|
| Patient | Prend rendez-vous, consulte son dossier, ses ordonnances et ses factures |
| Médecin | Gère son planning, consulte/complète les dossiers, rédige les ordonnances |
| Pharmacien | Consulte et délivre les ordonnances |
| Administrateur | Gère les utilisateurs, les médecins, les spécialités et la facturation |

## Architecture

```
Frontend (Angular)
       │
   API Gateway (Spring Cloud Gateway) ── Keycloak (JWT, rôles)
       │                              └─ Eureka + Config Server
       │
 ┌─────┴──────────────────────────────────────────────┐
 │ Patient │ Doctor │ Appointment │ MedicalRecord │ Prescription │ Billing │
 └─────┬──────────────────────────────────────────────┘
       │ confirmation de rendez-vous (Appointment)
     RabbitMQ ──► Notification (microservice commun)
```

Le diagramme complet se trouve dans [`Documentation/Diagrams`](Documentation/Diagrams).

## Microservices

| Microservice | Responsabilité | Base de données | Responsable |
|---|---|---|---|
| `patient-service` | Profils et informations des patients | MySQL | Emna Laouini |
| `doctor-service` | Médecins, spécialités, disponibilités / planning | MySQL | Dhouha Belhaj |
| `appointment-service` | Prise, modification et annulation des rendez-vous | MySQL | Eslem Zen |
| `medical-record-service` | Dossier médical : consultations, antécédents, documents | MongoDB | Sarra Akremi |
| `prescription-service` | Ordonnances et médicaments | PostgreSQL | Hiba Dogui |
| `billing-service` | Factures et paiements | PostgreSQL | Maram Ghazel |
| `notification-service` (commun) | Emails / notifications déclenchés par événements | MongoDB | Toute l'équipe |

### Services d'infrastructure (toute l'équipe)

| Service | Rôle |
|---|---|
| `api-gateway` | Point d'entrée unique, routage, validation du JWT |
| `eureka-server` | Découverte des services |
| `config-server` | Configuration centralisée |
| Keycloak | Authentification, autorisation (rôles PATIENT, DOCTOR, PHARMACIST, ADMIN) |

## Communications

**Synchrones (REST / OpenFeign)**
- `appointment-service` → `doctor-service` : vérifier la disponibilité d'un médecin
- `appointment-service` → `patient-service` : vérifier l'existence du patient
- `prescription-service` → `patient-service` : vérifier le patient

**Communication asynchrone avec RabbitMQ**

En mode Docker, le flux de confirmation suit ce parcours.

| Producteur | Exchange | Clé de routage | File | Consommateur |
|---|---|---|---|---|
| appointment-service | medicare.events | appointment.confirmed.v1 | notifications.appointment.confirmed.v1 | notification-service |

Appointment enregistre un événement avec le rendez-vous dans la même transaction.
BookingPublisher le publie en arrière-plan avec RabbitTemplate. BookingListener
utilise `@RabbitListener` pour créer une notification dans MongoDB. Les deux
instances de Notification en mode AWD se partagent la même file.

Ce flux concerne uniquement la création de rendez-vous. Lorsque la messagerie
est désactivée, le front conserve son appel REST de notification.

Voir [la démonstration RabbitMQ](Documentation/RabbitMQ.md).

## Technologies

- **Backend** : Java 17, Spring Boot 3, Spring Cloud (Gateway, Eureka, Config, OpenFeign)
- **Sécurité** : Keycloak, OAuth2 / JWT
- **Messaging** : RabbitMQ (Spring AMQP)
- **Bases de données** : MySQL, PostgreSQL, MongoDB
- **Frontend** : Angular
- **DevOps** : Docker, Docker Compose, Git / GitHub
- **Gestion de projet** : Jira (ou Trello)

## Structure du dépôt

```
medicare-4dasi14-gX/
├── Backend/
│   ├── api-gateway/
│   ├── eureka-server/
│   ├── config-server/
│   ├── patient-service/
│   ├── doctor-service/
│   ├── appointment-service/
│   ├── medical-record-service/
│   ├── prescription-service/
│   ├── billing-service/
│   └── notification-service/
├── Frontend/
├── Documentation/
│   ├── Presentation/
│   ├── Diagrams/
│   └── Dossier-technique/
└── README.md
```

## Organisation Git

- `main` : version stable (présentations, validations)
- `develop` : intégration
- `feature/<service>-<fonctionnalité>` : une branche par fonctionnalité (ex. `feature/appointment-booking`)
- Merge vers `develop` via Pull Request, relue par au moins un autre membre

## Équipe

| Membre | Microservice |
|---|---|
| Emna Laouini | patient-service |
| Dhouha Belhaj | doctor-service |
| Eslem Zen | appointment-service |
| Sarra Akremi | medical-record-service |
| Hiba Dogui | prescription-service |
| Maram Ghazel | billing-service |
| Toute l'équipe | notification-service, gateway, eureka, config, Keycloak |
