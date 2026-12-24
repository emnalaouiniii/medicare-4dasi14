# syntax=docker/dockerfile:1
# ==========================================================================
#  Image Docker de medical-record-service
#  Étape 1 (build) : une image qui contient Maven + Java 17 compile le projet
#  Étape 2 (run)   : une image légère avec seulement Java 17 lance le .jar
# ==========================================================================

# ---------- Étape 1 : construire le .jar avec Maven
FROM maven:3.9-eclipse-temurin-17 AS build
# Dossier de travail dans l'image
WORKDIR /app
# Copier le projet (pom.xml + code source) dans /app
COPY pom.xml .
COPY src ./src
# Compiler et créer target/medical-record-service-0.0.1-SNAPSHOT.jar
# (le cache /root/.m2 évite de retélécharger les dépendances à chaque build)
RUN --mount=type=cache,target=/root/.m2 mvn -B clean package -DskipTests

# ---------- Étape 2 : image finale pour exécuter le microservice
FROM eclipse-temurin:17-jre
WORKDIR /app
# Récupérer uniquement le .jar construit à l'étape 1
COPY --from=build /app/target/medical-record-service-0.0.1-SNAPSHOT.jar app.jar
# Port sur lequel le microservice écoute
EXPOSE 8084
# Commande lancée au démarrage du conteneur
ENTRYPOINT ["java", "-jar", "app.jar"]
