# syntax=docker/dockerfile:1.7

# ---- Build stage ----
FROM maven:3.9.14-eclipse-temurin-25 AS build
WORKDIR /workspace

# Copy parent POM and shared Maven config first so the dependency layer caches
# until any POM actually changes.
COPY pom.xml ./
COPY .mvn/ .mvn/
COPY account-service/pom.xml account-service/pom.xml
COPY currency-service/pom.xml currency-service/pom.xml
COPY transaction-service/pom.xml transaction-service/pom.xml
COPY audit-service/pom.xml audit-service/pom.xml

# Pre-fetch dependencies for this module (best effort — missing items will be
# resolved during `package` below; the layer is still useful for caching).
RUN mvn -B -ntp -s .mvn/settings.xml -pl currency-service -am -DskipTests \
    dependency:go-offline || true

COPY currency-service/src currency-service/src
RUN mvn -B -ntp -s .mvn/settings.xml -pl currency-service -am -DskipTests package

# ---- Runtime stage ----
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /workspace/currency-service/target/currency-service-*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java","-jar","/app/app.jar"]
