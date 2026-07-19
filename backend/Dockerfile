FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY target/support-backend-1.0.0.jar app.jar
ENV PORT=8000
EXPOSE 8000
ENTRYPOINT ["java", "-jar", "app.jar"]
