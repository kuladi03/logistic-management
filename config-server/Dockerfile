FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY config-server/pom.xml ./pom.xml
COPY config-server/src/main ./src/main
RUN mvn -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
COPY config-repo /app/config-repo
ENV CONFIG_REPO=file:/app/config-repo
ENV CONFIG_SERVER_PORT=8888
EXPOSE 8888
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
