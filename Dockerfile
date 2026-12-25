FROM eclipse-temurin:21-jdk-noble

# The Node.js that Allure 3 downloads needs libatomic
RUN apt-get update && apt-get install -y --no-install-recommends libatomic1 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /suite

# Download Maven, the dependencies and the Allure tool once, in their own layer,
# so a change to the tests does not download them again.
COPY .mvn/ .mvn/
COPY mvnw pom.xml checkstyle.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline allure:install

COPY src/ src/

# Build the Allure report even when the tests fail, then exit with the test result.
CMD ["sh", "-c", "./mvnw -B verify; status=$?; ./mvnw -B -q allure:report; exit $status"]
