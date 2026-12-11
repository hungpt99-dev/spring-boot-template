# syntax=docker/dockerfile:1
# Layered image: fast rebuilds, small attack surface (JRE only at runtime).
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /workspace
COPY pom.xml .
COPY config ./config
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package \
 && java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination target/extracted

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN groupadd -r app && useradd -r -g app appuser
WORKDIR /app
COPY --from=build --chown=appuser:app /workspace/target/extracted/dependencies/ ./
COPY --from=build --chown=appuser:app /workspace/target/extracted/spring-boot-loader/ ./
COPY --from=build --chown=appuser:app /workspace/target/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=appuser:app /workspace/target/extracted/application/ ./
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "org.springframework.boot.loader.launch.JarLauncher"]
