FROM gradle:9.1.0-jdk25 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon :inventory-mgmt-service:bootJar

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /workspace/services/inventory-mgmt-service/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
