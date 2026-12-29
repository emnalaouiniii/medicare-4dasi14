# MediCare, architecture de validation 2

Les fichiers numérotés de la séance 4 documentent la conception initiale. Les schémas ci-dessous décrivent la version actuelle.

```mermaid
flowchart TB
 F[Angular et Nginx 4200] -->|/api| G[Gateway 5000]
 G -->|Clés publiques| K[Keycloak 8180]
 G -->|Découverte| E[Eureka 8761]
 G -->|lb| U[User]
 G --> A[Appointment]
 G --> M[Medical Record]
 G --> P[Prescription]
 G --> B[Billing]
 G --> C[Certificate]
 G --> Q[Form]
 G --> N[Notification]
 U -->|Connexion| K
 A -->|OpenFeign| U
 M & P & B & C & Q -->|OpenFeign| U
 A & P & B & C -->|Événements| R[RabbitMQ]
 R --> N
 U & A & C & Q --> Y[(MySQL)]
 M & N --> D[(MongoDB)]
 P & B --> S[(PostgreSQL)]
```

Chaque service métier a deux instances et une base dédiée sur le moteur indiqué. Toutes les routes clientes passent par la Gateway. Les clients Feign découvrent User via Eureka.

## Authentification et contrôle des rôles

```mermaid
sequenceDiagram
 participant F as Front
 participant G as Gateway
 participant U as User
 participant K as Keycloak
 F->>G: POST /api/auth/login
 G->>U: Identifiants
 U->>K: Authentification medicare-app
 K-->>U: JWT
 U-->>G: Jeton et profil
 G-->>F: Session
 F->>G: POST /api/appointments
 G->>K: Clés publiques si nécessaire
 alt Jeton absent ou invalide
 G-->>F: 401
 else Rôle DOCTOR
 G-->>F: 403
 else Rôle PATIENT
 G->>A: Transmission à Appointment
 end
```

## Réservation et notification

```mermaid
sequenceDiagram
 participant F as Front
 participant G as Gateway
 participant A as Appointment
 participant U as User
 participant R as RabbitMQ
 participant N as Notification
 F->>G: Réserver un créneau avec JWT patient
 G->>A: POST /api/appointments
 A->>U: Vérifier les profils et le créneau par Feign
 alt User indisponible
 A-->>G: 503
 else Créneau occupé
 A-->>G: 409
 else Créneau libre
 A->>U: Réserver
 A->>A: Sauvegarder rendez-vous, historique et événement
 A-->>G: 201
 G-->>F: Confirmation
 A->>R: appointment.confirmed.v1
 R->>N: Livraison à une instance
 N->>N: Insérer la notification dans MongoDB
 N-->>R: Acquittement
 end
```

## Ordonnance, paiement et certificat

```mermaid
sequenceDiagram
 participant G as Gateway
 participant P as Prescription
 participant B as Billing
 participant C as Certificate
 participant R as RabbitMQ
 participant N as Notification
 G->>P: Création par le médecin
 P->>R: prescription.created.v1
 R->>N: Ordonnance disponible
 G->>B: Paiement par le patient
 B->>R: payment.completed.v1
 R->>N: Paiement reçu
 G->>C: Délivrance par le médecin
 C->>R: certificate.issued.v1
 R->>N: Certificat disponible
```
