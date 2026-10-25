#!/usr/bin/env bash

# -------------------------------------------------
# check_tamanho_arquivos.sh - Barra arquivos .kt de presentation/ acima do limite de linhas.
# Uso: tools/check_tamanho_arquivos.sh           -> confere contra tools/tamanho_allowlist.txt
#      tools/check_tamanho_arquivos.sh --gerar   -> regrava a allowlist com o estado atual
# Ambiente: LIMITE_LINHAS (padrão 500) define o teto por arquivo; precisa ser numérico.
# Regras: arquivo acima do limite fora da allowlist falha; arquivo da allowlist que
# cresceu falha; arquivo que diminuiu, sumiu ou voltou a ficar dentro do limite também
# falha (allowlist desatualizada: o teto só desce, rode --gerar e versione o resultado).
# Códigos de saída: 0 ok; 1 violação; 2 uso/configuração inválida (allowlist ausente ou
# malformada, LIMITE_LINHAS não numérico).
# -------------------------------------------------
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

BASE="app/src/main/java/br/com/tlmacedo/meuponto/presentation"
ALLOW="tools/tamanho_allowlist.txt"
LIMITE="${LIMITE_LINHAS:-500}"

case "$LIMITE" in
  '' | *[!0-9]*)
    echo "ERRO: LIMITE_LINHAS deve ser um número inteiro (recebido: '$LIMITE')." >&2
    exit 2
    ;;
esac

# Saída: "caminho/relativo.kt:linhas" só dos arquivos acima do limite
contar() {
  find "$BASE" -type f -name '*.kt' | LC_ALL=C sort | while IFS= read -r f; do
    n="$(wc -l < "$f" | tr -d ' ')"
    if [ "$n" -gt "$LIMITE" ]; then
      echo "${f#"$BASE"/}:$n"
    fi
  done
}

# Linhas da allowlist no formato "arquivo:numero" (vazias são ignoradas)
allowlist_valida() {
  local linha
  while IFS= read -r linha || [ -n "$linha" ]; do
    [ -z "$linha" ] && continue
    if ! [[ "$linha" =~ ^[^:]+:[0-9]+$ ]]; then
      echo "ERRO: linha inválida em $ALLOW: '$linha' (esperado 'arquivo.kt:linhas')." >&2
      return 1
    fi
  done < "$ALLOW"
}

atual="$(contar)"

if [ "${1:-}" = "--gerar" ]; then
  # Avisa o que cresceu (ou entrou) em relação à allowlist anterior, antes de sobrescrever.
  if [ -f "$ALLOW" ]; then
    while IFS=: read -r arquivo n; do
      [ -z "$arquivo" ] && continue
      gravado="$(awk -F: -v a="$arquivo" '$1==a {print $2; exit}' "$ALLOW")"
      if [ -z "$gravado" ]; then
        echo "AVISO: $arquivo entrou na allowlist com $n linhas (não estava antes)." >&2
      elif [[ "$gravado" =~ ^[0-9]+$ ]] && [ "$n" -gt "$gravado" ]; then
        echo "AVISO: $arquivo AUMENTOU de $gravado para $n linhas." >&2
      fi
    done <<< "$atual"
  fi
  if [ -n "$atual" ]; then
    printf '%s\n' "$atual" > "$ALLOW"
  else
    : > "$ALLOW"
  fi
  echo "Allowlist gerada: $(grep -c . "$ALLOW" || true) arquivos acima de $LIMITE linhas (limite usado: $LIMITE)."
  exit 0
fi

if [ ! -f "$ALLOW" ]; then
  echo "Falta $ALLOW. Rode: tools/check_tamanho_arquivos.sh --gerar" >&2
  exit 2
fi

allowlist_valida || exit 2

falhou=0
desatualizada=0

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
    echo "FALHA: $arquivo diminuiu para $n linhas (allowlist $gravado): o teto só desce." >&2
    desatualizada=1
  fi
done <<< "$atual"

# (d): entradas da allowlist que sumiram ou voltaram a ficar dentro do limite.
# Lista de nomes em variável + here-string: sem pipe sob pipefail (evita SIGPIPE do grep -q).
nomes_atuais="$(cut -d: -f1 <<< "$atual")"
while IFS=: read -r arquivo gravado; do
  [ -z "$arquivo" ] && continue
  if ! grep -qxF -- "$arquivo" <<< "$nomes_atuais"; then
    echo "FALHA: $arquivo não existe mais ou ficou até $LIMITE linhas, mas segue na allowlist." >&2
    desatualizada=1
  fi
done < "$ALLOW"

if [ "$desatualizada" -ne 0 ]; then
  echo "A allowlist está desatualizada: rode tools/check_tamanho_arquivos.sh --gerar e versione o resultado." >&2
  falhou=1
fi

[ "$falhou" -eq 0 ] && echo "OK: nenhum arquivo novo acima de $LIMITE linhas e nenhum cresceu."
exit "$falhou"
