# Stage 1: Build the application
FROM gradle:9.9.2-jdk21 AS builder

WORKDIR /app

COPY . .

RUN gradle clean bootJar --no-daemon

# Stage 2: Runtime environment
FROM eclipse-temurin:21-jre

WORKDIR /app

# Create a non-root user
RUN groupadd -r spring && useradd -r -g spring spring

# Copy executable JAR from builder stage
COPY --from=builder /app/build/libs/*SNAPSHOT.jar app.jar

# Set file ownership
RUN chown spring:spring app.jar

USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
