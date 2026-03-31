FROM node:18-alpine AS build
# shadow-cljs requires Java
RUN apk add --no-cache openjdk11
WORKDIR /app
COPY package.json shadow-cljs.edn /app/
RUN npm install
COPY . /app
# Release build and check if the output file exists
RUN npx shadow-cljs release app && \
    ls -l resources/public/js/main.js

FROM nginx:alpine
# Copy public resources
COPY --from=build /app/resources/public /usr/share/nginx/html
# Copy custom nginx config
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
