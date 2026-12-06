FROM eclipse-temurin:21-jre-jammy

WORKDIR /app
COPY --chown=10001:10001 target/shipment-service-0.1.0-SNAPSHOT.jar /app/app.jar

USER 10001:10001
EXPOSE 8082

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
