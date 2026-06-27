# Multi-stage Dockerfile para Angular 13 + nginx
# Stage 1: build con node:16-alpine (versión compatible con Angular 13)
FROM node:16-alpine AS build
WORKDIR /workspace

# Cache de dependencias: copio solo package.json primero
COPY package.json ./
RUN npm install --legacy-peer-deps

# Copio el resto y compilo en modo producción
COPY angular.json tsconfig.json tsconfig.app.json ./
COPY src ./src
RUN npx ng build --configuration production

# Stage 2: servir los estáticos con nginx + proxy a los microservicios
FROM nginx:alpine
RUN rm -rf /usr/share/nginx/html/*
COPY --from=build /workspace/dist/banco-frontend /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
