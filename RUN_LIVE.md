# Run VoiceGST LIVE (simple version)

You test now; rotate keys later. Here is the whole thing in 3 steps.

## Step 1 — get the right connection string
In Supabase: **Settings -> Database -> Connection string -> Session pooler** (NOT "direct").
Copy the URI. It looks like:
```
postgresql://postgres.aetsjxworwlvfelrutym:YOUR-PASSWORD@aws-0-<region>.pooler.supabase.com:5432/postgres
```
Add `?sslmode=require` at the end.

> Why the pooler and not the host Supabase showed you first: the `db.aetsjxworwlvfelrutym.supabase.co`
> host is IPv6-only on the free plan, which is why "the real one fails". The pooler host works everywhere.
>
> Your password has `/` and `@` in it. Those break URLs. Either reset to a simpler password now,
> or URL-encode them: `/` -> `%2F`, `@` -> `%40`.

## Step 2 — run it (one command)
```bash
export DATABASE_URL='postgresql://postgres.aetsjxworwlvfelrutym:YOUR-PASSWORD@aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require'
bash skills/run_live.sh
```
The backend creates all tables automatically on first start. Open http://localhost:8000/docs

## Step 3 — prove it persists in Supabase
```bash
curl -s -X POST localhost:8000/v1/invoices -H 'content-type: application/json' \
  -d '{"client_uuid":"live-1","items":[{"name":"Atta","hsn":"1101","qty":1,"rate":250,"gst_rate":5}]}'
```
Then open Supabase -> **Table editor** -> `invoices`. Your invoice is there. Restart the server,
GET it again — it survives. That is "live".

## Where your secrets live
- They live ONLY in your terminal session (the `export` line) or your host's env settings.
- They are NEVER in this git repo. I did not commit them.
- The repo only contains the non-secret project URL + ref (`backend/app/config.py`).

## At the end of testing (rotate)
When you finish testing, in Supabase:
1. Settings -> Database -> **Reset database password**.
2. Settings -> API -> rotate **anon**, **service_role**, and **JWT** keys.
Then set the new `DATABASE_URL` and re-run. Nothing in the repo needs to change.
