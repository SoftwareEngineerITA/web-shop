# ---- build stage: compiles and packages with the pinned Maven wrapper ----
# Alpine on purpose: it ships unzip; without it the wrapper falls back to a tar.gz that its SHA-256 check rejects
FROM docker.io/library/eclipse-temurin:21-jdk-alpine@sha256:c07bb82e004a166b5d3d63b84ad70e2e822f228505e2e0c0b8dfdc2890d22f13 AS build
WORKDIR /workspace

# Dependencies first: this layer stays cached until pom.xml or the wrapper changes
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN sh ./mvnw --batch-mode --no-transfer-progress dependency:go-offline

COPY src/main src/main
RUN sh ./mvnw --batch-mode --no-transfer-progress package -Dmaven.test.skip=true -Djacoco.skip=true

# ---- runtime stage: only a JRE, running as an unprivileged user ----
FROM docker.io/library/eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app -H -s /sbin/nologin app
WORKDIR /app
# The jar stays owned by root and read-only for the app user
COPY --from=build /workspace/target/*.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
