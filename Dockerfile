FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY pom.xml ./
COPY src ./src
COPY config ./config

RUN mvn -DskipTests -Dexec.skip=true package

FROM eclipse-temurin:21-jre

RUN apt-get update \
    && apt-get install -y --no-install-recommends wget \
    && rm -rf /var/lib/apt/lists/*

RUN useradd --system --create-home --home-dir /app itam
WORKDIR /app

COPY --from=build /workspace/target/*.jar /app/itam-api.jar

USER itam
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/itam-api.jar"]
