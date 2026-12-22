# Brand Impact Platform V1

YouTube-first weekly performance dashboard. Four platform tabs switch in place; Instagram, LinkedIn and X intentionally show blank panels. The demo score, reasons, trend and recommendations are labeled sample data.

## Review it now (no credentials)
- Open `Brand_Impact_Clickable_Preview.html` in a browser for an offline preview.
- To run the app, use Java 17+ and Maven 3.9+, then run `mvn test` and `mvn spring-boot:run`. Open `http://localhost:8080`.
- `/api/demo/report` is a sample report endpoint. The sample weekly calculation refreshes on Monday UTC.

## Optional local YouTube pilot: raw stats only
This profile requires a working MySQL database and your own Google OAuth web client. **Do not send credentials in chat or commit them.**

1. Create a local MySQL database (for example, `brand_impact`) and a user limited to that database. Give it permission to initialize the bundled tables. Use a local test setup, not a public deployment.
2. In your Google Cloud project, enable YouTube Data API v3, configure the consent screen, add your account as a test user as applicable, and add `http://localhost:8080/login/oauth2/code/google` as the OAuth web client redirect URI.
3. Set the server environment variables below. Use a secure, persistent Base64-encoded 32-byte key for `BRAND_TOKEN_KEY`. Keep it outside the project. Changing it invalidates local stored authorization.
4. Run `mvn spring-boot:run -Dspring-boot.run.profiles=live` (PowerShell: quote `"-Dspring-boot.run.profiles=live"`). On the dashboard, choose **Connect YouTube**, approve read-only access, then confirm the channel you own.
5. Verify the first sync against the source. The **Live YouTube data** view shows raw totals, never sample values or a live score. **Sync latest totals** repeats the fetch; the same UTC day is updated rather than duplicated. The live daily sync defaults to 03:00 UTC while the server is running.

| Variable | Meaning |
| --- | --- |
| BRAND_DB_URL | e.g. jdbc:mysql://localhost:3306/brand_impact |
| BRAND_DB_USER / BRAND_DB_PASSWORD | Local MySQL account |
| BRAND_GOOGLE_CLIENT_ID / BRAND_GOOGLE_CLIENT_SECRET | Google web OAuth client |
| BRAND_TOKEN_KEY | Base64-encoded 32-byte encryption key |
| BRAND_SYNC_CRON | Optional Spring six-field schedule, evaluated in UTC |

YouTube lookups use the authenticated channel, uploads playlist, and one batch of video statistics. Missing/hidden counts remain unavailable. Tokens are encrypted at rest. Use **Disconnect and delete data** to revoke authorization and remove the local link and snapshots. The app stores only up to 30 days of raw snapshots in this pilot. In Google's external Testing mode, YouTube refresh tokens can expire after seven days.

## Scoring and launch boundary
Reach, Engagement and Growth weights are 30/40/30. Reach caps at 20%, Engagement caps at 5%, and the demo Growth component averages the two normalized 30-day changes using 5% targets. Missing denominators are not treated as zero. Recommendation rules run against fixture data only and return at most three suggestions. No paid AI or hosting is needed for a local review.

**Live API-derived scoring is disabled.** YouTube must approve the analytics use case before its API stats can feed the Impact Score or its recommendations. See https://developers.google.com/youtube/terms/derived-metrics-policy. Live account sign-in and a real MySQL server must be verified with operator credentials before launch; test data is never represented as real. External OAuth verification, HTTPS deployment, an operator-specific privacy policy and production safeguards are separate launch work.

## Small UX safeguards
Keyboard navigation and visible focus in the platform row, clear missing/stale data, UTC timestamps, duplicate-click prevention, a one-minute successful-sync cooldown, and a deliberate disconnect step. Missing raw counts are not "0". Privacy and connection errors have explicit messages.
