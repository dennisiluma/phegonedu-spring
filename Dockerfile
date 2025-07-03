FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
# Optional: allow overriding jar file at build time
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar
EXPOSE 8085
# Run the jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
