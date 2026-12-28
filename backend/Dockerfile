# syntax=docker/dockerfile:1

# --- Build. Tests need a MySQL server, so run ./mvnw test before building. ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/main src/main
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -Dmaven.test.skip=true
# Split the jar so that dependencies are cached separately from application code.
RUN java -Djarmode=tools -jar target/pim-backend.jar extract --layers --launcher --destination extracted

# --- Run ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S pim && adduser -S -G pim pim
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./
USER pim
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8585
HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --retries=5 \
  CMD wget -q -O /dev/null http://127.0.0.1:8585/actuator/health || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
