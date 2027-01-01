# Notification API — isolated foundation
Replace only the notification-api module (back up first); do not overlay because obsolete Java files would remain. Parent module registration is required. Set NOTIFICATION_INTERNAL_KEY to a random secret of at least 32 characters on both trusted services; never expose it to React or gateway public routes. Existing DB/SMTP/TLS environment variables remain required. Run Phase 7 SQL scripts 7_1, 7_2, 7_3 only if not already applied. No automatic migrations.

Build from parent: `mvn -pl notification-api -am clean verify`. Start with `java -jar notification-api/target/notification-api.jar --spring.profiles.active=dv`. Verify HTTPS certificate hostname and Eureka registration.

Internal POST /internal/notifications/email requires X-Notification-Key and JSON recipient, subject, body, eventType. GET /internal/notifications/history, /history/rules and /history/templates require same key. Keep existing Admin API user authorization and GUI routes; Admin API must proxy authorized reads and send requests using a trusted TLS client. Do not expose internal routes through gateway. Existing admin mail remains untouched until caller migration. SMTP_ACCEPTED is not confirmed delivery; no automatic retries or deduplication. Rules/templates are read-only and not enforced by the transport. Existing login/OTP/expiry helper classes retained but not exposed directly. JWT validation remains in Admin API; internal service uses separate shared secret.

No Maven build performed: parent POM and Java 25/Maven unavailable in environment.
