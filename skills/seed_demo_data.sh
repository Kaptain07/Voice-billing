#!/usr/bin/env bash
# Smoke-test the live API: extract -> match -> invoice.
set -euo pipefail
BASE="${1:-http://localhost:8000}"
echo "== extract ==";  curl -s -X POST "$BASE/v1/voice/extract"  -H 'content-type: application/json' -d '{"transcript":"ek kilo aata aur do sabun cash mein"}'
echo; echo "== match =="; curl -s -X POST "$BASE/v1/inventory/match" -H 'content-type: application/json' -d '{"term":"aata"}'
echo; echo "== invoice =="; curl -s -X POST "$BASE/v1/invoices" -H 'content-type: application/json' -d '{"client_uuid":"demo-1","supplier_state":"KA","place_of_supply":"KA","items":[{"name":"Aashirvaad Atta 5kg","hsn":"1101","qty":1,"rate":250,"gst_rate":5},{"name":"Lifebuoy Soap","hsn":"3401","qty":2,"rate":30,"gst_rate":18}]}'
echo
