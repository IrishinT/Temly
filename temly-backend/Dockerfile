# Jar собирается test-backend и передаётся артефактом.
FROM eclipse-temurin:26-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app --no-create-home app
RUN mkdir -p /var/lib/temly/exports && chown -R app:app /var/lib/temly/exports

COPY --chown=app:app build/libs/temly-*.jar ./app.jar

USER app

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
