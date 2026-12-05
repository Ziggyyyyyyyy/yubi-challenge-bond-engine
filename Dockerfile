FROM maven:3.9.6-eclipse-temurin-17-alpine

WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
COPY README.md SUBMISSION.md ./

RUN mvn test-compile -B

CMD ["sh", "-c", "mvn test -B && mvn exec:java -q"]
