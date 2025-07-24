# Stage 1: Build minimal JRE with jlink
FROM eclipse-temurin:21-jdk AS jre-builder

WORKDIR /app

# Copy the application JAR
COPY build/libs/minioService-0.0.1.jar /app/minioService.jar

# Install tools for jlink and jar extraction
RUN apt-get update && apt-get install -y binutils

# Extract layers from fat JAR (Spring Boot)
RUN mkdir -p unpacked && cd unpacked && \
    jar -xf /app/minioService.jar

# Generate required module list using jdeps
RUN jdeps \
    --ignore-missing-deps \
    --print-module-deps \
    -q \
    --recursive \
    --multi-release 21 \
    --class-path "unpacked/BOOT-INF/lib/*" \
    unpacked/BOOT-INF/classes \
    > /app/modules.info

RUN $JAVA_HOME/bin/jlink \
    --verbose \
    --add-modules $(cat modules.info),java.logging,java.security.sasl,java.security.jgss,jdk.crypto.cryptoki,jdk.crypto.ec,java.net.http \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=2 \
    --output /optimized-jdk-21

# Stage 2: Minimal runtime image
FROM alpine:latest

# Environment variables
ENV JAVA_HOME=/opt/jdk/jdk-21
ENV PATH="${JAVA_HOME}/bin:${PATH}"
ENV JAVA_OPTS="-Xmx512m"

# Add non-root user
ARG APPLICATION_USER=minio
RUN adduser --no-create-home -u 1000 -D $APPLICATION_USER

# Create app dir and set permissions
RUN mkdir /app && chown -R $APPLICATION_USER /app

# Copy custom JRE and app jar
COPY --from=jre-builder /optimized-jdk-21 $JAVA_HOME
COPY --chown=$APPLICATION_USER:$APPLICATION_USER build/libs/minioService-0.0.1.jar /app/minioService.jar

# Set working directory and user
WORKDIR /app
USER $APPLICATION_USER

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "/app/minioService.jar"]
