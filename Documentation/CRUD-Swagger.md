# Deux CRUD par service dans Swagger

Ouvrir http://localhost:5000/webjars/swagger-ui/index.html après reconstruction. Dans user-service, utiliser POST /api/auth/login puis copier uniquement le champ token. Choisir le service, ouvrir Authorize et coller le jeton sans le préfixe Bearer. Vérifier le rôle après chaque changement de service. Ne jamais projeter les jetons.

Pour une démonstration, créer des données fictives distinctes du parcours RabbitMQ. Supprimer uniquement les enregistrements de cet exercice. Un médecin gère les cinq ressources détaillées ci-dessous. Les trois catalogues sont partagés entre médecins. Leurs valeurs sont des références à recopier manuellement, sans changement automatique des actes, des tarifs facturés ou des documents existants.

## Parcours commun

1. POST sur la collection. Copier le champ id renvoyé avec 201.
2. GET sur la collection puis GET sur la ressource créée. Vérifier la valeur initiale.
3. PUT sur la ressource avec le corps complet modifié. Vérifier 200 puis relire avec GET.
4. DELETE sur la ressource de test. Vérifier 204 puis 404 en relisant le même identifiant.
5. Tester aussi un accès sans jeton (401) et une modification avec le rôle patient (403).

## Cinq parcours à tester

| Service et collection | Exemple du POST | Modification du PUT |
|---|---|---|
| Appointment · /api/appointments/types | {"label":"Contrôle AWD","durationMinutes":30} | durationMinutes à 45, entre 5 et 480 |
| Billing · /api/invoices/rates | {"label":"Examen AWD","amount":60} | amount à 65, strictement positif |
| Certificate · /api/certificates/templates | {"label":"Présence AWD","content":"Test sans valeur médicale"} | modifier content |
| Prescription · /api/prescriptions/{id}/items | {"medicationName":"TEST AWD","dosage":"Simulation","duration":"Démo"} | modifier duration |

Pour les trois catalogues, ajouter /{id} à la collection pour GET individuel, PUT et DELETE. Pour Prescription, choisir une ordonnance fictive ISSUED avec une première ligne. Garder son id dans le chemin et ajouter /{itemId} pour agir sur la deuxième ligne. La suppression de la dernière ligne et les changements après délivrance sont refusés (409).

**User** · Créer et lister avec POST et GET /api/users/{doctorId}/availabilities. Prendre le médecin connecté et une date future libre. Exemple de corps pour POST puis PUT

    {"date":"2030-12-28","startTime":"09:00","endTime":"09:30"}

Lire avec GET /api/availabilities/{slotId}, modifier la fin à 09:45 avec PUT sur le même chemin puis supprimer avec DELETE. Le PUT vérifie le propriétaire et refuse un chevauchement ou un créneau réservé (409). Utiliser un créneau séparé pour réserver un rendez-vous.

## Ressources principales et trois autres services

| Service | Première ressource | Deuxième ressource |
|---|---|---|
| User | POST /api/auth/signup puis GET, PUT, DELETE /api/users/{id} avec son compte de test | Créneaux |
| Appointment | /api/appointments · création patient, modification et suppression médecin | Types de rendez-vous |
| Billing | /api/invoices · utiliser une facture encore impayée pour le CRUD | Tarifs |
| Prescription | /api/prescriptions · ordonnance non délivrée | Lignes |
| Certificate | /api/certificates/requests · demande PENDING du patient, avant délivrance | Modèles |
| Form | /api/forms/patient | /api/forms/doctor |
| Notification | /api/notifications | /api/notification-templates |
| Medical Record | /api/medical-records | POST et GET /api/medical-records/{id}/consultations, PUT et DELETE /api/medical-records/consultations/{consultationId} |

Pour les documents MongoDB, conserver l’identifiant complet. Pour les opérations sur un enfant, supprimer celui-ci avant le parent. Les événements RabbitMQ, les historiques, les paiements et les certificats délivrés conservent leurs règles métier.
