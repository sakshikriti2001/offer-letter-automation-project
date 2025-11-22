# Stage 1: Build the Java application
FROM maven:3.8.4-openjdk-11 AS build

WORKDIR /opt/application/
COPY pom.xml ./
COPY core-service ./core-service
COPY offer-letter-service ./offer-letter-service
RUN mvn -f pom.xml clean install

# Stage 2: Runtime with LibreOffice (Alpine-based)
FROM alpine:3.18

# Install JDK, LibreOffice CLI, and fonts
RUN apk add --no-cache \
    openjdk11 \
    libreoffice \
    libreoffice-common \
    fontconfig \
    ttf-liberation \
    ttf-freefont

ENV JAVA_HOME=/usr/lib/jvm/java-11-openjdk
ENV PATH=$PATH:$JAVA_HOME/bin

# Copy the built JAR
COPY --from=build /opt/application/offer-letter-service/target/*.jar /opt/app/offer-letter-service.jar

WORKDIR /opt/app

ENTRYPOINT ["java", "-jar", "offer-letter-service.jar"]
