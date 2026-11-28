# LifeFlow Blood Bank (full stack)

```
frontend/   plain HTML + CSS + JS (responsive, scroll roadmap, text reveal, skeleton loading)
backend/    Java 17 + Spring Boot + MongoDB Atlas (REST API)
```

## 1. MongoDB Atlas
1. Create a free cluster, then **Database Access** -> add a user (username + password).
2. **Network Access** -> add your IP (or `0.0.0.0/0` for testing only).
3. **Connect -> Drivers** -> copy the `mongodb+srv://...` string and put your database name before the `?`:
   `mongodb+srv://USER:PASS@cluster0.xxxxx.mongodb.net/bloodbank?retryWrites=true&w=majority`
   If the password has special characters (`@ : / ?`) URL-encode them.

## 2. Run the backend
Needs JDK 17+ and Maven.

```bash
cd backend
export MONGODB_URI="mongodb+srv://USER:PASS@cluster0.xxxxx.mongodb.net/bloodbank?retryWrites=true&w=majority"
export ADMIN_USER=admin
export ADMIN_PASS="choose-a-strong-password"      # no default - login is disabled until you set it
mvn spring-boot:run
```
Windows PowerShell: `$env:MONGODB_URI="..."` instead of `export`.
API runs on http://localhost:8080 . Quick check: http://localhost:8080/api/stock

First start seeds the 8 blood groups with sample units. Use `SEED_DEMO=false` for zero stock.

## 3. Run the frontend
Open the `frontend` folder with VS Code **Live Server** (port 5500) - do not double-click the html files
(`file://` origins are blocked by CORS).
If you serve it from another URL, add that origin to `CORS_ORIGINS` and, if the API is not on
`localhost:8080`, change `API_BASE` at the top of `frontend/app.js`.

## API summary
| Method | Path | Who |
|---|---|---|
| GET | /api/stats, /api/stock, /api/donors | public (donor list = screened donors, no phone/email) |
| POST | /api/donors, /api/requests | public (validated) |
| POST | /api/auth/login, /api/auth/logout | admin |
| GET | /api/admin/summary, /requests, /donors/pending | admin token |
| PATCH | /api/admin/requests/{id}/approve or /reject, /donors/{id}/screen | admin token |
| PUT | /api/admin/stock/{group} | admin token |

Approving a request subtracts the units from stock atomically; it fails with a clear message if stock is short.

## Notes / limits
- Admin sessions are in-memory tokens (lost on restart). For a production system use Spring Security + JWT and hashed passwords.
- No rate limiting on login yet.
- Bump the Spring Boot version in `backend/pom.xml` to the latest release before you submit/deploy.
- I could not compile the Java here (no Maven/internet in my sandbox), so run `mvn spring-boot:run` once and send me any error text.
