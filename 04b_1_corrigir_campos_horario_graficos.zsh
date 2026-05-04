#!/bin/zsh
set -e

echo "============================================================"
echo " MEUPONTO - PATCH 04B.1 - CORRIGIR CAMPOS DE HORÁRIO"
echo "============================================================"

FILE="app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosViewModel.kt"
BACKUP_DIR="backup-graficos-horario-$(date +%Y%m%d-%H%M%S)"

if [[ ! -f "$FILE" ]]; then
  echo "Arquivo não encontrado: $FILE"
  exit 1
fi

mkdir -p "$BACKUP_DIR/$(dirname "$FILE")"
cp "$FILE" "$BACKUP_DIR/$FILE"

echo ""
echo "1) Trocando horaInicio/horaFim por entradaIdeal/saidaIdeal..."

python3 - <<'PY'
from pathlib import Path

path = Path("app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosViewModel.kt")
text = path.read_text()

text = text.replace(
    "resumo.horarioDiaSemana?.horaInicio?.toSecondOfDay()?.div(60)",
    "resumo.horarioDiaSemana?.entradaIdeal?.toSecondOfDay()?.div(60)"
)

text = text.replace(
    "resumo.horarioDiaSemana?.horaFim?.toSecondOfDay()?.div(60)",
    "resumo.horarioDiaSemana?.saidaIdeal?.toSecondOfDay()?.div(60)"
)

path.write_text(text)
PY

echo ""
echo "2) Conferindo trecho alterado..."
grep -n "entradaIdeal\\|saidaIdeal\\|horaInicio\\|horaFim" "$FILE" || true

echo ""
echo "3) Compilando Kotlin..."
./gradlew :app:compileDebugKotlin --stacktrace

echo ""
echo "4) Build completo..."
./gradlew :app:assembleDebug --stacktrace

echo ""
echo "============================================================"
echo " PATCH 04B.1 FINALIZADO COM SUCESSO"
echo " Backup em: $BACKUP_DIR"
echo "============================================================"
