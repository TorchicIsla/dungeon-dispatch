#!/usr/bin/env bash
# Packs the complete source of an APK (GPL-3.0): the runtime with this app's changes, plus this repository.
# The runtime's contributor guides and tests are left out: the build does not use them. Attach it to every release beside the APK.
set -euo pipefail
cd "$(dirname "$0")/.."
source upstream.env
mkdir -p out
tar --exclude=.git --exclude=build --exclude=obj --exclude=.gradle --exclude='android/app/out' --exclude='.cxx' \
    --exclude=work/source/.github --exclude=work/source/AGENTS.md --exclude=work/source/CONTRIBUTING.md \
    --exclude=work/source/peanuts/tests --exclude=work/source/dm/tools/tests \
    --exclude=work/source/peanuts/scripts/check-publish.sh --exclude=work/source/peanuts/scripts/install-hooks.sh \
    --exclude=work/source/peanuts-docs/README.md --exclude=work/source/peanuts-docs/STYLE.md \
    --exclude=work/source/peanuts-docs/project/credits -czf "out/DungeonDispatch-$APP_VERSION-source.tar.gz" \
    work/source overlay patches scripts .github upstream.env README.md NOTICE LICENSE
ls -lh out
