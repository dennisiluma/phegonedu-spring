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
RUN apk add --no-cache maven

# Copy the Maven build files (pom.xml) first to leverage Docker cache
# This layer will be cached if only pom.xml changes
COPY pom.xml .

# Download dependencies - separate step to cache dependencies
# This step will only run if pom.xml changes
RUN mvn dependency:go-offline -B

# Copy source code.
COPY src ./src

# Build the Spring Boot application
# This will use the already downloaded dependencies
RUN mvn clean package -Dmaven.test.skip=true

# --- Optimize for space in the builder stage ---
# Delete Maven cache to free up space within the builder stage before packaging
RUN rm -rf /root/.m2

# Remove target directory contents that aren't the final JAR (optional but good)
# Be careful with this, ensure your jar name matches
RUN find /app/target -maxdepth 1 ! -name '*.jar' -delete
# OR if you have only one jar and it's large:
# RUN ls /app/target/
# RUN mv /app/target/your-large-app.jar /app/app.jar # rename before final copy

# Stage 2: Create the final production image
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy the JAR from the 'builder' stage
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8085

# Run the jar
ENTRYPOINT ["java","-jar","app.jar"]

