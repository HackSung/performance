# Multi-stage build for Spring Boot Application with Pinpoint Agent
FROM gradle:8.14-jdk21 AS builder

WORKDIR /app
COPY build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle
COPY src ./src

# Build the application
RUN gradle bootJar --no-daemon -x test

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Install curl for health checks
RUN apk add --no-cache curl bash

# Download and setup Pinpoint Agent
ENV PINPOINT_VERSION=2.5.4
RUN mkdir -p /pinpoint-agent && \
    curl -SL "https://github.com/pinpoint-apm/pinpoint/releases/download/v${PINPOINT_VERSION}/pinpoint-agent-${PINPOINT_VERSION}.tar.gz" \
    -o /tmp/pinpoint-agent.tar.gz && \
    tar -xzf /tmp/pinpoint-agent.tar.gz -C /pinpoint-agent --strip-components=1 && \
    rm /tmp/pinpoint-agent.tar.gz

# Copy built application
COPY --from=builder /app/build/libs/*.jar app.jar

# Pinpoint agent configuration
ENV PINPOINT_AGENT_ID=perf-app-01
ENV PINPOINT_APPLICATION_NAME=EffectiveJavaPerformance
ENV PINPOINT_COLLECTOR_IP=pinpoint-collector

# Create startup script
RUN printf '#!/bin/bash\n\
# Configure Pinpoint Agent\n\
sed -i "s/profiler.transport.grpc.collector.ip=127.0.0.1/profiler.transport.grpc.collector.ip=${PINPOINT_COLLECTOR_IP}/" /pinpoint-agent/pinpoint-root.config\n\
sed -i "s/profiler.collector.ip=127.0.0.1/profiler.collector.ip=${PINPOINT_COLLECTOR_IP}/" /pinpoint-agent/pinpoint-root.config\n\
\n\
exec java -javaagent:/pinpoint-agent/pinpoint-bootstrap.jar \\\n\
    -Dpinpoint.agentId=${PINPOINT_AGENT_ID} \\\n\
    -Dpinpoint.applicationName=${PINPOINT_APPLICATION_NAME} \\\n\
    -Dpinpoint.config=/pinpoint-agent/pinpoint-root.config \\\n\
    -jar /app/app.jar\n' > /app/start.sh && chmod +x /app/start.sh

EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=10s --retries=3 \
    CMD curl -f http://localhost:8081/actuator/health || exit 1

ENTRYPOINT ["/app/start.sh"]
