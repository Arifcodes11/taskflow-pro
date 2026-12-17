# ---------- Build stage: Java 8 rules + Java 11 notify + Java 21 app ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY taskflow-rules/pom.xml taskflow-rules/pom.xml
COPY taskflow-notify/pom.xml taskflow-notify/pom.xml
COPY taskflow-app/pom.xml taskflow-app/pom.xml
RUN mvn -q -B dependency:go-offline || true
COPY taskflow-rules/src taskflow-rules/src
COPY taskflow-notify/src taskflow-notify/src
COPY taskflow-app/src taskflow-app/src
RUN mvn -q -B package -DskipTests
# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S taskflow && adduser -S taskflow -G taskflow
USER taskflow
COPY --from=build /app/taskflow-app/target/taskflow-app.jar app.jar
ENV JAVA_OPTS="-Xmx320m -XX:+UseSerialGC -XX:MaxMetaspaceSize=128m"
ENV PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT:-8080}/api/health" || exit 1
ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -jar app.jar"]
