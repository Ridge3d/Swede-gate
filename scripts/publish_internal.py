"""Publish only to the configured internal phone and Wear OS testing tracks.
Run after initial Play Console setup; credentials are supplied as an environment secret.
"""
import json
import os
from pathlib import Path
from urllib.parse import quote
from google.oauth2 import service_account
from google.auth.transport.requests import AuthorizedSession

PACKAGE = "com.apillc.swedegate"
BASE = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE}"
UPLOAD = f"https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PACKAGE}"
ARTIFACTS = [
    ("internal", Path("phone/build/outputs/bundle/release/phone-release.aab")),
    ("wear:internal", Path("watch/build/outputs/bundle/release/watch-release.aab")),
]

def main():
    assert all(p.is_file() for _, p in ARTIFACTS), "Build both release bundles first."
    credentials = service_account.Credentials.from_service_account_info(
        json.loads(os.environ["PLAY_SERVICE_ACCOUNT_JSON"]),
        scopes=["https://www.googleapis.com/auth/androidpublisher"],
    )
    with AuthorizedSession(credentials) as session:
        def call(method, url, **kw):
            r = session.request(method, url, timeout=180, **kw)
            if not r.ok:
                # Never print secrets or raw HTTP bodies.
                raise RuntimeError(f"Play API {method} failed with HTTP {r.status_code}")
            return r.json() if r.content else {}
        edit = call("POST", f"{BASE}/edits", json={})["id"]
        edit_url = f"{BASE}/edits/{edit}"
        try:
            # Check both private tracks exist before uploading.
            for track, _ in ARTIFACTS:
                call("GET", f"{edit_url}/tracks/{quote(track, safe='')}")
            versions = []
            for track, path in ARTIFACTS:
                with path.open("rb") as bundle:
                    result = call("POST", f"{UPLOAD}/edits/{edit}/bundles",
                                  params={"uploadType": "media"},
                                  headers={"Content-Type": "application/octet-stream"}, data=bundle)
                version = str(result["versionCode"])
                versions.append(version)
                call("PUT", f"{edit_url}/tracks/{quote(track, safe='')}",
                     json={"track": track, "releases": [{
                         "name": f"Swede Gate {version}",
                         "versionCodes": [version], "status": "completed"
                     }]})
            if len(set(versions)) != 2:
                raise RuntimeError("Phone and watch version codes must differ")
            call("POST", f"{edit_url}:validate")
            call("POST", f"{edit_url}:commit")
        except Exception:
            # An uncommitted edit never intentionally changes live tracks.
            try:
                call("DELETE", edit_url)
            except Exception:
                pass
            raise
    print("Submitted phone and watch bundles to private internal tracks.")

if __name__ == "__main__":
    main()
