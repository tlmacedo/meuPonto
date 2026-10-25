#!/usr/bin/env bash

# -------------------------------------------------
# check_tamanho_arquivos.sh - Barra arquivos .kt de presentation/ acima do limite de linhas.
# Uso: tools/check_tamanho_arquivos.sh           -> confere contra tools/tamanho_allowlist.txt
#      tools/check_tamanho_arquivos.sh --gerar   -> regrava a allowlist com o estado atual
# Ambiente: LIMITE_LINHAS (padrão 500) define o teto por arquivo.
# Regras: arquivo acima do limite fora da allowlist falha; arquivo da allowlist que
# cresceu falha; os que diminuíram (ou sumiram) só geram aviso para reduzir a allowlist.
# -------------------------------------------------
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

BASE="app/src/main/java/br/com/tlmacedo/meuponto/presentation"
ALLOW="tools/tamanho_allowlist.txt"
LIMITE="${LIMITE_LINHAS:-500}"

# Saída: "caminho/relativo.kt:linhas" só dos arquivos acima do limite
contar() {
  find "$BASE" -type f -name '*.kt' | LC_ALL=C sort | while IFS= read -r f; do
    n="$(wc -l < "$f" | tr -d ' ')"
    if [ "$n" -gt "$LIMITE" ]; then
      echo "${f#"$BASE"/}:$n"
    fi
  done
}

atual="$(contar)"

if [ "${1:-}" = "--gerar" ]; then
  printf '%s\n' "$atual" > "$ALLOW"
  echo "Allowlist gerada: $(grep -c . "$ALLOW" || true) arquivos acima de $LIMITE linhas."
  exit 0
fi

if [ ! -f "$ALLOW" ]; then
  echo "Falta $ALLOW. Rode: tools/check_tamanho_arquivos.sh --gerar" >&2
  exit 2
fi

falhou=0

# (a) e (b): arquivos atuais acima do limite
while IFS=: read -r arquivo n; do
  [ -z "$arquivo" ] && continue
  gravado="$(awk -F: -v a="$arquivo" '$1==a {print $2; exit}' "$ALLOW")"
  if [ -z "$gravado" ]; then
    echo "FALHA: $arquivo tem $n linhas (limite $LIMITE) e não está na allowlist. Divida o arquivo." >&2
    falhou=1
  elif [ "$n" -gt "$gravado" ]; then
    echo "FALHA: $arquivo cresceu para $n linhas (allowlist $gravado). Extraia código em vez de crescer." >&2
    falhou=1
  elif [ "$n" -lt "$gravado" ]; then
    echo "AVISO: $arquivo diminuiu para $n linhas (allowlist $gravado): pode reduzir a allowlist: rode --gerar" >&2
  fi
done <<< "$atual"

# (d): entradas da allowlist que sumiram ou voltaram a ficar dentro do limite
while IFS=: read -r arquivo gravado; do
  [ -z "$arquivo" ] && continue
  if ! printf '%s\n' "$atual" | grep -q "^$(printf '%s' "$arquivo" | sed 's/[][\.*^$/]/\\&/g'):"; then
    echo "AVISO: $arquivo não existe mais ou ficou até $LIMITE linhas: pode reduzir a allowlist: rode --gerar" >&2
  fi
done < "$ALLOW"

[ "$falhou" -eq 0 ] && echo "OK: nenhum arquivo novo acima de $LIMITE linhas e nenhum cresceu."
exit "$falhou"
