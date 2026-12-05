#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 HexRelic
"""Refreshes the copy of Google's attestation revocation list bundled with the verifier.

Downloads https://android.googleapis.com/attestation/status on the developer's computer,
checks that it has the documented shape, and writes it unchanged to
core/src/main/resources/attestation_status.json, with the list's date (from the server's
Last-Modified header) in attestation_status.date. Run it before each release; the app itself
never contacts Google.

Usage: python3 tools/update_attestation_status.py
"""
import email.utils, json, os, sys, urllib.request

URL = "https://android.googleapis.com/attestation/status"
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "core", "src", "main", "resources")

with urllib.request.urlopen(URL, timeout=60) as r:
    body = r.read()
    modified = r.headers.get("Last-Modified")

entries = json.loads(body).get("entries")
if not isinstance(entries, dict) or len(entries) < 100:
    sys.exit("unexpected content: no 'entries' object, or far fewer entries than expected")
for serial, e in entries.items():
    if not serial or any(c not in "0123456789abcdef" for c in serial) or not isinstance(e, dict) or "status" not in e:
        sys.exit(f"unexpected entry: {serial!r}")
if not modified:
    sys.exit("the server sent no Last-Modified date")
date = email.utils.parsedate_to_datetime(modified).strftime("%Y-%m-%d")

with open(os.path.join(RES, "attestation_status.json"), "wb") as f:
    f.write(body)
with open(os.path.join(RES, "attestation_status.date"), "w") as f:
    f.write(date + "\n")
print(f"Revocation list of {date}: {len(entries)} entries")
