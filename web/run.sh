#!/bin/sh
# Starts the community building app for this machine only: http://127.0.0.1:8000
cd "$(dirname "$0")" || exit 1
[ -d .venv ] || { python3 -m venv .venv && .venv/bin/pip install -q -r requirements.txt; } || exit 1
exec .venv/bin/uvicorn app:app --host 127.0.0.1 --port "${PORT:-8000}"
