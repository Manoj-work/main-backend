# Stage 1: Build minimal JDK with jlink
FROM eclipse-temurin:21-jdk AS jre-builder

WORKDIR /app

COPY build/libs/attendance-0.0.1.jar /app/app.jar

# Install tools for jar extraction and jdeps
RUN apt-get update && apt-get install -y binutils

# Extract Spring Boot fat JAR
RUN mkdir unpacked && cd unpacked && jar -xf /app/app.jar

# Generate required modules
RUN jdeps \
    --ignore-missing-deps \
    --print-module-deps \
    -q \
    --recursive \
    --multi-release 21 \
    --class-path "unpacked/BOOT-INF/lib/*" \
    unpacked/BOOT-INF/classes \
    > /app/modules.info

# Build optimized JDK including crypto & HTTP modules
RUN $JAVA_HOME/bin/jlink \
    --verbose \
    --add-modules $(cat /app/modules.info),java.logging,java.security.sasl,java.security.jgss,jdk.crypto.cryptoki,jdk.crypto.ec,java.net.http \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=2 \
    --output /optimized-jdk-21

# Stage 2: Minimal runtime image
FROM debian:bullseye-slim

ENV JAVA_HOME=/opt/jdk/jdk-21
ENV PATH="${JAVA_HOME}/bin:${PATH}"
ENV JAVA_OPTS="-Xmx512m"

# Add app user
ARG APPLICATION_USER=springboot
RUN useradd -m -u 1000 $APPLICATION_USER

# Create application directory
RUN mkdir /app && chown -R $APPLICATION_USER /app

# Copy JDK and application
COPY --from=jre-builder /optimized-jdk-21 $JAVA_HOME
COPY --chown=$APPLICATION_USER:$APPLICATION_USER build/libs/attendance-0.0.1.jar /app/app.jar

WORKDIR /app
USER $APPLICATION_USER

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
