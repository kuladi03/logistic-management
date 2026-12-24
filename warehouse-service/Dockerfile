FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY warehouse-service/pom.xml ./pom.xml
COPY warehouse-service/src/main ./src/main
RUN mvn -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
EXPOSE 10000
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
