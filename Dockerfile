FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY mvnw pom.xml checkstyle.xml ./
COPY .mvn .mvn
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 jackpot
WORKDIR /app
COPY --from=build /workspace/target/jackpot-service-*.jar app.jar
USER jackpot
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
