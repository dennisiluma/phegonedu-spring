# FROM eclipse-temurin:21-jdk-alpine
# WORKDIR /app
# # Optional: allow overriding jar file at build time
# ARG JAR_FILE=target/*.jar
# COPY ${JAR_FILE} app.jar
# EXPOSE 8085
# # Run the jar
# ENTRYPOINT ["java", "-jar", "/app/app.jar"]
















# Stage 1: Build the application
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Install Maven
# apk add --no-cache: Installs packages from Alpine Linux repositories
# The --no-cache flag prevents apk from caching the index locally, saving space.
RUN apk add --no-cache maven

# Copy the Maven build files (pom.xml) first to leverage Docker cache
COPY pom.xml .

# Copy source code.
COPY src ./src

# Build the Spring Boot application
RUN mvn clean package -Dmaven.test.skip=true

# Stage 2: Create the final production image
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy the JAR from the 'builder' stage
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8085

# Run the jar
ENTRYPOINT ["java","-jar","app.jar"]