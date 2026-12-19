# FreshLoop одним контейнером: React собирается и кладётся в Spring Boot, тот отдаёт и сайт, и /api.

# 1. Фронтенд
FROM node:22-alpine AS web
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2. Бэкенд + собранный сайт в static/
FROM eclipse-temurin:25-jdk AS app
WORKDIR /app
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY backend/src src
COPY --from=web /web/dist src/main/resources/static
RUN ./mvnw -q -B package -DskipTests && cp target/*.jar app.jar

# 3. Только JRE и jar
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 1001 freshloop
COPY --from=app /app/app.jar app.jar
USER freshloop
ENV SPRING_PROFILES_ACTIVE=render \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
