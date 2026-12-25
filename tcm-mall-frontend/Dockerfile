FROM node:22-alpine AS builder
WORKDIR /build
COPY package.json package-lock.json index.html vite.config.js ./
COPY public/ ./public/
COPY src/ ./src/
ARG VITE_SHOW_DEMO_ACCOUNTS=true
RUN npm ci && npm run build

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /build/dist/ /usr/share/nginx/html/
EXPOSE 80
