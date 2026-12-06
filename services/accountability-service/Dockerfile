FROM eclipse-temurin:21-jre-jammy
COPY --from=busybox:1.36.1 /bin/busybox /bin/busybox

WORKDIR /app
COPY --chown=10001:10001 target/accountability-service-0.1.0-SNAPSHOT.jar /app/app.jar

USER 10001:10001
EXPOSE 8086
HEALTHCHECK --interval=10s --timeout=4s --retries=12 --start-period=45s \
    CMD ["/bin/busybox", "wget", "-q", "-O", "-", "http://127.0.0.1:8086/actuator/health"]

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
