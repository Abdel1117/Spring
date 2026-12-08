FROM maven:3.9.11-eclipse-temurin-25 AS build
COPY pom.xml .
COPY src/ src/
RUN mvn -f pom.xml -Pprod clean package

FROM eclipse-temurin:25-jre AS run
RUN useradd dyma
USER dyma
COPY --from=build /target/Dyma-Tennis.jar app.jar
ENTRYPOINT ["java","-jar","/app.jar"]