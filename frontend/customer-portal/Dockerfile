FROM node:22-alpine AS build
WORKDIR /workspace
COPY customer-portal/package*.json ./customer-portal/
RUN cd customer-portal && npm ci
COPY customer-portal ./customer-portal
COPY shared ./shared
ARG VITE_API_BASE_URL=http://localhost:8088
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
WORKDIR /workspace/customer-portal
RUN npm run build

FROM nginx:1.27-alpine
COPY customer-portal/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/customer-portal/dist /usr/share/nginx/html
EXPOSE 80
