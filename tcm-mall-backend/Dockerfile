FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build
COPY pom.xml ./
COPY src/ ./src/
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S mall && adduser -S -G mall mall \
    && mkdir -p /app/uploads && chown mall:mall /app/uploads
COPY --from=builder /build/target/tcm-mall-backend.jar /app/app.jar
ENV UPLOAD_DIR=/app/uploads
VOLUME ["/app/uploads"]
USER mall
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=6 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
