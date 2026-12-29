# Démonstration de la validation finale

## Avant la séance

Depuis la racine, exécuter `docker compose up -d --build`, puis `docker compose ps -a`. Attendre 24 conteneurs actifs. Sur Windows, `Lancer-Docker.cmd verify` contrôle les huit refus sans jeton, Eureka, les quatre files et les services. Ouvrir le front sur 4200, Swagger via 5000, Keycloak sur 8180, Eureka sur 8761 et RabbitMQ sur 15672. Les ports métier directs servent uniquement au diagnostic local.

Créer les deux comptes fictifs décrits dans le README. L’export Documentation/medicare-realm.json contient les rôles et clients du realm de démonstration, sans le secret du client confidentiel ni les comptes locaux. Pour le réimporter séparément, fournir MEDICARE_USER_CLIENT_SECRET avec la valeur configurée pour User. Compose importe sa configuration de démarrage depuis Backend/docker/keycloak. Ne pas ajouter de jetons ou de mots de passe personnels au dépôt.

## Sécurité et documentation

Exécuter `python scripts/validation_securite.py` avec Python 3, puis saisir les identifiants des comptes patient et médecin. Le script envoie uniquement des lectures et des POST sans corps.

Dans Postman, importer MediCare.postman_collection.json. Renseigner PATIENTEmail, PATIENTPassword, DOCTOREmail et DOCTORPassword comme valeurs locales privées. Exécuter toute la collection dans le Runner. Les deux connexions stockent les jetons pour la durée de cette exécution. Les 32 autres requêtes vérifient les huit services. Effacer les valeurs sensibles avant un partage.

| Service | Opération testée | Rôle autorisé |
|---|---|---|
| User | POST /api/users/1/availabilities | DOCTOR |
| Appointment | POST /api/appointments | PATIENT |
| Medical Record | POST /api/medical-records/1/consultations | DOCTOR |
| Prescription | POST /api/prescriptions | DOCTOR |
| Billing | POST /api/invoices | DOCTOR |
| Notification | GET /api/notification-templates | DOCTOR |
| Form | POST /api/forms/doctor | DOCTOR |
| Certificate | POST /api/certificates/requests | PATIENT |

Sans jeton, attendre 401. Avec le rôle opposé, attendre 403. Le rôle autorisé atteint le contrôleur. Une lecture valide donne 200 et une écriture sans corps donne 400. Dans Swagger, ouvrir la définition appointment-service et montrer le schéma, les codes de retour et le cadenas. Utiliser un jeton obtenu via User, puis effectuer une lecture.

## Résultats de la vérification locale

La nouvelle Gateway a été exécutée sur le port de test 15001, avec les contrôleurs Docker accessibles sur la boucle locale et de vrais JWT Keycloak. Cette configuration temporaire remplace la découverte par des adresses locales pour isoler le test des autorisations. La version Compose utilise les routes lb:// et le port 5000. Rejouer les tests après reconstruction pour vérifier cette version.

| Service | Sans JWT | Rôle opposé | Lecture autorisée | POST autorisé sans corps |
|---|---:|---:|---:|---:|
| User | 401 | 403 | 200 | 400 |
| Appointment | 401 | 403 | 200 | 400 |
| Medical Record | 401 | 403 | 200 | 400 |
| Prescription | 401 | 403 | 200 | 400 |
| Billing | 401 | 403 | 200 | 400 |
| Notification | 401 | 403 | 200 | GET uniquement |
| Form | 401 | 403 | 200 | 400 |
| Certificate | 401 | 403 | 200 | 400 |

Le test porte sur une opération à rôle restreint et une lecture par service. Il ne couvre pas tous les endpoints, les droits par propriétaire ou les écritures valides. Les identités temporaires ont été supprimées.

## Scénario métier en 15 minutes

1. En médecin, ajouter un créneau futur. Se déconnecter. En patient, réserver ce créneau dans la recherche de médecin. Le navigateur doit adresser /api à la Gateway via Nginx. Montrer le rendez-vous et la notification.
2. Consulter l’historique du rendez-vous et suivre la publication dans [RabbitMQ](RabbitMQ.md). En médecin, terminer une consultation avec une ordonnance. Le patient consulte sa facture, la règle et vérifie ses notifications. Pour le quatrième flux, demander puis délivrer un certificat.
3. Montrer les refus 401 et 403 avec Postman. Vérifier que les deux instances de chaque service et la Gateway donnent 17 lignes d’instances UP dans Eureka.
4. Avec les autres utilisateurs de la démo prévenus, exécuter `docker compose stop appointment-2`. Attendre la mise à jour d’Eureka, puis lire les rendez-vous depuis la Gateway. La première instance doit répondre. Relancer avec `docker compose start appointment-2` et vérifier son retour.
5. Pour illustrer l’indisponibilité totale, arrêter temporairement les deux instances User avec `docker compose stop user-service user-2`. Un appel Appointment nécessitant User doit donner 503 après actualisation du registre. Restaurer immédiatement avec `docker compose start user-service user-2`. Un conteneur arrêté peut disparaître du registre. Un service encore actif avec une base inaccessible peut publier DOWN.

## Questions individuelles

- Pourquoi 24 conteneurs et 17 inscriptions ? Seuls les seize processus métier et la Gateway s’enregistrent.
- Pourquoi attendre User ? Le créneau doit être disponible avant de confirmer. Le client Feign résout USER-SERVICE par Eureka.
- Que se passe-t-il si le consommateur est arrêté ? La file conserve le message. L’identifiant stable protège contre une double insertion.
- Que garantit la transaction Appointment ? Le rendez-vous, son historique et son événement local sont atomiques. L’appel HTTP à User reste une transaction distincte.
- Où modifier une règle ? Dans AppointmentService pour le métier, dans AppointmentRequest pour la validation des entrées et dans GatewaySecurity pour les rôles.

## Livraison

Le workflow GitHub Actions compile le projet et lance les tests à chaque push ou pull request. Contrôler son résultat sur GitHub avant de publier la version. Vérifier que main contient les fichiers de validation et que le tag v2.0 vise ce commit. Sur Blackboard, fournir le lien du dépôt, le tag, le support et les responsabilités réelles de l’équipe. Les contributions historiques et les réponses individuelles restent à présenter par leurs auteurs.

## Tests du groupe

Depuis la racine, lancer `docker compose up -d --build`. Vérifier les 24 conteneurs avec `docker compose ps -a`, puis les 17 instances sur http://localhost:8761. Le nombre de services configurés ne garantit pas leur démarrage.

Avec un compte patient et un compte médecin, lancer `python scripts/validation_securite.py`. Pour chaque service, le script vérifie une route protégée sans jeton (401), avec le mauvais rôle (403) et avec le bon rôle. Un POST sans corps doit échouer en validation (400). Une lecture autorisée doit réussir (200).

Dans GitHub Actions, consulter le résultat du job **integration**. Sur le runner isolé, il crée deux comptes de test, réserve un créneau, vérifie les notifications de réservation, ordonnance, paiement et certificat, puis simule la perte et le retour de la deuxième instance Appointment. Les notifications sont contrôlées via leur API. Pour observer la file directement, utiliser RabbitMQ Management sur http://localhost:15672.

Ne pas lancer la création de données de démonstration sur une base partagée. Une facture payée reste enregistrée. Un résultat Maven positif ne prouve pas que les tests d’intégration Docker ont réussi.

## Vérifier la reprise après panne

Ces essais coupent temporairement des services. Utiliser une installation de démonstration. Conserver le jeton du patient avant de couper User.

1. Exécuter `docker compose stop appointment-2`. Répéter GET /api/appointments via la Gateway avec le jeton patient. Vérifier le maintien du service sur 8083 et la disparition de 8093 dans Eureka. Relancer avec `docker compose start appointment-2`. La Gateway peut retenter une lecture GET une fois. Elle ne rejoue pas automatiquement les écritures.
2. Choisir un identifiant de créneau inexistant et un patient et un médecin de test valides. POST /api/appointments doit répondre 404. Exécuter `docker compose stop user-service user-2`, renvoyer la même requête et vérifier le 503. Exécuter `docker compose start user-service user-2`. Après réinscription et rafraîchissement du cache, le créneau absent doit à nouveau donner 404.
3. Exécuter `docker compose stop notification-service notification-2`. Depuis le front, réserver, terminer une consultation avec ordonnance, régler la facture fictive en espèces et délivrer un certificat. Les quatre files métier doivent gagner un message chacune. Relancer avec `docker compose start notification-service notification-2`. Vérifier les quatre accusés de réception, les quatre notifications du patient et les files d’erreur vides.
4. Après chaque reprise, attendre 17 instances UP. Si le test est interrompu, relancer les services stoppés avant de poursuivre. Ne pas effacer les volumes.

La CI automatise la perte d’Appointment et l’indisponibilité de User. Le scénario frontal avec les deux consommateurs arrêtés est une démonstration séparée.
