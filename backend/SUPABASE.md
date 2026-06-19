# Supabase Setup — make the REAL backend work (not just local)

Local tests pass because the backend falls back to SQLite. The **real** deployment needs a
correct Postgres connection string. The usual reason "real one fails" is a wrong/missing
`DATABASE_URL`, the wrong port, or missing SSL. Follow this exactly.

## 1. Get the connection string
Supabase Dashboard -> your project -> **Settings -> Database -> Connection string -> URI**.

There are two correct options:

**A) Session pooler (recommended for a long-running server / container):** port **5432**
```
postgresql://postgres.<project-ref>:<PASSWORD>@aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require
```

**B) Transaction pooler (recommended for serverless / many short connections):** port **6543**
```
postgresql://postgres.<project-ref>:<PASSWORD>@aws-0-<region>.pooler.supabase.com:6543/postgres?sslmode=require
```

The old direct host `db.<project-ref>.supabase.co:5432` often fails from cloud hosts because it
is IPv6-only on the free tier. **Prefer the pooler hostnames above.**

## 2. Set it (do NOT commit secrets)
```bash
export DATABASE_URL='postgresql://postgres.<ref>:<PASSWORD>@aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require'
```
Or in `infra/docker-compose.yml`, set `backend.environment.DATABASE_URL`.
For GitLab CI, add it as a masked CI/CD variable.

The backend rewrites `postgresql://` -> `postgresql+psycopg://` automatically, so paste the
standard URI as-is.

## 3. Common failures and fixes
| Symptom | Cause | Fix |
|---|---|---|
| `could not translate host name` / timeout | using direct `db.*` host (IPv6-only) | use the **pooler** hostname |
| `password authentication failed` | wrong password or URL-unescaped special chars | reset DB password; URL-encode special chars |
| `SSL connection required` | missing sslmode | append `?sslmode=require` |
| works locally, fails deployed | env var not set in the deploy target | set DATABASE_URL in the host/CI, not just your shell |
| `too many connections` | free tier limit | use transaction pooler (6543) + small pool |

## 4. Verify
```bash
cd backend
pip install -r requirements.txt
DATABASE_URL='...pooler...:5432/postgres?sslmode=require' uvicorn app.main:app --reload
# then:
curl -s -X POST localhost:8000/v1/invoices -H 'content-type: application/json' \
  -d '{"client_uuid":"sb-1","items":[{"name":"Atta","hsn":"1101","qty":1,"rate":250,"gst_rate":5}]}'
curl -s localhost:8000/v1/invoices/sb-1   # should return the SAME invoice after restart
```
Tables (`businesses`, `products`, `invoices`, `invoice_items`, `payments`, `voice_logs`) are
auto-created on startup. Check them in Supabase -> Table editor.

## 5. What I need from you to finish wiring
- The **pooler `DATABASE_URL`** (set as a CI/CD variable or paste it so I can confirm the format).
- Optionally the **anon key** if you want app-side Supabase Auth (I2) next.
