# Confirmation asynchrone d'un rendez-vous

Dans Docker, Appointment enregistre le rendez-vous et un événement dans la table
`appointment_outbox` au sein de la même transaction. Le patient reçoit la réponse
sans attendre Notification. Le champ `notificationQueued` évite un deuxième envoi par le front.
En mode Windows sans messagerie, le front conserve son appel REST.

Dans appointment-service, `messaging/BookingPublisher.java` utilise @Scheduled et
RabbitTemplate.send. Il garde la ligne en cas d'échec et la retire après confirmation
du routage. L'exchange direct `medicare.events` utilise la clé `appointment.confirmed.v1`.
Dans notification-service, `messaging/BookingListener.java` utilise @RabbitListener.
Les deux instances se partagent la même file. Un seul consommateur traite chaque livraison.
En cas de nouvelle livraison, l'identifiant stable évite une deuxième notification MongoDB.
Les messages rejetés après les tentatives vont dans la file suffixée par `.failed`.

## Démonstration avec des données fictives

1. Lancer `docker compose up -d --build` depuis la racine du dépôt. Attendre la vérification des deux consommateurs.
2. Ouvrir http://localhost:15672 avec demo et le mot de passe décrit dans le README (variable AWD_RABBIT_PASSWORD ou valeur de démonstration).
   Dans Queues and Streams, ouvrir `notifications.appointment.confirmed.v1`. Vérifier Consumers = 2.
3. Dans Docker Desktop, arrêter uniquement notification-service et notification-2. Attendre Consumers = 0.
4. Sur http://localhost:4200 réserver un créneau libre comme patient. Après actualisation, Ready doit augmenter de 1.
5. Redémarrer les deux conteneurs arrêtés. Vérifier Consumers = 2, Ready = 0, Unacked = 0 et une seule nouvelle notification dans l'interface patient. Vérifier aussi que la file .failed reste vide.
6. Contrôler les deux instances UP de chaque service sur http://localhost:8761.

## Trois autres flux

| Action de test | File RabbitMQ |
|---|---|
| Créer une ordonnance | notifications.prescription.created.v1 |
| Payer une facture impayée | notifications.payment.completed.v1 |
| Délivrer un certificat demandé | notifications.certificate.issued.v1 |

Pour chaque action, utiliser un patient fictif, puis regarder le compteur de publications
de la file et les notifications du patient. Chaque file doit avoir deux consommateurs.
Une file peut rester vide si le message est immédiatement consommé. Pour observer
Ready, reprendre la démonstration précédente en suspendant les consommateurs.
La création de facture seule et le refus de certificat ne déclenchent pas ces événements.
Le compte rendu de consultation est une notification distincte de celle de l’ordonnance.
