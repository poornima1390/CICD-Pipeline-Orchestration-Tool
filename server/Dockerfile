# ============================
# 1️⃣ Builder Image
# ============================
FROM gradle:8.6-jdk17 AS builder
WORKDIR /workspace

# Copy server project
COPY server ./server


# Build the application
WORKDIR /workspace/server
RUN gradle clean build --no-daemon -x test


# ============================
# 2️⃣ Runtime Image
# ============================
FROM eclipse-temurin:17-jre

# Copy built jar
COPY --from=builder /workspace/server/build/libs/*.jar ./

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "server-1.0.0.jar"]
