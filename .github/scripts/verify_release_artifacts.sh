#!/usr/bin/env bash
set -euo pipefail

apk_source=app/build/outputs/apk/play/release/app-play-release.apk
aab_source=app/build/outputs/bundle/playRelease/app-play-release.aab
huawei_apk_source=app/build/outputs/apk/huawei/release/app-huawei-release.apk
if [ ! -f "$apk_source" ] || [ ! -f "$aab_source" ] || [ ! -f "$huawei_apk_source" ]; then
  echo "::error::Expected Play APK/AAB or Huawei APK was not produced."
  find app/build/outputs -type f \( -name '*.apk' -o -name '*.aab' \) -print || true
  exit 1
fi

mkdir -p out
cp "$apk_source" "out/SongLib_${VERSION_NAME}.apk"
cp "$aab_source" "out/SongLib_${VERSION_NAME}.aab"
cp "$huawei_apk_source" "out/SongLib_Huawei_${VERSION_NAME}.apk"
build_tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n1)
"$build_tools/apksigner" verify --verbose --print-certs \
  "out/SongLib_${VERSION_NAME}.apk" > apksigner.txt
apk_sha256=$(grep -m1 'certificate SHA-256 digest' apksigner.txt \
  | awk '{print $NF}' | tr -d ':' | tr 'A-F' 'a-f')
aab_sha256=$(keytool -printcert -jarfile "out/SongLib_${VERSION_NAME}.aab" \
  | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' \
  | head -n1 | tr -d ':' | tr 'A-F' 'a-f')
"$build_tools/apksigner" verify --verbose --print-certs \
  "out/SongLib_Huawei_${VERSION_NAME}.apk" > huawei-apksigner.txt
huawei_apk_sha256=$(grep -m1 'certificate SHA-256 digest' huawei-apksigner.txt \
  | awk '{print $NF}' | tr -d ':' | tr 'A-F' 'a-f')
if [ "$apk_sha256" != "$EXPECTED_SHA256" ] || [ "$aab_sha256" != "$EXPECTED_SHA256" ] \
    || [ "$huawei_apk_sha256" != "$EXPECTED_SHA256" ]; then
  echo "::error::A release package is not signed with the configured upload key."
  exit 1
fi
jarsigner -verify "out/SongLib_${VERSION_NAME}.aab" >/dev/null

badging=$("$build_tools/aapt2" dump badging "out/SongLib_${VERSION_NAME}.apk" \
  | grep -m1 '^package:')
package_name=$(sed -nE "s/^package: name='([^']*)'.*/\1/p" <<< "$badging")
apk_version=$(sed -nE "s/.* versionName='([^']*)'.*/\1/p" <<< "$badging")
apk_code=$(sed -nE "s/.* versionCode='([^']*)'.*/\1/p" <<< "$badging")
if [ "$package_name" != 'com.songlib' ] || [ "$apk_version" != "$VERSION_NAME" ] \
    || [ "$apk_code" != "$VERSION_CODE" ]; then
  echo "::error::APK metadata does not match app/build.gradle.kts."
  echo "Found $package_name $apk_version ($apk_code)."
  exit 1
fi

huawei_badging=$("$build_tools/aapt2" dump badging "out/SongLib_Huawei_${VERSION_NAME}.apk" \
  | grep -m1 '^package:')
huawei_package_name=$(sed -nE "s/^package: name='([^']*)'.*/\1/p" <<< "$huawei_badging")
huawei_apk_version=$(sed -nE "s/.* versionName='([^']*)'.*/\1/p" <<< "$huawei_badging")
huawei_apk_code=$(sed -nE "s/.* versionCode='([^']*)'.*/\1/p" <<< "$huawei_badging")
if [ "$huawei_package_name" != 'com.songlib' ] || [ "$huawei_apk_version" != "$VERSION_NAME" ] \
    || [ "$huawei_apk_code" != "$VERSION_CODE" ]; then
  echo "::error::Huawei APK metadata does not match app/build.gradle.kts."
  echo "Found $huawei_package_name $huawei_apk_version ($huawei_apk_code)."
  exit 1
fi

{
  echo "package=$package_name"
  echo "versionName=$apk_version"
  echo "versionCode=$apk_code"
  echo "signingCertSha256=$apk_sha256"
} > "out/SongLib_${VERSION_NAME}.apk.info.txt"
echo "Verified SongLib $apk_version ($apk_code), signed with $apk_sha256." \
  >> "$GITHUB_STEP_SUMMARY"
