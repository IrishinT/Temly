# Jar собирается test-backend и передаётся артефактом.
FROM eclipse-temurin:26-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app --no-create-home app

COPY --chown=app:app build/libs/temly-*-SNAPSHOT.jar ./app.jar

USER app

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
