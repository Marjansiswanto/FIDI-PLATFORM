#!/data/data/com.termux/files/usr/bin/bash
# Read-only preflight for FIDI-SCIE WiFi Radar Map reconstruction.
# Does not read keystore contents, request passwords, or modify project/device state.
set -u
printf '%s\n' '=== FIDI-SCIE v5.4.0 Termux Preflight (READ ONLY) ==='
printf '\n%s\n' '[1] Runtime'
if command -v java >/dev/null 2>&1; then java -version 2>&1 | head -n 3; else echo 'Java: NOT FOUND'; fi
if command -v javac >/dev/null 2>&1; then javac -version 2>&1; else echo 'Javac: NOT FOUND'; fi
if command -v gradle >/dev/null 2>&1; then gradle --version 2>&1 | head -n 12; else echo 'Gradle: NOT FOUND'; fi
printf '\n%s\n' '[2] Android SDK'
printf 'ANDROID_HOME=%s\n' "${ANDROID_HOME:-<unset>}"
printf 'ANDROID_SDK_ROOT=%s\n' "${ANDROID_SDK_ROOT:-<unset>}"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -n "$SDK" ] && [ -d "$SDK" ]; then
  echo "SDK directory: FOUND ($SDK)"
  [ -d "$SDK/platform-tools" ] && echo 'platform-tools: FOUND' || echo 'platform-tools: NOT FOUND'
  [ -d "$SDK/platforms" ] && { echo 'platforms: FOUND'; find "$SDK/platforms" -mindepth 1 -maxdepth 1 -type d -printf '  %f\n' 2>/dev/null | sort; } || echo 'platforms: NOT FOUND'
  [ -d "$SDK/build-tools" ] && { echo 'build-tools: FOUND'; find "$SDK/build-tools" -mindepth 1 -maxdepth 1 -type d -printf '  %f\n' 2>/dev/null | sort; } || echo 'build-tools: NOT FOUND'
else
  echo 'SDK directory: NOT FOUND / SDK environment not configured'
fi
printf '\n%s\n' '[3] Project files'
printf 'Current directory: %s\n' "$PWD"
[ -f settings.gradle ] && echo 'settings.gradle: FOUND' || echo 'settings.gradle: NOT FOUND'
[ -f app/build.gradle ] && echo 'app/build.gradle: FOUND' || echo 'app/build.gradle: NOT FOUND'
[ -f app/src/main/assets/map.html ] && echo 'map.html: FOUND' || echo 'map.html: NOT FOUND'
printf '\n%s\n' '[4] Keystore inventory (paths and file metadata only; no contents read)'
found=0
while IFS= read -r -d '' f; do
  found=1
  ls -lh -- "$f" 2>/dev/null || stat "$f" 2>/dev/null
 done < <(find "$HOME" -type f \( -iname '*.jks' -o -iname '*.keystore' \) -print0 2>/dev/null)
[ "$found" -eq 1 ] || echo 'No .jks/.keystore file found under HOME (may be elsewhere or use another format).'
printf '\n%s\n' '[5] Signing safety'
echo 'No keystore was opened. No password, alias, private key, or signing configuration was printed.'
echo 'Do not upload keystore files to chat, GitHub, or the source ZIP.'
printf '\n%s\n' '=== END PREFLIGHT ==='
