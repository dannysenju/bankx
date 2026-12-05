FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY pom.xml .
COPY customer-service/pom.xml customer-service/
COPY account-service/pom.xml account-service/
COPY account-service/src account-service/src
RUN --mount=type=cache,target=/root/.m2 mvn -B -pl account-service -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=build /workspace/account-service/target/account-service.jar app.jar
USER app
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
