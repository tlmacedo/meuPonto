#!/usr/bin/env bash

# -------------------------------------------------
# check_textos.sh - Catraca de textos (C-88): barra novos textos fixos visíveis ao usuário no código.
# Texto de tela vai para app/src/main/res/values/strings*.xml (stringResource / plurals).
# Uso: tools/check_textos.sh                   -> confere contra tools/textos_allowlist.txt
#      tools/check_textos.sh --gerar           -> regrava a allowlist com o estado atual
#      tools/check_textos.sh --listar ARQUIVO  -> mostra o que é contado (caminho como na allowlist)
# A contagem é feita por tools/contar_textos.py (um literal = 1; o critério está lá).
# Regras: arquivo fora da allowlist com textos falha; arquivo da allowlist que cresceu falha; arquivo que
# diminuiu ou zerou também falha (allowlist desatualizada: o teto só desce, rode --gerar e versione).
# Códigos de saída: 0 ok; 1 violação; 2 uso/configuração inválida (allowlist ausente ou malformada).
# -------------------------------------------------
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

BASE="app/src/main/java/br/com/tlmacedo/meuponto"
ALLOW="tools/textos_allowlist.txt"
CONTADOR="tools/contar_textos.py"

# Saída: "caminho/relativo.kt:quantidade" só dos arquivos com textos (-I: não importa nada da pasta)
contar() {
  python3 -I "$CONTADOR" "$BASE"
}

if [ "${1:-}" = "--listar" ]; then
  [ -n "${2:-}" ] || { echo "Uso: tools/check_textos.sh --listar ARQUIVO.kt" >&2; exit 2; }
  python3 -I "$CONTADOR" "$BASE" --listar "$2"
  exit 0
fi

# Linhas da allowlist no formato "arquivo:numero" (vazias são ignoradas)
allowlist_valida() {
  local linha
  while IFS= read -r linha || [ -n "$linha" ]; do
    [ -z "$linha" ] && continue
    if ! [[ "$linha" =~ ^[^:]+:[0-9]+$ ]]; then
      echo "ERRO: linha inválida em $ALLOW: '$linha' (esperado 'arquivo.kt:textos')." >&2
      return 1
    fi
  done < "$ALLOW"
}

atual="$(contar)" || { echo "ERRO: a contagem falhou." >&2; exit 2; }

if [ "${1:-}" = "--gerar" ]; then
  # Avisa o que cresceu (ou entrou) em relação à allowlist anterior, antes de sobrescrever.
  if [ -f "$ALLOW" ]; then
    while IFS=: read -r arquivo n; do
      [ -z "$arquivo" ] && continue
      gravado="$(awk -F: -v a="$arquivo" '$1==a {print $2; exit}' "$ALLOW")"
      if [ -z "$gravado" ]; then
        echo "AVISO: $arquivo entrou na allowlist com $n textos (não estava antes)." >&2
      elif [[ "$gravado" =~ ^[0-9]+$ ]] && [ "$n" -gt "$gravado" ]; then
        echo "AVISO: $arquivo AUMENTOU de $gravado para $n textos." >&2
      fi
    done <<< "$atual"
  fi
  if [ -n "$atual" ]; then
    printf '%s\n' "$atual" > "$ALLOW"
  else
    : > "$ALLOW"
  fi
  echo "Allowlist gerada: $(grep -c . "$ALLOW" || true) arquivos com textos fixos, $(awk -F: '{s+=$2} END {print s+0}' "$ALLOW") textos."
  exit 0
fi

if [ ! -f "$ALLOW" ]; then
  echo "Falta $ALLOW. Rode: tools/check_textos.sh --gerar" >&2
  exit 2
fi

allowlist_valida || exit 2

falhou=0
desatualizada=0

while IFS=: read -r arquivo n; do
  [ -z "$arquivo" ] && continue
  gravado="$(awk -F: -v a="$arquivo" '$1==a {print $2; exit}' "$ALLOW")"
  if [ -z "$gravado" ]; then
    echo "FALHA: $arquivo tem $n texto(s) fixo(s) e não está na allowlist. Use strings.xml (veja: tools/check_textos.sh --listar $arquivo)." >&2
    falhou=1
  elif [ "$n" -gt "$gravado" ]; then
    echo "FALHA: $arquivo cresceu para $n textos fixos (allowlist $gravado). Use strings.xml (veja: tools/check_textos.sh --listar $arquivo)." >&2
    falhou=1
  elif [ "$n" -lt "$gravado" ]; then
    echo "FALHA: $arquivo diminuiu para $n textos (allowlist $gravado): o teto só desce." >&2
    desatualizada=1
  fi
done <<< "$atual"

# Entradas da allowlist de arquivos que zeraram ou sumiram (sem pipe sob pipefail).
nomes_atuais="$(cut -d: -f1 <<< "$atual")"
while IFS=: read -r arquivo gravado; do
  [ -z "$arquivo" ] && continue
  if ! grep -qxF -- "$arquivo" <<< "$nomes_atuais"; then
    echo "FALHA: $arquivo não tem mais textos fixos (ou não existe), mas segue na allowlist." >&2
    desatualizada=1
  fi
done < "$ALLOW"

if [ "$desatualizada" -ne 0 ]; then
  echo "A allowlist está desatualizada: rode tools/check_textos.sh --gerar e versione o resultado." >&2
  falhou=1
fi

[ "$falhou" -eq 0 ] && echo "OK: nenhum texto fixo novo e nenhum arquivo cresceu."
exit "$falhou"
