FROM clojure:lein-2.10.0-bullseye AS build
WORKDIR /app
COPY project.clj /app/
RUN lein deps
COPY . /app
RUN lein uberjar

FROM eclipse-temurin:11-jre
WORKDIR /app
# Note: The JAR name is based on (defproject relatorio-dados-pg "0.1.0-SNAPSHOT" ...)
COPY --from=build /app/target/uberjar/relatorio-dados-pg-0.1.0-SNAPSHOT-standalone.jar /app/app.jar
EXPOSE 3000
CMD ["java", "-jar", "app.jar"]
