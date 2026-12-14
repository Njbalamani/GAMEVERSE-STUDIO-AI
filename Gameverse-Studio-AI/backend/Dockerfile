FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp -q dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd -r -u 1001 studio
WORKDIR /app
COPY --from=build /build/target/gameverse-studio-api-1.0.0.jar app.jar
RUN mkdir -p /app/storage/assets && chown -R studio:studio /app
USER studio
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app/app.jar"]
