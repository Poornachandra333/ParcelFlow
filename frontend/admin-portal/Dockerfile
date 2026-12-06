FROM node:22-alpine AS build
WORKDIR /workspace
COPY admin-portal/package*.json ./admin-portal/
RUN cd admin-portal && npm ci
COPY admin-portal ./admin-portal
COPY shared ./shared
ARG VITE_API_BASE_URL=http://localhost:8088
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
WORKDIR /workspace/admin-portal
RUN npm run build

FROM nginx:1.27-alpine
COPY admin-portal/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/admin-portal/dist /usr/share/nginx/html
EXPOSE 80
