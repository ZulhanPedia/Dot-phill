#!/data/data/com.termux/files/usr/bin/bash
# ============================================================
# Script Termux untuk Build & Push Dot-phill v2.0.0 (Android 12+)
# Repository: https://github.com/ZulhanPedia/Dot-phill
# ============================================================
set -e

REPO_URL="https://github.com/ZulhanPedia/Dot-phill.git"
BRANCH="main"
PROJECT_DIR="${HOME}/Dot-phill"
ZIP_FILE="${HOME}/storage/downloads/dot-phill-android12-project.zip"
TAG="v2.0.0"

echo "============================================"
echo "  Dot-phill v2.0.0 — Termux Builder"
echo "============================================"
echo "1) Clean unzip & push + tag ke GitHub Actions (Disarankan)"
echo "2) Build APK lokal langsung di Termux"
read -rp "Pilih [1/2]: " MODE

if [ "$MODE" = "2" ]; then
  pkg update -y && pkg install -y openjdk-17 gradle wget unzip git
  ANDROID_HOME="${HOME}/android-sdk"
  CMDLINE_DIR="${ANDROID_HOME}/cmdline-tools/latest"
  if [ ! -d "$CMDLINE_DIR" ]; then
    mkdir -p "${ANDROID_HOME}/cmdline-tools"
    wget -O "${HOME}/cmdline-tools.zip" "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
    unzip -q "${HOME}/cmdline-tools.zip" -d "${ANDROID_HOME}/cmdline-tools"
    mv "${ANDROID_HOME}/cmdline-tools/cmdline-tools" "$CMDLINE_DIR"
    rm -f "${HOME}/cmdline-tools.zip"
  fi
  export ANDROID_HOME ANDROID_SDK_ROOT="$ANDROID_HOME"
  export PATH="$CMDLINE_DIR/bin:$ANDROID_HOME/platform-tools:$PATH"
  yes | sdkmanager --licenses >/dev/null 2>&1 || true
  sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
  rm -rf "$PROJECT_DIR"
  unzip "$ZIP_FILE" -d "$PROJECT_DIR"
  cd "$PROJECT_DIR"
  echo "sdk.dir=$ANDROID_HOME" > local.properties
  gradle assembleDebug --no-daemon --stacktrace
  cp app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/dot-phill.apk
  echo "Selesai! APK tersimpan di /sdcard/Download/dot-phill.apk"
else
  rm -rf "$PROJECT_DIR"
  unzip "$ZIP_FILE" -d "$PROJECT_DIR"
  cd "$PROJECT_DIR"
  git init
  git branch -M "$BRANCH"
  git add .
  git commit -m "Dot-phill ${TAG}: premium obsidian UI, installed apps scanner, live overlay resize, reliable Uji Notif"
  git remote remove origin 2>/dev/null || true
  git remote add origin "$REPO_URL"
  git push -u origin "$BRANCH" --force
  git tag -f "$TAG"
  git push origin "$TAG" --force
  echo "Selesai! Cek build di https://github.com/ZulhanPedia/Dot-phill/actions dan download di Releases."
fi
