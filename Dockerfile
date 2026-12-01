FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src/main/ src/main/
RUN mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN groupadd -g 10001 vietchefs && useradd -u 10001 -g vietchefs -M vietchefs \
    && chown vietchefs:vietchefs /app
COPY --from=build /build/target/vietchefs-0.0.1-SNAPSHOT.jar /app/vietchefs.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/vietchefs.jar"]
