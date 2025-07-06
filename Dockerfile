# FROM eclipse-temurin:21-jdk-alpine
# WORKDIR /app
# # Optional: allow overriding jar file at build time
# ARG JAR_FILE=target/*.jar
# COPY ${JAR_FILE} app.jar
# EXPOSE 8085
# # Run the jar
# ENTRYPOINT ["java", "-jar", "/app/app.jar"]







#
# # ================================
# # Stage 1: Build the Spring Boot app
# # ================================
# FROM eclipse-temurin:21-jdk-alpine AS builder
#
# # Set working directory
# WORKDIR /app
#
# # Install Maven
# RUN apk add --no-cache maven
#
# # Copy only the Maven build file first to leverage Docker layer caching
# COPY pom.xml .
#
# # Pre-fetch dependencies
# RUN mvn dependency:go-offline -B
#
# # Copy the application source code
# COPY src ./src
#
# # Build the Spring Boot app, skipping tests
# RUN mvn clean package -DskipTests
#
# # ================================
# # Stage 2: Production runtime image
# # ================================
# FROM eclipse-temurin:21-jre-alpine
#
# # Set working directory
# WORKDIR /app
#
# # Install any required runtime libraries (optional)
# # For example: libstdc++ is sometimes needed if your app uses native libraries
# RUN apk add --no-cache libstdc++
#
# # Copy the built JAR from the builder stage
# COPY --from=builder /app/target/*.jar app.jar
#
# # Expose the application port (adjust to your app’s port)
# EXPOSE 8085
#
# # Set the default command
# ENTRYPOINT ["java", "-jar", "app.jar"]








# Stage 1: Build the application
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# Copy the Maven build files (pom.xml) first to leverage Docker cache
COPY pom.xml .

# Download dependencies - separate step to cache dependencies
RUN mvn dependency:go-offline -B

# Copy source code.
COPY src ./src

# Build the Spring Boot application
RUN mvn clean package -Dmaven.test.skip=true

# Stage 2: Create the final production image
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Install glibc and its dependencies
# You need to add the community repository for glibc-compat
RUN apk add --no-cache \
    'glibc>=2.34' \
    'glibc-bin>=2.34' \
    'glibc-i18n>=2.34' \
    'libstdc++' # Keep this as it's still needed by the C++ parts

# Set up glibc compatibility layer
ENV LD_LIBRARY_PATH=/usr/glibc-compat/lib:/usr/glibc-compat/usr/lib:$LD_LIBRARY_PATH
# Alternatively, use this if the above doesn't work consistently:
# RUN /usr/glibc-compat/bin/localedef -i en_US -f UTF-8 en_US.UTF-8

# Copy the JAR from the 'builder' stage
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8085

# Run the jar
ENTRYPOINT ["java","-jar","app.jar"]