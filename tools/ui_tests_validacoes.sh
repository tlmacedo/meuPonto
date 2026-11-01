#!/usr/bin/env bash
# Roda as validações pendentes que dependem do aparelho (fonte 2.0x a 360dp, teto de 840dp,
# painel com fonte grande, alvos de toque de 48dp e fluidez da transição de chamados).
# Elas mudam a escala de fonte e a densidade do aparelho. Este script protege os dados e o aparelho:
#   1. força parada do app e faz backup de databases/ e files/ (run-as) em build/backups-validacao/;
#   2. guarda fonte/densidade/resolução atuais e as restaura ao final, mesmo com Ctrl+C ou falha;
#   3. confere o PRAGMA user_version antes e depois, quando houver sqlite3 no aparelho.
# Nada é desinstalado: o APK é instalado por cima. Uso: tools/ui_tests_validacoes.sh [serial-do-adb]
set -uo pipefail
cd "$(dirname "$0")/.."
[ "${1:-}" ] && export ANDROID_SERIAL="$1"
PKG=br.com.tlmacedo.meuponto.debug

adb get-state >/dev/null 2>&1 || { echo "Nenhum aparelho conectado (adb)."; exit 1; }

fonte=$(adb shell settings get system font_scale | tr -d '\r')
dens=$(adb shell wm density | tr -d '\r' | sed -n 's/^Override density: //p')
tam=$(adb shell wm size | tr -d '\r' | sed -n 's/^Override size: //p')

restaurar() {
  echo "Restaurando fonte, densidade e resolução do aparelho..."
  if [ -z "$fonte" ] || [ "$fonte" = "null" ]; then adb shell settings delete system font_scale >/dev/null
  else adb shell settings put system font_scale "$fonte" >/dev/null; fi
  if [ -n "$dens" ]; then adb shell wm density "$dens" >/dev/null; else adb shell wm density reset >/dev/null; fi
  if [ -n "$tam" ]; then adb shell wm size "$tam" >/dev/null; else adb shell wm size reset >/dev/null; fi
  adb shell cmd connectivity airplane-mode disable >/dev/null 2>&1 || true
}
trap restaurar EXIT INT TERM

versao_banco() {
  adb shell "run-as $PKG sqlite3 databases/meuponto.db 'PRAGMA user_version;'" 2>/dev/null | tr -d '\r' \
    | grep -E '^[0-9]+$' || echo "indisponível (sem sqlite3 no aparelho)"
}

if adb shell pm list packages | grep -q "package:$PKG\$"; then
  backup="build/backups-validacao/$(date +%Y%m%d_%H%M%S).tar"
  mkdir -p build/backups-validacao
  adb shell am force-stop "$PKG"
  adb exec-out "run-as $PKG tar -cf - databases files" > "$backup"
  if [ ! -s "$backup" ]; then echo "Backup vazio: abortando para não arriscar os dados."; rm -f "$backup"; exit 1; fi
  echo "Backup salvo em $backup ($(du -h "$backup" | cut -f1)). Nunca versione este arquivo."
else
  echo "App debug ainda não instalado: sem dados para copiar."
fi
antes=$(versao_banco)

adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

rc=0
./gradlew :app:assembleDebug :uitests:connectedDebugAndroidTest --console=plain \
  -Pandroid.testInstrumentationRunnerArguments.package=br.com.tlmacedo.meuponto.uitests.validacoes \
  -Pandroid.testInstrumentationRunnerArguments.validacoes=true || rc=$?

dest=build/ui-tests-validacoes
rm -rf "$dest"; mkdir -p "$dest"
adb pull /sdcard/Android/data/br.com.tlmacedo.meuponto.uitests/files/telas/. "$dest" >/dev/null 2>&1 || true
depois=$(versao_banco)
echo "user_version do banco: antes=$antes depois=$depois"
echo "Capturas e métricas em $dest (jank_chamado.txt, fonte2x_*.png, largura_*.png, paineis_*.png, toque_*.png)"
exit $rc
