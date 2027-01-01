# Production checklist
- Verify Java 25, service account, JAR path, certificate SAN/trust, external configuration directory and actual production profile. The example unit is not installed automatically.
- Back up database and existing JAR/config. Run J2 SQL migration before deploying new backend.
- Generate separate delivery and management keys; set both in both services. Coordinate restart because old clients cannot access new management routes.
- Explicitly set management writes, retention, queue, worker, template rendering and rule enforcement false for initial rollout; set Admin queue-login-success false. Review login notification rule before enabling enforcement.
- Keep 8083 private; no public nginx route. Validate systemd unit with systemd-analyze verify and check journalctl and health.
- Build with mvn -pl notification-api,admin-api -am clean verify; build GUI with npm run build.
- Run regression script with trusted TLS, then verify OTP/MFA/recovery, template edit and stale-version rejection in DEV.
- Rollback coordinated JARs and GUI if needed; retain additive SQL history table. Do not restore database over new production data.
