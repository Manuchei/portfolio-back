FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml ./
COPY src ./src

RUN mvn -B -ntp -DskipTests package


FROM eclipse-temurin:21-jre-jammy AS runtime

WORKDIR /app

RUN apt-get update \
	&& apt-get install -y --no-install-recommends curl \
	&& rm -rf /var/lib/apt/lists/* \
	&& groupadd --system app \
	&& useradd --system --gid app --home-dir /app app \
	&& mkdir -p /app/uploads \
	&& chown -R app:app /app

COPY --from=build --chown=app:app /app/target/portfolio-api-*.jar /app/app.jar

USER app

EXPOSE 9080

CMD ["java", "-jar", "/app/app.jar"]