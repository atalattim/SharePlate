# SharePlate Vercel Container Deployment Guide

## 1. Architecture Overview
```
USER / BROWSER -> VERCEL HTTPS DOMAIN -> VERCEL CONTAINER RUNTIME (Java 21 + Spring Boot)
                                              |-> MANAGED CLOUD MYSQL 8.4
                                              |-> S3-COMPATIBLE OBJECT STORAGE
```
- Single-origin Thymeleaf + Spring Boot service avoids CORS and cross-origin cookie issues.
- Spring Session JDBC persists login sessions in Cloud MySQL across container cold starts and restarts.
- `vercel.json` specifies `"framework": "container"` and configures a Vercel Cron job calling `/api/cron/expire-donations`.

## 2. Step-by-Step Deployment Process
1. **Create a GitHub Repository:** Push the `SharePlate/` project to a private or public GitHub repository (never commit `.env` or real secrets).
2. **Provision Managed Cloud MySQL 8.4:** Create a MySQL 8.4 database (e.g., Aiven, AWS RDS, Railway, or DigitalOcean Managed MySQL) and run `database/schema.sql`.
3. **Provision S3-Compatible Object Storage:** Create a bucket on Cloudflare R2 or AWS S3 and generate an access key/secret key.
4. **Install & Authenticate Vercel CLI:**
   ```bash
   npm install -g vercel
   vercel login
   ```
5. **Connect GitHub & Create Vercel Project:**
   - Run `vercel link` inside `SharePlate/` (or import the GitHub repo in the Vercel Dashboard).
   - Ensure Container Runtime is selected (`vercel.json` sets `"framework": "container"` and uses `Dockerfile.vercel` / `Dockerfile`).
6. **Configure Environment Variables:**
   In **Vercel Project Settings -> Environment Variables** (configure separately for Development, Preview, and Production):
   - `SPRING_PROFILES_ACTIVE=prod`
   - `SPRING_DATASOURCE_URL=jdbc:mysql://<host>:<port>/shareplate?useSSL=true&requireSSL=true&serverTimezone=Asia/Kolkata`
   - `SPRING_DATASOURCE_USERNAME=<db_user>`
   - `SPRING_DATASOURCE_PASSWORD=<db_password>`
   - `APP_COOKIE_SECURE=true`
   - `CRON_SECRET=<random-32-char-secret>`
   - `STORAGE_MODE=s3`, `S3_BUCKET`, `S3_REGION`, `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_PUBLIC_BASE_URL`
   - `APP_SEED_DEMO_DATA=false`
   - *Note: Environment variable changes apply only to new deployments.*
7. **Deploy to Production:**
   ```bash
   vercel --prod
   ```
8. **Verify Production:**
   - Open the generated `https://*.vercel.app` URL.
   - Check `/actuator/health` returns `{"status":"UP"}`.
   - Test registration, login, donation creation, Smart Match, claim, volunteer assignment, pickup, and delivery.
   - Inspect logs via `vercel logs <deployment-url>`.
9. **Redeploy or Rollback:**
   - Push to `main` or run `vercel --prod` to redeploy.
   - Use `vercel rollback <deployment-url>` or Vercel Dashboard -> Deployments -> Instant Rollback to revert to a prior working deployment.
