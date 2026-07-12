# PrintPadi on Apache TomEE 10 Plume (Jakarta EE 10)
# Build: mvn clean package  ->  target/printpadi.war
# Then:  docker build -t printpadi .
FROM eclipse-temurin:17-jre AS runtime

ARG TOMEE_VERSION=10.1.5
ENV CATALINA_HOME=/usr/local/tomee
ENV PATH=$CATALINA_HOME/bin:$PATH

# ---- Install TomEE Plume ----
RUN set -eux; \
    apt-get update && apt-get install -y --no-install-recommends curl unzip && rm -rf /var/lib/apt/lists/*; \
    curl -fSL "https://archive.apache.org/dist/tomee/tomee-${TOMEE_VERSION}/apache-tomee-${TOMEE_VERSION}-plume.zip" -o /tmp/tomee.zip; \
    unzip -q /tmp/tomee.zip -d /opt; \
    mv "/opt/apache-tomee-plume-${TOMEE_VERSION}" "$CATALINA_HOME"; \
    rm -f /tmp/tomee.zip; \
    rm -rf "$CATALINA_HOME"/webapps/*

# ---- PostgreSQL JDBC driver for the container datasource ----
ADD https://jdbc.postgresql.org/download/postgresql-42.7.7.jar $CATALINA_HOME/lib/postgresql-42.7.7.jar

# ---- Datasource wiring: jdbc/printpadi resolved from env vars at boot ----
COPY deploy/tomee.xml $CATALINA_HOME/conf/tomee.xml

# ---- The application (deployed at ROOT so URLs have no /printpadi prefix) ----
COPY target/printpadi.war $CATALINA_HOME/webapps/ROOT.war

# Config comes from the environment (see .env.example / DEPLOY.md):
#   DATABASE_URL PGUSER PGPASSWORD PAYSTACK_SECRET_KEY PAYSTACK_PUBLIC_KEY
#   R2_* EMAIL_* DASHBOARD_USERNAME DASHBOARD_PASSWORD SITE_BASE_URL ...
EXPOSE 8080
CMD ["catalina.sh", "run"]
