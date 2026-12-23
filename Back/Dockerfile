# Use --build-arg ARTIFACTS=prebuilt to take the WAR from target/ instead of building it here.
ARG ARTIFACTS=build

FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /src
COPY pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

FROM scratch AS prebuilt
COPY target/event-platform.war /src/target/
COPY target/driver /src/target/driver

FROM ${ARTIFACTS} AS artifacts

FROM quay.io/wildfly/wildfly:42.0.1.Final-jdk21
COPY docker/configure.cli /tmp/
COPY --from=artifacts /src/target/driver/postgresql.jar /tmp/
RUN "$JBOSS_HOME/bin/jboss-cli.sh" --file=/tmp/configure.cli \
    && rm -rf "$JBOSS_HOME/standalone/configuration/standalone_xml_history" "$JBOSS_HOME/standalone/log"
COPY docker/start.sh /opt/jboss/
COPY --from=artifacts /src/target/event-platform.war /opt/jboss/wildfly/standalone/deployments/
EXPOSE 8080
CMD ["/opt/jboss/start.sh"]
