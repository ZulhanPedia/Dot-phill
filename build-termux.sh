#!/data/data/com.termux/files/usr/bin/bash
# ============================================================
# Script Termux untuk Build & Push Dot-phill (Android 12+)
# Repository: https://github.com/ZulhanPedia/Dot-phill
# ============================================================
set -e

GREEN="\033[0;32m"
CYAN="\033[0;36m"
YELLOW="\033[1;33m"
RED="\033[0;31m"
NC="\033[0m"

REPO_URL="https://github.com/ZulhanPedia/Dot-phill.git"
BRANCH="main"
PROJECT_DIR="${HOME}/dot-phill"
APK_OUT="/sdcard/Download/dot-phill.apk"

echo -e "${CYAN}============================================${NC}"
echo -e "${CYAN}   Dot-phill — Builder Termux & GitHub     ${NC}"
echo -e "${CYAN}============================================${NC}"
echo ""
echo "Pilih metode build APK:"
echo "  1) Push ke GitHub Actions (Direkomendasikan — ringan & cepat)"
echo "  2) Build APK Lokal langsung di Termux (butuh ~2–3 GB ruang)"
echo "  3) Siapkan / Sinkronkan folder proyek dari /sdcard/Download"
echo ""
read -rp "Masukkan pilihan [1/2/3]: " MODE

install_base_pkgs() {
  echo -e "${YELLOW}[*] Memperbarui paket Termux...${NC}"
  pkg update -y && pkg upgrade -y
  pkg install -y git unzip zip curl wget
}

sync_from_download() {
  ZIP_FILE=$(ls -t /sdcard/Download/*dot-phill*.zip /sdcard/Download/*dotphill*.zip 2>/dev/null | head -n 1 || true)
  if [ -n "$ZIP_FILE" ]; then
    echo -e "${GREEN}[+] Ditemukan arsip proyek: $ZIP_FILE${NC}"
    mkdir -p "$PROJECT_DIR"
    unzip -o "$ZIP_FILE" -d "$PROJECT_DIR"
    echo -e "${GREEN}[+] Berhasil diekstrak ke $PROJECT_DIR${NC}"
  else
    echo -e "${YELLOW}[!] Tidak ada file dot-phill*.zip di /sdcard/Download.${NC}"
    echo "    Pastikan izin penyimpanan Termux aktif (termux-setup-storage)"
    echo "    dan Anda sudah mengunduh ZIP proyek dari Dot-phill Studio."
  fi
}

push_to_github() {
  install_base_pkgs
  termux-setup-storage || true
  if [ ! -d "$PROJECT_DIR" ]; then
    sync_from_download
  fi
  if [ ! -f "$PROJECT_DIR/settings.gradle.kts" ]; then
    echo -e "${RED}[!] Folder $PROJECT_DIR tidak berisi proyek Android.${NC}"
    exit 1
  fi

  cd "$PROJECT_DIR"
  if [ ! -d ".git" ]; then
    git init
    git branch -M "$BRANCH"
  fi

  if [ -z "$(git config user.name || true)" ]; then
    read -rp "Nama Git (mis. ZulhanPedia): " GIT_NAME
    git config user.name "${GIT_NAME:-ZulhanPedia}"
  fi
  if [ -z "$(git config user.email || true)" ]; then
    read -rp "Email GitHub Anda: " GIT_EMAIL
    git config user.email "${GIT_EMAIL:-user@users.noreply.github.com}"
  fi

  if git remote get-url origin >/dev/null 2>&1; then
    git remote set-url origin "$REPO_URL"
  else
    git remote add origin "$REPO_URL"
  fi

  git add .
  COMMIT_MSG="feat(dot-phill): update overlay pill, reply/mute & spectrum ($(date '+%Y-%m-%d %H:%M'))"
  git commit -m "$COMMIT_MSG" || echo -e "${YELLOW}[*] Tidak ada perubahan baru untuk di-commit.${NC}"

  echo ""
  echo -e "${CYAN}[*] Mengirim kode ke $REPO_URL (branch: $BRANCH)...${NC}"
  echo -e "${YELLOW}Catatan: Gunakan GitHub Personal Access Token (PAT) sebagai password jika diminta.${NC}"
  git push -u origin "$BRANCH" --force

  echo ""
  echo -e "${GREEN}[OK] Push selesai!${NC}"
  echo "Buka halaman GitHub Actions untuk mengunduh APK:"
  echo "  https://github.com/ZulhanPedia/Dot-phill/actions"
  echo "Tunggu proses 'Build Dot-phill APK' selesai (~2–4 menit), lalu unduh di bagian Artifacts."
}

build_local_termux() {
  install_base_pkgs
  termux-setup-storage || true
  echo -e "${YELLOW}[*] Memasang JDK 17 dan Gradle di Termux...${NC}"
  pkg install -y openjdk-17 gradle

  ANDROID_HOME="${HOME}/android-sdk"
  CMDLINE_DIR="${ANDROID_HOME}/cmdline-tools/latest"

  if [ ! -d "$CMDLINE_DIR" ]; then
    echo -e "${YELLOW}[*] Mengunduh Android Command-Line Tools...${NC}"
    mkdir -p "${ANDROID_HOME}/cmdline-tools"
    cd "${HOME}"
    wget -O cmdline-tools.zip "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
    unzip -q cmdline-tools.zip -d "${ANDROID_HOME}/cmdline-tools"
    mv "${ANDROID_HOME}/cmdline-tools/cmdline-tools" "$CMDLINE_DIR"
    rm -f cmdline-tools.zip
  fi

  export JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(which java)")")")"
  export ANDROID_SDK_ROOT="$ANDROID_HOME"
  export ANDROID_HOME="$ANDROID_HOME"
  export PATH="$CMDLINE_DIR/bin:$ANDROID_HOME/platform-tools:$PATH"

  echo -e "${YELLOW}[*] Memasang Android SDK 35 & Build-Tools...${NC}"
  yes | sdkmanager --licenses >/dev/null 2>&1 || true
  sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"

  if [ ! -d "$PROJECT_DIR" ]; then
    sync_from_download
  fi

  cd "$PROJECT_DIR"
  echo "sdk.dir=$ANDROID_HOME" > local.properties

  echo -e "${CYAN}[*] Memulai build APK Dot-phill (debug)...${NC}"
  gradle assembleDebug --no-daemon --stacktrace

  BUILT_APK="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"
  if [ -f "$BUILT_APK" ]; then
    cp "$BUILT_APK" "$APK_OUT"
    echo -e "${GREEN}[OK] APK berhasil dibuat!${NC}"
    echo "File tersimpan di: $APK_OUT"
  else
    echo -e "${RED}[!] APK tidak ditemukan. Periksa pesan error Gradle di atas.${NC}"
    exit 1
  fi
}

case "$MODE" in
  1) push_to_github ;;
  2) build_local_termux ;;
  3) termux-setup-storage || true; sync_from_download ;;
  *) echo -e "${RED}Pilihan tidak valid.${NC}"; exit 1 ;;
esac
