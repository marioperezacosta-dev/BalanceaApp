# Compilación
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY BalanceaApp/BalanceaApp/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY BalanceaApp/BalanceaApp/src ./src
RUN mvn -q -B -DskipTests package

# Ejecución
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENV SPRING_PROFILES_ACTIVE=demo \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
EXPOSE 8080
CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
