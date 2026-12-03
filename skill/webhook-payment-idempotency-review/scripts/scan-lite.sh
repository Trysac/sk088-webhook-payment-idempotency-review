#!/bin/sh
# Lite scan: SK088-R01, SK088-R04 and SK088-R05 on Kotlin/Java sources. Reads files only.
if [ "$#" -ne 1 ]; then
  echo "usage: scan-lite.sh <path>" >&2
  exit 2
fi
path="$1"
if [ ! -e "$path" ]; then
  echo "scan-lite.sh: path not found" >&2
  exit 2
fi
here=$(dirname "$0")
out=$(find "$path" -type f \( -name '*.kt' -o -name '*.java' \) ! -path '*/build/*' ! -path '*/.git/*' | sort | while read -r file; do
  awk -v file="$file" -f "$here/lite.awk" "$file"
done)
if [ -n "$out" ]; then
  printf '%s\n' "$out"
  exit 1
fi
exit 0
