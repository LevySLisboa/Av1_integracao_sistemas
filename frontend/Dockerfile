# Etapa de build (Vite)
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
# Endereços dos dois serviços que o navegador vai chamar (entra no bundle na hora do build)
ARG VITE_API_URL=http://localhost:8080
ARG VITE_NOTIFICACOES_URL=http://localhost:8082
ENV VITE_API_URL=$VITE_API_URL
ENV VITE_NOTIFICACOES_URL=$VITE_NOTIFICACOES_URL
RUN npm run build

# Etapa de execução (arquivos estáticos)
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
