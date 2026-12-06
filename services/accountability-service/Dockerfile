FROM eclipse-temurin:21-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends wget \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --chown=10001:10001 target/accountability-service-0.1.0-SNAPSHOT.jar /app/app.jar

USER 10001:10001
EXPOSE 8086
HEALTHCHECK --interval=10s --timeout=4s --retries=12 --start-period=45s \
    CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8086/actuator/health"]

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
