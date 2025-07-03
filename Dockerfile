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

# Copy the Maven build files (pom.xml) first to leverage Docker cache
# if only pom.xml changes, this layer won't be rebuilt
COPY pom.xml .

# Copy source code. Use . (dot) to copy everything from the build context
# (which now correctly excludes 'target/' thanks to .dockerignore)
COPY src ./src

# Build the Spring Boot application
# -Dmaven.test.skip=true: Skips tests during the Maven build
# -Dspring-boot.repackage.skip=true: (Optional) If you want to control repackaging manually.
# Generally, letting Spring Boot repackage is fine.
RUN mvn clean package -Dmaven.test.skip=true

# Stage 2: Create the final production image
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy the JAR from the 'builder' stage
# This copies only the *generated* JAR, not the entire 'target' directory
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8085

# Run the jar
ENTRYPOINT ["java","-jar","app.jar"]