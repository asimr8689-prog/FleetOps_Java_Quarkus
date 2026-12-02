# Multi-stage build for the FleetOps Quarkus JVM runner.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src src
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app
ENV LANG='en_US.UTF-8' LANGUAGE='en_US:en'

COPY --from=build /workspace/target/quarkus-app/lib/ /app/lib/
COPY --from=build /workspace/target/quarkus-app/*.jar /app/
COPY --from=build /workspace/target/quarkus-app/app/ /app/app/
COPY --from=build /workspace/target/quarkus-app/quarkus/ /app/quarkus/

EXPOSE 8080
USER 1000
ENTRYPOINT ["java", "-jar", "/app/quarkus-run.jar"]
