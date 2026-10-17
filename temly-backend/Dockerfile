FROM eclipse-temurin:26-jdk AS builder
WORKDIR /app

COPY gradlew .
COPY gradle gradle
COPY build.gradle.kts settings.gradle.kts ./

RUN chmod +x ./gradlew

COPY src src
RUN ./gradlew bootJar -x test --no-daemon

FROM eclipse-temurin:26-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app --no-create-home app

COPY --from=builder --chown=app:app /app/build/libs/temly-*-SNAPSHOT.jar ./app.jar
RUN test -f app.jar || (find /app/build/libs -name "*SNAPSHOT.jar" ! -name "*-plain.jar" -exec cp {} app.jar \;)

USER app

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]