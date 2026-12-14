# ---- build stage: compiles and packages with the pinned Maven wrapper ----
# Alpine on purpose: it ships unzip; without it the wrapper falls back to a tar.gz that its SHA-256 check rejects
FROM docker.io/library/eclipse-temurin:25-jdk-alpine@sha256:22edbb1021420ae6e248519d1af07577742314d67d4c60fcbb2e285b7e47fa78 AS build
WORKDIR /workspace

# Dependencies first: this layer stays cached until pom.xml or the wrapper changes
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN sh ./mvnw --batch-mode --no-transfer-progress dependency:go-offline

COPY src/main src/main
RUN sh ./mvnw --batch-mode --no-transfer-progress package -Dmaven.test.skip=true -Djacoco.skip=true

# ---- runtime stage: only a JRE, running as an unprivileged user ----
FROM docker.io/library/eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app -H -s /sbin/nologin app
WORKDIR /app
# The jar stays owned by root and read-only for the app user
COPY --from=build /workspace/target/*.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
