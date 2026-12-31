FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /workspace
COPY pom.xml .
COPY libs ./libs
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:25-jre

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system lodestar \
    && useradd --system --gid lodestar --home-dir /app lodestar

WORKDIR /app
COPY --from=build --chown=lodestar:lodestar /workspace/target/lodestar-0.1.0-SNAPSHOT.jar app.jar
USER lodestar

EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
