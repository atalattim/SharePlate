# SharePlate — Good Food. Shared Future.

A production-oriented **Java 21 + Spring Boot + MySQL 8.4** food waste redistribution platform connecting Food Donors (restaurants, hotels, hostels, individuals), NGOs/Charities, Volunteers, and Administrators, configured for **Vercel Container Runtime** deployment.

## Architecture & Technology Stack

- **Backend:** Java 21, Spring Boot 3.4.2, Spring MVC, Spring Data JPA, Hibernate ORM, Spring Validation
- **Security & Sessions:** Spring Security 6, BCrypt password hashing, role-based access control (`DONOR`, `NGO`, `VOLUNTEER`, `ADMIN`), CSRF protection, HttpOnly/SameSite/Secure cookies, **Spring Session JDBC** for persistent sessions across container restarts
- **Frontend:** Thymeleaf, HTML5, custom CSS3 design system (`#123C32`, `#16866A`, `#E7F4ED`, `#FAF9F5`, `#D8A85A`), Manrope & Inter typography, Chart.js, responsive desktop & mobile navigation
- **Database:** MySQL 8.4 (`database/schema.sql`, `database/demo_data.sql`) with H2 MySQL-mode profile (`demo` / `test`) for local testing without a MySQL server
- **Object Storage:** S3-compatible storage (`software.amazon.awssdk:s3`) for production uploads, with validated local storage fallback
- **Testing:** JUnit 5, Mockito, Spring Boot Test, MockMvc, Spring Security Test (25 automated test cases)
- **Deployment:** Multi-stage `Dockerfile`, `Dockerfile.vercel`, `vercel.json` (`"framework": "container"`), protected `/api/cron/expire-donations` endpoint

## Demo Credentials (Local / Academic Demo Only)

> **Security Warning:** Demo accounts are seeded only when `APP_SEED_DEMO_DATA=true`. Change or remove all demo passwords before any public production deployment.

| Role | Email | Password |
|---|---|---|
| Food Donor | `donor@shareplate.demo` | `donor123` |
| NGO / Charity | `ngo@shareplate.demo` | `ngo123` |
| Volunteer | `volunteer@shareplate.demo` | `volunteer123` |
| Administrator | `admin@shareplate.demo` | `admin123` |

## Quick Start on Windows

### Option A: With MySQL 8.4 Installed
1. Install **JDK 21+** and **MySQL 8.4**.
2. Create database and schema:
   ```sql
   mysql -u root -p < database/schema.sql
   ```
3. Set database credentials (or edit `src/main/resources/application.properties`):
   ```powershell
   $env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/shareplate?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
   $env:SPRING_DATASOURCE_USERNAME="root"
   $env:SPRING_DATASOURCE_PASSWORD="your_password"
   ```
4. Run the application:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
5. Open `http://localhost:8080` in Chrome.

### Option B: Quick Local Demo (Without MySQL Server)
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```
Open `http://localhost:8080` in Chrome.

## Running Automated Tests
```powershell
.\mvnw.cmd test
```
Test results are saved in `logs/test-results.txt`.

## Docker & Vercel Deployment
See [documentation/deployment_guide.md](documentation/deployment_guide.md) and [documentation/maintenance_guide.md](documentation/maintenance_guide.md) for complete instructions.
