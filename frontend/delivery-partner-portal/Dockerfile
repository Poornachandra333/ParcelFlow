FROM node:22-alpine AS build
WORKDIR /workspace
COPY delivery-partner-portal/package*.json ./delivery-partner-portal/
RUN cd delivery-partner-portal && npm ci
COPY delivery-partner-portal ./delivery-partner-portal
COPY shared ./shared
ARG VITE_API_BASE_URL=http://localhost:8088
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
WORKDIR /workspace/delivery-partner-portal
RUN npm run build

FROM nginx:1.27-alpine
COPY delivery-partner-portal/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/delivery-partner-portal/dist /usr/share/nginx/html
EXPOSE 80
