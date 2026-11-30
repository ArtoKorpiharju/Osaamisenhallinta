# A 2-stage build is used, where the first stage builds the app and the second one runs it.
# Build dependncies are omited from final build, which reduces image size.
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Install dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Build the application
COPY src ./src
RUN mvn clean package -DskipTests -B

# 2. Stage: Run the application
FROM eclipse-temurin:21-jre

# Install curl for container health checks.
RUN apt-get update \
    && apt-get install -y curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]