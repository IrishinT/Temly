FROM node:24-alpine AS builder
WORKDIR /app

COPY temly-frontend/package.json temly-frontend/package-lock.json ./
COPY temly-frontend/scripts/sync-version.mjs ./scripts/
COPY VERSION /VERSION
RUN TEMLY_VERSION_FILE=/VERSION node scripts/sync-version.mjs && npm ci

COPY temly-frontend/ ./
RUN npm run build

FROM nginx:alpine

COPY --from=builder /app/dist /usr/share/nginx/html
COPY temly-frontend/nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
