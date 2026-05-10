# syntax=docker/dockerfile:1.7

# ---- Build stage ----
FROM maven:3.9.14-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY .mvn/ .mvn/
COPY account-service/pom.xml account-service/pom.xml
COPY currency-service/pom.xml currency-service/pom.xml
COPY transaction-service/pom.xml transaction-service/pom.xml
COPY audit-service/pom.xml audit-service/pom.xml

RUN mvn -B -ntp -s .mvn/settings.xml -pl audit-service -am -DskipTests \
    dependency:go-offline || true

COPY audit-service/src audit-service/src
RUN mvn -B -ntp -s .mvn/settings.xml -pl audit-service -am -DskipTests package

# ---- Runtime stage ----
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /workspace/audit-service/target/audit-service-*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java","-jar","app.jar"]
