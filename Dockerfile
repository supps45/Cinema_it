FROM maven:3.9-eclipse-temurin-17 AS maven

FROM eclipse-temurin:17.0.12_7-jdk AS build
COPY --from=maven /usr/share/maven /usr/share/maven
ENV MAVEN_HOME=/usr/share/maven
ENV PATH="$MAVEN_HOME/bin:$PATH"
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

FROM build AS test
# Keeps Maven + full source so `mvn test` can run inside this stage.

FROM tomcat:10.1.63-jdk17-temurin AS tomcat

FROM eclipse-temurin:17.0.12_7-jre AS server
ENV CATALINA_HOME=/usr/local/tomcat
ENV PATH="$CATALINA_HOME/bin:$PATH"
COPY --from=tomcat /usr/local/tomcat /usr/local/tomcat
RUN rm -rf /usr/local/tomcat/webapps/ROOT && mkdir -p /data
COPY --from=build /app/target/cinema-it.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
CMD ["catalina.sh", "run"]
