FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY pom.xml .
COPY customer-service/pom.xml customer-service/
COPY account-service/pom.xml account-service/
COPY customer-service/src customer-service/src
RUN --mount=type=cache,target=/root/.m2 mvn -B -pl customer-service -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=build /workspace/customer-service/target/customer-service.jar app.jar
USER app
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
