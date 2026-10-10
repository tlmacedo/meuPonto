#!/usr/bin/env bash

# -------------------------------------------------
# check_tokens.sh - Barra novas cores e raios fixos fora do tema.
# Uso: tools/check_tokens.sh           -> confere contra tools/tokens_allowlist.txt
#      tools/check_tokens.sh --gerar   -> regrava a allowlist com o estado atual
# -------------------------------------------------
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

BASE="app/src/main/java/br/com/tlmacedo/meuponto/presentation"
ALLOW="tools/tokens_allowlist.txt"
PADRAO='Color\(0x|RoundedCornerShape\([0-9]+\.dp'

# Saída: "caminho/relativo.kt:quantidade", ignorando só o pacote theme/ de topo
# (components/theme/ é consumido pelas telas e continua sob a catraca) e arquivos sem ocorrência
contar() {
  { grep -rEc "$PADRAO" "$BASE" --include='*.kt' || true; } \
    | awk -v b="$BASE/theme/" 'index($0, b) != 1' \
    | { grep -v ':0$' || true; } \
    | sed "s#^$BASE/##" | sort
}

atual="$(contar)"

if [ "${1:-}" = "--gerar" ]; then
  printf '%s\n' "$atual" > "$ALLOW"
  echo "Allowlist gerada: $(wc -l < "$ALLOW" | tr -d ' ') arquivos."
  exit 0
fi

if [ ! -f "$ALLOW" ]; then
  echo "Falta $ALLOW. Rode: tools/check_tokens.sh --gerar" >&2
  exit 2
fi

falhou=0
while IFS=: read -r arquivo n; do
  [ -z "$arquivo" ] && continue
  limite="$(awk -F: -v a="$arquivo" '$1==a {print $2; exit}' "$ALLOW")"
  limite="${limite:-0}"
  if [ "$n" -gt "$limite" ]; then
    echo "FALHA: $arquivo tem $n cor/raio fixo (limite $limite). Use MaterialTheme.colorScheme / MeuPontoTokens." >&2
    falhou=1
  fi
done <<< "$atual"

[ "$falhou" -eq 0 ] && echo "OK: nenhuma cor ou raio fixo novo."
exit "$falhou"
