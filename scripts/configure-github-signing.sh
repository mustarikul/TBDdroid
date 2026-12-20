#!/usr/bin/env bash
set -euo pipefail

repo="mustarikul/TBDdroid"
keystore="${HOME}/.android/debug.keystore"
expected="6F:EC:74:9C:15:B7:DF:E7:12:20:3F:9A:95:74:77:C0:B9:AE:F4:85:7C:E4:EB:F0:AF:A0:DE:4E:B8:47:54:2C"

if [[ ! -f "$keystore" ]]; then
  echo "Signing key not found: $keystore" >&2
  exit 1
fi
keytool -list -v -keystore "$keystore" -storepass android -alias androiddebugkey 2>/dev/null \
  | grep -Fq "$expected" || {
    echo "Signing key does not match the certificate used by the previous build." >&2
    exit 1
  }
gh auth status --hostname github.com >/dev/null
base64 -w 0 "$keystore" | gh secret set TBBDROID_SIGNING_KEYSTORE_BASE64 --repo "$repo"
echo "Configured the update signing key as a private Actions secret for $repo."
