# ITAM Spring Boot Project — Setup Guide (A to Z)

## NOTE: NEVER MERGE THE PR UNLESS EVERYTHING IS GREEN
#### RUN 
`./mvnw clean verify`

`./mvnw test`

AND IF EVERYTHING IS GREEN, ONLY THEN MERGE YOUR PR. ALSO, AFTER MERGING, VERIFY THE SAME COMMANDS ON MAIN BRANCH

## Quick Reference

| Task | Command |
|---|---|
| Build | `mvn clean compile` |
| Run | `ITAM_JWT_SECRET="$(openssl rand -base64 32)" mvn spring-boot:run` |
| Package | `mvn clean package -DskipTests` |
| Run JAR | `java -jar target/itam-0.0.1-SNAPSHOT.jar` |
| Test | `mvn test` |
| Format | `./mvnw spotless:apply` |
| Check formatting | `./mvnw spotless:check` |
| Check port | `lsof -i :8080` |
| Server URL | `http://localhost:8080` |

## Overview

| Property | Value |
|---|---|
| Project | `com.itam:itam` |
| Spring Boot | `4.0.6` |
| Java | `25` |
| Build Tool | Maven |
| Server Port | `8080` |
| Context Path | `/` |

---

## 1. Install Java 25

### macOS (via Homebrew)

```bash
# Install Homebrew if not already installed
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"

# Install Java 25
brew install openjdk@25

# Add to your shell profile (~/.zshrc or ~/.bash_profile)
echo 'export JAVA_HOME=$(brew --prefix openjdk@25)' >> ~/.zshrc
echo 'export PATH="$JAVA_HOME/bin:$PATH"' >> ~/.zshrc

# Apply changes
source ~/.zshrc

# Verify installation
java -version
# Expected: openjdk version "25.x.x" ...
```

### macOS (Manual via SDKMAN — recommended for managing multiple Java versions)

```bash
# Install SDKMAN
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"

# List available Java 25 versions
sdk list java | grep 25

# Install Java 25 (example with Temurin distribution)
sdk install java 25-tem

# Set as default
sdk default java 25-tem

# Verify
java -version
```

---

## 2. Install Maven

Spring Boot uses Maven as the build tool (`pom.xml` present).

### macOS (via Homebrew)

```bash
brew install maven

# Verify
mvn -version
# Expected: Apache Maven 3.x.x
```

### macOS (via SDKMAN)

```bash
sdk install maven

# Verify
mvn -version
```

### Using the Maven Wrapper (no installation needed)

If the project includes `mvnw`, you can skip installing Maven globally:

```bash
./mvnw -version
```

---

## 3. Clone / Get the Project

```bash
# If using Git
git clone <your-repo-url>
cd itam

# Or navigate to the existing project
cd /path/to/itam
```

---

## 4. Verify Project Structure

Your project should look like this:

```
itam/
├── pom.xml                          # Maven build file
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/itam/itam/
│   │   │       └── ItamApplication.java
│   │   └── resources/
│   │       └── application.properties (or .yml)
│   └── test/
│       └── java/
│           └── com/itam/itam/
│               └── ItamApplicationTests.java
└── target/                          # Generated after build (auto-created)
```

---

## 5. Configure Your IDE (Optional but Recommended)

### IntelliJ IDEA

1. Open IntelliJ → **File → Open** → select the `itam` folder
2. IntelliJ will auto-detect the `pom.xml` and import the project
3. Go to **File → Project Structure → Project** and set SDK to Java 25
4. Install the **Spring Boot** plugin if prompted

### VS Code

```bash
# Install the Extension Pack for Java
# Install Spring Boot Extension Pack from the Extensions marketplace
code .
```

---

## 6. Build the Project

```bash
cd itam

# Clean and compile
mvn clean compile

# Or using the wrapper
./mvnw clean compile
```

Expected output:
```
[INFO] BUILD SUCCESS
```

---

## 7. Run the Project

### Option A — Maven Spring Boot Plugin (matches your log)

```bash
ITAM_JWT_SECRET="$(openssl rand -base64 32)" mvn spring-boot:run

# Or with wrapper
ITAM_JWT_SECRET="$(openssl rand -base64 32)" ./mvnw spring-boot:run
```

### Option B — Build JAR and Run

```bash
# Package the application
mvn clean package -DskipTests

# Run the JAR
java -jar target/itam-0.0.1-SNAPSHOT.jar
```

### Option C — Run from IDE

- Open `ItamApplication.java`
- Click the green **Run** button next to `public static void main`

---

## 8. Verify the Server is Running

Once started, you should see:

```
Tomcat started on port 8080 (http) with context path '/'
Started ItamApplication in 0.637 seconds
```

Test it in your browser or with curl:

```bash
# Test the root endpoint
curl http://localhost:8080

# Or open in browser
open http://localhost:8080
```

---

## 9. Common Configuration (`application.yaml`)

Located at `src/main/resources/application.yaml`:

```yaml
server:
  port: 8080

spring:
  profiles:
    active: default
  application:
    name: itam

logging:
  level:
    root: INFO
    com.itam: DEBUG
```

---

## 10. Running Tests

```bash
# Run all tests
mvn test

# Skip tests during build
mvn clean package -DskipTests
```

---

## 11. Stopping the Server

- In terminal: press `Ctrl + C`
- In IDE: click the **Stop** button

---

## Troubleshooting

### Port 8080 already in use

```bash
# Find what's using port 8080
lsof -i :8080

# Kill the process (replace <PID> with the actual PID)
kill -9 <PID>
```

### Java version mismatch

```bash
# Check which Java is active
java -version
echo $JAVA_HOME

# Switch with SDKMAN if needed
sdk use java 25-tem
```

### Maven build failures

```bash
# Force re-download dependencies
mvn clean install -U

# Check for dependency conflicts
mvn dependency:tree
```

### Application won't start — check logs

```bash
# Run with full debug output
mvn spring-boot:run --debug
```

---
