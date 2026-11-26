# SharePlate Software Maintenance & Troubleshooting Guide

## 1. Database Backup & Restoration (MySQL 8.4)
- **Backup:**
  ```bash
  mysqldump -h <host> -u <user> -p --single-transaction --routines --triggers shareplate > shareplate_backup_$(date +%F).sql
  ```
- **Restore:**
  ```bash
  mysql -h <host> -u <user> -p shareplate < shareplate_backup_2026-11-25.sql
  ```

## 2. Application Updates & Dependency Maintenance
- Update Spring Boot / AWS SDK / MySQL Connector versions in `pom.xml`, then run `.\mvnw.cmd test` to verify all 25 automated tests pass before building a new container image.
- Rotate `CRON_SECRET`, database passwords, and S3 keys periodically via Vercel Environment Variables and trigger a fresh deployment.

## 3. Common Production Failures & Diagnostics
| Symptom | Likely Cause | Resolution |
|---|---|---|
| Container fails health check on startup | `PORT` not bound or DB unreachable | Verify `server.port=${PORT:8080}`, `SPRING_DATASOURCE_URL`, and Cloud MySQL firewall/TLS settings. |
| Users logged out on container scale/restart | `SPRING_SESSION` tables missing or JDBC store disabled | Confirm `SPRING_SESSION` and `SPRING_SESSION_ATTRIBUTES` exist in MySQL (`database/schema.sql`). |
| Login redirects to `http://` instead of `https://` | Forwarded headers ignored | Ensure `server.forward-headers-strategy=framework` in `application-prod.properties`. |
| Image upload fails in production | Missing S3 credentials or >2MB file | Check `STORAGE_MODE=s3`, S3 keys, and `spring.servlet.multipart.max-file-size=2MB`. |
| `/api/cron/expire-donations` returns `401` | Mismatched `CRON_SECRET` | Verify `CRON_SECRET` in Vercel Environment Variables matches the `Authorization: Bearer` / `X-Cron-Secret` header. |
