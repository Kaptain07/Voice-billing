"""Non-secret Supabase config. Project ref + URLs are NOT secrets.

Secrets (DATABASE_URL, keys) are read from environment variables only — never hardcoded.
"""
import os

# Non-secret, safe to commit
SUPABASE_PROJECT_REF = "aetsjxworwlvfelrutym"
SUPABASE_URL = os.getenv("SUPABASE_URL", "https://aetsjxworwlvfelrutym.supabase.co")
JWKS_URL = f"{SUPABASE_URL}/auth/v1/.well-known/jwks.json"

# Secrets — provided at runtime via env (see RUN_LIVE.md). Empty by default.
SUPABASE_ANON_KEY = os.getenv("SUPABASE_ANON_KEY", "")
SUPABASE_SERVICE_ROLE_KEY = os.getenv("SUPABASE_SERVICE_ROLE_KEY", "")
DATABASE_URL = os.getenv("DATABASE_URL", "")
