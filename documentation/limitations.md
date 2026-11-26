# SharePlate Known Limitations & Environment Verification Notes

1. **Smart Match Scope:** The Smart Matching algorithm (Category 35%, Servings 25%, Expiry Urgency 25%, Pickup Feasibility 15%) is a logistical coordination aid. It does **not** certify food safety, temperature compliance, or allergen safety.
2. **Pickup Feasibility:** Without external GPS/distance matrix APIs, pickup feasibility matches city and service-area tokens against the donor's pickup address; it never fabricates distances.
3. **Local Environment Constraints:** In this build environment (Windows 11 with JDK 26 targeting Java 21, Apache Maven Wrapper 3.9.9, Node.js, Python), local `mysql`, `docker`, and `vercel` CLIs were not installed. Consequently:
   - Automated tests (`mvnw.cmd test`) were executed against H2 in MySQL compatibility mode (`application-test.properties`).
   - Live browser screenshots were captured against the running Spring Boot application (`demo` profile).
   - `Dockerfile`, `Dockerfile.vercel`, `vercel.json`, `application-prod.properties`, and `database/schema.sql` are fully configured for production MySQL 8.4 + Vercel Container Runtime, awaiting Docker/Vercel/Cloud MySQL credentials for live public deployment.
