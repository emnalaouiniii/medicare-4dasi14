# Image Docker du front Angular (numéro 5 sur le schéma du prof)
# Étape 1 : compiler l'application Angular avec Node
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
# npm ci = installation exacte selon package-lock.json (npm install si le lock ne correspond pas)
RUN npm ci --no-audit --no-fund || npm install --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

# Étape 2 : servir les fichiers compilés avec nginx (serveur web léger)
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/medicare-front/browser /usr/share/nginx/html
EXPOSE 80
