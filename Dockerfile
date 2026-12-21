# Build the Spring Boot application with the project's Java 25 toolchain.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

COPY . .
RUN chmod +x ./mvnw && ./mvnw -B -DskipTests package

# Run the packaged application in a smaller Java 25 runtime image.
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /workspace/target/alumni-0.0.1-SNAPSHOT.jar /app/app.jar

# Render supplies PORT automatically. Fall back to 8080 for local Docker runs.
ENV JAVA_OPTS=""
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
