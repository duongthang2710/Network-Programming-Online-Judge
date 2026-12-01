FROM maven:3.9.11-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw --batch-mode dependency:go-offline

COPY src/ src/
RUN ./mvnw --batch-mode -DskipTests package

FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache curl \
    && addgroup -S npoj \
    && adduser -S -G npoj npoj

WORKDIR /opt/npoj
COPY --from=build /workspace/target/network-programming-online-judge-*.jar app.jar

USER npoj
EXPOSE 8080 1098/tcp 1099/tcp 2206/tcp 2207/tcp 2207/udp 2208/tcp 2208/udp 2209/tcp 2209/udp 2210/tcp 2211/tcp 2221/tcp 2230/tcp 2240/tcp 2250/udp 2251/tcp

HEALTHCHECK --interval=15s --timeout=3s --start-period=30s --retries=3 \
    CMD curl --fail --silent http://localhost:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/opt/npoj/app.jar"]

