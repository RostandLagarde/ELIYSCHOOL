#!/usr/bin/env bash
# Builds ELIYSCHOOL-server-N.zip: the full site for cPanel (upload to the subdomain folder and Extract).
# Usage: tools/make_server_package.sh <curriculum.json> <app.apk> <out.zip>
set -euo pipefail
json="$1"; apk="$2"; out="$3"
tmp=$(mktemp -d)
cp -r server/public/. "$tmp/"
rm -f "$tmp/lib/config.php"
cp "$json" "$tmp/data/curriculum.json"
mkdir -p "$tmp/downloads"
cp "$apk" "$tmp/downloads/ELIYSCHOOL.apk"
rm -f "$out"
(cd "$tmp" && zip -qr9 - .) > "$out"
rm -rf "$tmp"
echo "server package: $out"
