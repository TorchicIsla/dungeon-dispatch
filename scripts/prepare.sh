#!/usr/bin/env bash
# Fetches the pinned runtime and puts this app's files and patches on top of it.
# Usage: scripts/prepare.sh [folder]    (default: work/source)
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT=$PWD; source upstream.env
OUT=${1:-work/source}
rm -rf "$OUT"; mkdir -p "$OUT"
git -C "$OUT" init -q
if ! git -C "$OUT" fetch -q --depth 1 "$UPSTREAM_REPO" "$UPSTREAM_COMMIT"; then
  echo "GitHub did not answer; trying the project's mirror"
  git -C "$OUT" fetch -q --depth 1 "$UPSTREAM_MIRROR" "$UPSTREAM_COMMIT"
fi
git -C "$OUT" checkout -q FETCH_HEAD
[ "$(git -C "$OUT" rev-parse HEAD)" = "$UPSTREAM_COMMIT" ] || { echo "Wrong runtime commit"; exit 1; }
for p in "$ROOT"/patches/*.patch; do echo "Applying $(basename "$p")"; git -C "$OUT" apply --check "$p"; git -C "$OUT" apply "$p"; done
find "$OUT" -maxdepth 1 -type l -name '*.md' -delete   # links to the contributor guide; not part of the app
cp -R overlay/. "$OUT/"
echo "Source ready in $OUT"
