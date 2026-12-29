# MediCare
## Réserver une consultation et suivre les soins

Applications Web Distribuées, 4DAS-I14

Un patient réserve un créneau. Le médecin prépare son ordonnance et sa facture. Le patient retrouve les confirmations dans son espace personnel.

---

## Deux rôles partagent le même planning

User gère les comptes patient et médecin ainsi que les disponibilités. Appointment vérifie le créneau avant de confirmer la réservation. Form recueille les réponses aux questionnaires et Certificate suit les demandes de certificats.

Le regroupement des profils remplace les deux services d’identité de la première conception. Les données métier restent réparties entre huit bases logiques.

---

## La passerelle distribue les requêtes

[Architecture et séquences](../Diagrams/Validation-2.md)

Le navigateur envoie ses requêtes à la Gateway. Eureka indique quelles instances sont disponibles. Le répartiteur choisit l’une des deux instances de chaque service.

Les huit services représentent seize instances. Avec la Gateway, Eureka compte dix-sept inscriptions. Les bases et les autres composants portent le total à vingt-quatre conteneurs.

---

## Keycloak contrôle les identités

Le patient se connecte et reçoit un jeton signé. La Gateway vérifie sa signature, sa durée de validité, son émetteur, le client et les rôles.

| Réservation | Résultat |
|---|---|
| Jeton absent | 401, authentification requise |
| Jeton médecin | 403, réservation réservée au patient |
| Jeton patient et créneau disponible | 201 si les données sont valides |

---

## Le patient reçoit une confirmation après la réservation

Appointment attend que User confirme le créneau via OpenFeign. Il enregistre ensuite le rendez-vous et un événement dans la même transaction.

RabbitMQ transmet la confirmation à Notification. Le patient peut recevoir sa réponse avant la création de la notification. Trois autres événements suivent le même principe pour les ordonnances, paiements et certificats.

---

## La démonstration suit un rendez-vous

Le médecin ouvre un créneau et le patient le réserve. Swagger permet de comparer les droits des deux rôles. RabbitMQ montre la livraison et Eureka suit les instances disponibles.

Si une instance Appointment s’arrête, la seconde peut continuer à servir les requêtes après la mise à jour du registre. Les tests automatisés contrôlent les rôles et les notifications à chaque modification du code.
