FROM eclipse-temurin:21-jre-alpine
WORKDIR /opt/campus/backend
RUN mkdir -p /opt/campus/uploads /home/campus/logs
COPY target/campus-dining-admin.jar /opt/campus/backend/campus-dining-admin.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/opt/campus/backend/campus-dining-admin.jar"]
