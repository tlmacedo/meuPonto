#!/usr/bin/env bash
# Roda os testes de interface (UI Automator) no aparelho conectado por USB e
# baixa as capturas de tela para build/ui-tests-telas/.
# Uso: tools/ui_tests.sh [serial-do-adb]
set -euo pipefail
cd "$(dirname "$0")/.."
[ "${1:-}" ] && export ANDROID_SERIAL="$1"

adb get-state >/dev/null 2>&1 || { echo "Nenhum aparelho conectado (adb)."; exit 1; }
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

rc=0
./gradlew :app:assembleDebug :uitests:connectedDebugAndroidTest --console=plain || rc=$?

dest=build/ui-tests-telas
rm -rf "$dest"; mkdir -p "$dest"
adb pull /sdcard/Android/data/br.com.tlmacedo.meuponto.uitests/files/telas/. "$dest" >/dev/null 2>&1 || true
echo "Capturas em $dest"
exit $rc
