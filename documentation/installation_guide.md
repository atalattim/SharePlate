# SharePlate Windows Installation Guide

## 1. Prerequisites
1. **JDK 21 (or newer):** Download Oracle JDK 21+ or Eclipse Temurin 21, install it, and set `JAVA_HOME`. Verify with `java -version`.
2. **MySQL 8.4 & MySQL Workbench:** Install MySQL Server 8.4 and MySQL Workbench from dev.mysql.com.
3. **IDE (Optional):** IntelliJ IDEA Community/Ultimate or VS Code with Extension Pack for Java.
4. **Docker Desktop (Optional):** Required for building and testing the production container locally.

## 2. Project Setup
1. Extract `SharePlate_Complete_Project.zip` to a folder such as `C:\Projects\SharePlate`.
2. Open the folder in IntelliJ IDEA, VS Code, or PowerShell.

## 3. Database Creation (MySQL 8.4)
1. Open MySQL Workbench and connect to your local MySQL 8.4 instance.
2. Execute `database/schema.sql` to create the `shareplate` database, all 10 domain tables, and the `SPRING_SESSION` tables.
3. Optionally execute `database/demo_data.sql` or let `DataSeeder` seed demo data on first startup (`APP_SEED_DEMO_DATA=true`).

## 4. Running the Application
- **With MySQL:**
  ```powershell
  $env:SPRING_DATASOURCE_USERNAME="root"
  $env:SPRING_DATASOURCE_PASSWORD="your_mysql_password"
  .\mvnw.cmd spring-boot:run
  ```
- **Without MySQL (H2 MySQL-mode Demo Profile):**
  ```powershell
  .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
  ```
- Open `http://localhost:8080` in Google Chrome.

## 5. Running Automated Tests
```powershell
.\mvnw.cmd test
```

## 6. Building & Running Docker Locally
```powershell
docker build -t shareplate:latest .
docker run -p 8080:8080 --env-file .env shareplate:latest
```
