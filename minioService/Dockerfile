FROM eclipse-temurin:21-jdk as build
WORKDIR /app
COPY build/libs/minioService-0.0.1.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
