# ── Stage 1: Build ───────────────────────────────────────────────────────────
# Use a Maven + JDK image to compile and package the application.
# This stage is only used during the build — it is NOT included in the final image.
FROM maven:3.9.6-eclipse-temurin-17 AS build

WORKDIR /app

# Copy pom.xml first and download dependencies separately.
# Docker caches each layer — if pom.xml hasn't changed, this layer is reused
# and Maven won't re-download all dependencies on every build. Big time saver.
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Now copy source code and build the fat jar
COPY src ./src
RUN mvn clean package -DskipTests -B

# ── Stage 2: Run ─────────────────────────────────────────────────────────────
# Use a lightweight JRE-only image for the final container.
# eclipse-temurin:17-jre-alpine is ~180MB vs ~600MB for the full JDK image.
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Create a non-root user for security best practice
RUN addgroup -S codesync && adduser -S codesync -G codesync
USER codesync

# Copy only the built jar from the build stage
COPY --from=build /app/target/*.jar app.jar

# Document which port the app listens on (doesn't actually publish it — that's docker run -p)
EXPOSE 8080

# Health check — Docker and ECS use this to know if the container is healthy
HEALTHCHECK --interval=30s --timeout=10s --start-period=30s --retries=3 \
    CMD wget -qO- http://localhost:8080/api/health || exit 1

# Start the application
# -Djava.security.egd speeds up startup by using /dev/urandom for randomness
ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
