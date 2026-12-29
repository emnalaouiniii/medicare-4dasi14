# MediCare – Plateforme distribuée de gestion de clinique

**Projet AWD (Architecture Web Distribuée)** · Classe **4DAS-I14**

MediCare est une plateforme web basée sur une architecture microservices qui digitalise le parcours patient dans une clinique : prise de rendez-vous, gestion du planning des médecins, dossier médical, ordonnances, facturation et notifications.

---

## Démarrage AWD pour le groupe (Windows)

Installer Git et Docker Desktop en mode conteneurs Linux avec Docker Compose v2.24.4 ou supérieur. Démarrer Docker Desktop. Sur un poste neuf, cloner le dépôt puis ouvrir le dossier obtenu. Sur un poste qui possède déjà le projet, sauvegarder les modifications locales puis exécuter sur main :

```bat
git pull --ff-only origin main
docker compose up -d --build
```

On peut aussi double-cliquer sur **Lancer-Docker.cmd** à la racine. Le chemin du dépôt est libre. Fermer la version Windows de MediCare si elle occupe les mêmes ports. Le premier lancement télécharge les images et dépendances. Aucun lancement séparé de XAMPP, Java ou Node n’est nécessaire.

Le fichier unique `docker-compose.yml` est à la racine pour réunir les contextes de construction Backend et Frontend dans une seule commande. La commande `docker compose up -d --build` lance les 24 conteneurs. Le démarrage se poursuit en arrière-plan. Contrôler avec `docker compose ps -a` puis vérifier les 17 instances UP dans Eureka. Pour arrêter sans supprimer les volumes, utiliser `docker compose down`.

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

## Architecture et écarts avec la validation 1

Le front appelle /api via Nginx et la Gateway. Les huit services ont chacun deux instances et une base logique dédiée. Les routes lb:// utilisent Eureka. La Gateway et les seize instances métier donnent 17 inscriptions. Les sept autres conteneurs sont le front, Eureka, Keycloak, RabbitMQ, MySQL, PostgreSQL et MongoDB.

| Service | Ports | Base | Rôle |
|---|---|---|---|
| User | 8081, 8091 | MySQL | Profils et disponibilités |
| Appointment | 8083, 8093 | MySQL | Réservations et historique |
| Medical Record | 8084, 8094 | MongoDB | Dossiers et consultations |
| Prescription | 8085, 8095 | PostgreSQL | Ordonnances |
| Billing | 8086, 8096 | PostgreSQL | Factures et paiements |
| Notification | 8087, 8097 | MongoDB | Notifications et modèles |
| Form | 8088, 8098 | MySQL | Questionnaires |
| Certificate | 8089, 8099 | MySQL | Demandes et certificats |

Les rôles patient et médecin partagent User pour centraliser les identités et le planning. Les questionnaires et certificats ont leurs propres services. RabbitMQ remplace Kafka pour les files de notifications. Les variables de Compose assurent la configuration, sans serveur Config séparé. Le fichier Compose unique reste à la racine pour permettre le lancement du dépôt en une commande.

[Architecture et séquences finales](Documentation/Diagrams/Validation-2.md) · [Support de soutenance](Documentation/Presentation/Validation-2.md) · [Protocole de validation](Documentation/Validation.md)

## Comptes de test et accès

Créer une fois deux comptes fictifs sur [Inscription](http://localhost:4200/signup). Par exemple patient.awd@example.test (patient) puis medecin.awd@example.test (médecin, spécialité Cardiologie, tarif 60). Choisir deux mots de passe privés et se déconnecter entre les deux inscriptions. Les comptes ne sont pas préchargés. Utiliser uniquement des données fictives.

La Gateway vérifie le JWT du client medicare-app avec les clés publiques du realm medicare. Pour Swagger, appeler POST /api/auth/login dans user-service, copier le champ token et le coller sans préfixe dans Authorize. Relancer la connexion si le jeton expire. La protection par rôle se situe sur le port 5000. Les ports de diagnostic exposés sur 127.0.0.1 permettent encore un accès local direct. Cette configuration pédagogique ne suffit pas pour un déploiement clinique. La sélection du rôle à l’inscription et les droits d’accès à chaque dossier doivent être restreints avant toute utilisation réelle.

## Communications

Les services Appointment, Medical Record, Prescription, Billing, Form et Certificate interrogent USER-SERVICE avec OpenFeign. Une réservation attend notamment la confirmation du créneau. Appointment traite les erreurs distantes 404, 409 et 503.

**Communication asynchrone avec RabbitMQ**

En mode Docker, quatre producteurs envoient des événements à Notification.

| Producteur | Exchange | Clé de routage | File | Consommateur |
|---|---|---|---|---|
| appointment-service | medicare.events | appointment.confirmed.v1 | notifications.appointment.confirmed.v1 | notification-service |
| prescription-service | medicare.events | prescription.created.v1 | notifications.prescription.created.v1 | notification-service |
| billing-service | medicare.events | payment.completed.v1 | notifications.payment.completed.v1 | notification-service |
| certificate-service | medicare.events | certificate.issued.v1 | notifications.certificate.issued.v1 | notification-service |

Chaque producteur enregistre son événement dans sa base avec l’opération métier.
Un traitement planifié le publie avec RabbitTemplate et attend la confirmation du broker.
Les deux instances de Notification écoutent les quatre files avec @RabbitListener.
L’identifiant d’événement protège contre les doublons lors des relivraisons.
Les validations immédiates via OpenFeign restent synchrones.

Voir [la démonstration RabbitMQ](Documentation/RabbitMQ.md).

## Technologies

- **Backend** : Java 17, Spring Boot 3, Spring Cloud (Gateway, Eureka, Config, OpenFeign)
- **Sécurité** : Keycloak, OAuth2 / JWT
- **Messaging** : RabbitMQ (Spring AMQP)
- **Bases de données** : MySQL, PostgreSQL, MongoDB
- **Frontend** : Angular
- **DevOps** : Docker, Docker Compose, Git / GitHub
- **Gestion de projet** : Jira (ou Trello)

## Organisation Git

- `main` : version stable (présentations, validations)
- `develop` : intégration
- `feature/<service>-<fonctionnalité>` : une branche par fonctionnalité (ex. `feature/appointment-booking`)
- Merge vers `develop` via Pull Request, relue par au moins un autre membre

## Équipe

| Membre | Microservice |
|---|---|
| Emna Laouini | user-service (profils patients) |
| Dhouha Belhaj | user-service (médecins et planning) |
| Eslem Zen | appointment-service |
| Sarra Akremi | medical-record-service |
| Hiba Dogui | prescription-service |
| Maram Ghazel | billing-service |
| Toute l'équipe | notification-service, Gateway, Eureka, Keycloak et Docker |

La répartition finale de User, Form et Certificate reste à confirmer avec le groupe.

[Support de validation](Documentation/Presentation/MediCare-Validation-2.pptx) · [Guide de test](Documentation/Validation.md)

## Vérifications de la validation finale

- Depuis la racine, `docker compose up -d --build --wait --wait-timeout 540` attend les contrôles de santé des 24 conteneurs. Sur la Gateway et les 16 instances métier, Docker vérifie HTTP 200 sur `/actuator/health`. Le serveur web est contrôlé sur sa page d’accueil.
- Dans Swagger, choisir une définition et remplacer les identifiants d’exemple par ceux de la base active. Pour modifier une demande de certificat en attente, le patient propriétaire envoie `PUT /api/certificates/requests/{id}` avec `{"type":"PRESENCE","reason":"Justificatif de présence"}`. Une demande déjà traitée renvoie 409.
- Consulter [les essais de panne](Documentation/Validation.md) et [la CI](https://github.com/emnalaouiniii/medicare-4dasi14/actions). Le job de validation compile et teste le code. Le job d’intégration utilise des données fictives sur un runner éphémère.
