#!/bin/sh
# Builds the module zip and the signed APK into output/
set -e
cd "$(dirname "$0")"
: "${KEYSTORE_FILE:?set KEYSTORE_FILE (absolute path), KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD}"
(cd webui && npm ci)
cargo xtask build          # builds webui, daemon and module zip
gradle -p android clean assembleRelease
cp android/build/outputs/apk/release/*-release.apk output/Spacewar-Tuner.apk
zip -j "$(ls -t output/*.zip | head -n 1)" output/Spacewar-Tuner.apk
ls -lh output/*.zip output/*.apk
