# MediCare – Installation

## Option 1 : Docker (le plus simple)
1. Installer et ouvrir **Docker Desktop**.
2. Double-clic sur **`scripts\docker-demarrer.bat`** : compile les 9 modules (Maven) puis lance
   12 conteneurs (MySQL, PostgreSQL, MongoDB, Eureka, Gateway et les 7 microservices).
3. Attendre ~2 minutes puis vérifier :
   - Eureka : http://localhost:8761 (8 instances UP)
   - Swagger : http://localhost:5000/swagger-ui.html
4. Test automatique : double-clic sur **`scripts\test-docker.bat`** (attendu : 28 OK, 0 KO).

Prérequis : JDK 17 et Maven (ou IntelliJ, qui fournit Maven).

## Option 2 : IntelliJ (sans Docker)
1. **XAMPP** → MySQL → *Start*.
2. Double-clic sur **`scripts\start-databases.bat`** : PostgreSQL (5432, `postgres`/`postgres`) et
   MongoDB (27017) portables. Ne pas fermer la fenêtre *MongoDB*.
3. IntelliJ → *Open* → dossier `Backend` → Maven *Reload*.
4. Lancer la configuration **MediCare - Tout lancer**.

## Ports
| Service | Port | Base |
|---|---|---|
| eureka-server | 8761 | – |
| api-gateway | 5000 | – |
| user-service | 8081 | MySQL |
| appointment-service | 8083 | MySQL |
| medical-record-service | 8084 | MongoDB |
| prescription-service | 8085 | PostgreSQL |
| billing-service | 8086 | PostgreSQL |
| notification-service | 8087 | MongoDB |
| form-service | 8088 | MySQL |

Les tables sont créées automatiquement par JPA (`ddl-auto=update`).
