# Stage 1: Build with Maven
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy pom.xml first for dependency caching
COPY pom.xml .

# Download dependencies (cached unless pom.xml changes)
RUN mvn dependency:go-offline -B

# Copy source code and build
COPY src ./src
RUN mvn package -DskipTests -B

# Stage 2: Runtime with JRE 21
FROM eclipse-temurin:21-jre

WORKDIR /app

# Install curl for the container healthcheck endpoint probe.
RUN apt-get update \
  && apt-get install -y --no-install-recommends curl \
  && rm -rf /var/lib/apt/lists/*

# Create non-root user for security
RUN groupadd -r notifyhub && useradd -r -g notifyhub notifyhub

# Copy the built jar from build stage
COPY --from=build /app/target/*.jar app.jar

# Set ownership
RUN chown -R notifyhub:notifyhub /app

USER notifyhub

# JVM options for containerized deployment
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
