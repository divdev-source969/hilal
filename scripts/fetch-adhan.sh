#!/usr/bin/env bash
# Downloads the adhan sounds listed in adhan-sources.txt into res/raw, so they get packed into the APK.
# A blank or failing link keeps the placeholder that is already in the repo; the build never fails here.
set -u
RAW="app/src/main/res/raw"
while read -r name url _; do
  case "$name" in ""|\#*) continue ;; esac
  if [ -z "${url:-}" ]; then
    echo "[adhan] $name: no link, keeping placeholder"
    continue
  fi
  tmp="$(mktemp)"
  if curl -fsSL --max-time 90 -o "$tmp" "$url" && [ "$(stat -c%s "$tmp")" -gt 20000 ]; then
    mv "$tmp" "$RAW/$name.mp3"
    echo "[adhan] $name: downloaded $(stat -c%s "$RAW/$name.mp3") bytes"
  else
    rm -f "$tmp"
    echo "::warning::[adhan] $name: download failed or too small, keeping placeholder"
  fi
done < adhan-sources.txt
exit 0
