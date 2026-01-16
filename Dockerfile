FROM amazoncorretto:21-alpine3.19

WORKDIR /app

# Copy the Gradle wrapper and build files
COPY gradlew .
COPY gradle gradle
COPY build.gradle .
COPY settings.gradle .
COPY versions.gradle .


# Make gradlew executable
RUN chmod +x ./gradlew

# Download dependencies
RUN ./gradlew dependencies --no-daemon

# Copy source code
COPY src src

# Build the application
RUN ./gradlew build

# Create a new stage for the runtime
FROM amazoncorretto:21-alpine3.19

WORKDIR /app

# Install curl for Docker healthchecks
RUN apk add --no-cache curl

# Copy the built jar from the build stage
COPY --from=0 /app/build/libs/*.jar app.jar

# Expose the port
EXPOSE 8080

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"] 
