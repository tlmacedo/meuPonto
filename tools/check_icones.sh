#!/usr/bin/env bash

# -------------------------------------------------
# check_icones.sh - Catraca de ícones: barra novos usos de Icons.* do Material em presentation/.
# O padrão do app é o catálogo IconesApp (Phosphor); ver docs/superpowers/plans/icones-mapeamento.md.
# Uso: tools/check_icones.sh           -> confere contra tools/icones_allowlist.txt
#      tools/check_icones.sh --gerar   -> regrava a allowlist com o estado atual
# Conta, por arquivo .kt, as linhas com 'Icons.(Default|Filled|Outlined|Rounded|Sharp|TwoTone|AutoMirrored)'
# ou com 'androidx.compose.material.icons'. Ignora só o pacote theme/ de topo (onde mora o IconesApp.kt gerado).
# Regras: arquivo fora da allowlist com usos falha; arquivo da allowlist que cresceu falha; arquivo que
# diminuiu ou zerou também falha (allowlist desatualizada: o teto só desce, rode --gerar e versione).
# Códigos de saída: 0 ok; 1 violação; 2 uso/configuração inválida (allowlist ausente ou malformada).
# -------------------------------------------------
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

BASE="app/src/main/java/br/com/tlmacedo/meuponto/presentation"
ALLOW="tools/icones_allowlist.txt"
PADRAO='Icons\.(Default|Filled|Outlined|Rounded|Sharp|TwoTone|AutoMirrored)|androidx\.compose\.material\.icons'

# Saída: "caminho/relativo.kt:quantidade" só dos arquivos com ocorrência
contar() {
  find "$BASE" -type f -name '*.kt' -not -path "$BASE/theme/*" | LC_ALL=C sort | while IFS= read -r f; do
    n="$({ grep -Ec "$PADRAO" "$f" || true; } | tr -d ' ')"
    if [ "${n:-0}" -gt 0 ]; then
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
      echo "ERRO: linha inválida em $ALLOW: '$linha' (esperado 'arquivo.kt:usos')." >&2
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
        echo "AVISO: $arquivo entrou na allowlist com $n usos (não estava antes)." >&2
      elif [[ "$gravado" =~ ^[0-9]+$ ]] && [ "$n" -gt "$gravado" ]; then
        echo "AVISO: $arquivo AUMENTOU de $gravado para $n usos." >&2
      fi
    done <<< "$atual"
  fi
  if [ -n "$atual" ]; then
    printf '%s\n' "$atual" > "$ALLOW"
  else
    : > "$ALLOW"
  fi
  echo "Allowlist gerada: $(grep -c . "$ALLOW" || true) arquivos com ícones do Material."
  exit 0
fi

if [ ! -f "$ALLOW" ]; then
  echo "Falta $ALLOW. Rode: tools/check_icones.sh --gerar" >&2
  exit 2
fi

allowlist_valida || exit 2

falhou=0
desatualizada=0

while IFS=: read -r arquivo n; do
  [ -z "$arquivo" ] && continue
  gravado="$(awk -F: -v a="$arquivo" '$1==a {print $2; exit}' "$ALLOW")"
  if [ -z "$gravado" ]; then
    echo "FALHA: $arquivo usa $n vez(es) Icons.* do Material e não está na allowlist. Use IconesApp (ver docs/superpowers/plans/icones-mapeamento.md)." >&2
    falhou=1
  elif [ "$n" -gt "$gravado" ]; then
    echo "FALHA: $arquivo cresceu para $n usos do Material (allowlist $gravado). Use IconesApp." >&2
    falhou=1
  elif [ "$n" -lt "$gravado" ]; then
    echo "FALHA: $arquivo diminuiu para $n usos (allowlist $gravado): o teto só desce." >&2
    desatualizada=1
  fi
done <<< "$atual"

# Entradas da allowlist de arquivos que zeraram ou sumiram (sem pipe sob pipefail).
nomes_atuais="$(cut -d: -f1 <<< "$atual")"
while IFS=: read -r arquivo gravado; do
  [ -z "$arquivo" ] && continue
  if ! grep -qxF -- "$arquivo" <<< "$nomes_atuais"; then
    echo "FALHA: $arquivo não usa mais ícones do Material (ou não existe), mas segue na allowlist." >&2
    desatualizada=1
  fi
done < "$ALLOW"

if [ "$desatualizada" -ne 0 ]; then
  echo "A allowlist está desatualizada: rode tools/check_icones.sh --gerar e versione o resultado." >&2
  falhou=1
fi

[ "$falhou" -eq 0 ] && echo "OK: nenhum uso novo de Icons.* do Material e nenhum arquivo cresceu."
exit "$falhou"
