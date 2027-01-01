FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /app
COPY ${MODULE}/pom.xml ./pom.xml
COPY ${MODULE}/src ./src
RUN --mount=type=cache,id=biteroute-maven,target=/root/.m2,sharing=locked \
    mvn -B -U -Dmaven.wagon.http.retryHandler.count=5 -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
