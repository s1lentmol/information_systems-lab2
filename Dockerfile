# Многоэтапная сборка для оптимизации размера образа

# Этап 1: Сборка frontend
FROM node:20-alpine AS frontend-build
WORKDIR /frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Этап 2: Сборка backend
FROM gradle:8.5-jdk17 AS backend-build
WORKDIR /app
COPY build.gradle settings.gradle gradlew ./
COPY gradle ./gradle
COPY src ./src
# Копируем собранный frontend в статические ресурсы
COPY --from=frontend-build /frontend/dist ./src/main/resources/static
RUN gradle bootJar --no-daemon

# Этап 3: Финальный образ для запуска
FROM amazoncorretto:17-alpine
WORKDIR /app

# Создаем непривилегированного пользователя
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Копируем собранный jar из этапа сборки
COPY --from=backend-build /app/build/libs/*.jar app.jar

# Открываем порт приложения
EXPOSE 8088

# Настройки JVM для контейнера
ENV JAVA_OPTS="-Xmx512m -Xms256m"

# Запуск приложения
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
