FROM eclipse-temurin:21-jdk AS jre-builder

WORKDIR /app

# Copy the application JAR (use the correct name)
COPY build/libs/gateway-0.0.1.jar /app/gateway.jar

# Install tools for jlink and jar extraction
RUN apt-get update && apt-get install -y binutils

# Extract layers from fat JAR (Spring Boot)
RUN mkdir -p unpacked && cd unpacked && \
    jar -xf /app/gateway.jar

# Generate required module list using jdeps
RUN jdeps \
    --ignore-missing-deps \
    --print-module-deps \
    -q \
    --recursive \
    --multi-release 21 \
    --class-path "unpacked/BOOT-INF/lib/*" \
    unpacked/BOOT-INF/classes \
    | tr -d '\n\r' > /app/modules.info

# Build custom JDK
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

ARG APPLICATION_USER=minio
RUN useradd -m -u 1000 $APPLICATION_USER

RUN mkdir /app && chown -R $APPLICATION_USER /app

COPY --from=jre-builder /optimized-jdk-21 /opt/jdk/jdk-21
COPY --chown=$APPLICATION_USER:$APPLICATION_USER build/libs/gateway-0.0.1.jar /app/gateway.jar

WORKDIR /app
USER $APPLICATION_USER

EXPOSE 9090

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/gateway.jar"]
