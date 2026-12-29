#!/bin/sh
# Run ONCE. Keep release.jks and its password safe and out of git:
# updates can only be installed over an APK signed with the same key.
set -e
keytool -genkeypair -v -keystore release.jks -alias spacewar -keyalg RSA -keysize 4096 -validity 10000
echo "Base64 for the KEYSTORE_BASE64 GitHub secret:"; base64 -w0 release.jks; echo
