#!/usr/bin/env bash
# Fails unless each APK given is signed with Nebula's release key, and no other
# (nebula/release-key.sha256).
set -euo pipefail

expected=$(tr -d '[:space:]' < "$(dirname "$0")/../../nebula/release-key.sha256")
apksigner=$(ls "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)

for apk in "$@"; do
  # apksigner fails by itself on an APK with no valid signature.
  certificates=$("$apksigner" verify --print-certs "$apk")
  found=$(sed -n 's/.*certificate SHA-256 digest: //p' <<< "$certificates" | sort -u)
  if [[ "$found" != "$expected" ]]; then
    echo "::error::$apk is signed with ${found:-no key}, not Nebula's release key $expected"
    exit 1
  fi
  echo "$apk is signed with Nebula's release key"
done
