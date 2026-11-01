#!/usr/bin/env bash

# -------------------------------------------------
# test_check_tamanho_arquivos.sh - Testa a catraca check_tamanho_arquivos.sh sem framework.
# Copia o script para um diretório temporário com árvore sintética e LIMITE_LINHAS=5.
# Uso: tools/test_check_tamanho_arquivos.sh   (sai com 0 se todos passarem)
# -------------------------------------------------
set -uo pipefail

ORIGEM="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/check_tamanho_arquivos.sh"
BASE_REL="app/src/main/java/br/com/tlmacedo/meuponto/presentation"
TMP_RAIZ="$(mktemp -d)"
trap 'rm -rf "$TMP_RAIZ"' EXIT

falhas=0
total=0
export LIMITE_LINHAS=5

# Cria uma árvore nova em $TMP_RAIZ/arv com o script copiado.
nova_arvore() {
  rm -rf "$TMP_RAIZ/arv"
  mkdir -p "$TMP_RAIZ/arv/tools" "$TMP_RAIZ/arv/$BASE_REL/screen"
  cp "$ORIGEM" "$TMP_RAIZ/arv/tools/check_tamanho_arquivos.sh"
  ARV="$TMP_RAIZ/arv"
}

# Escreve um .kt com N linhas em presentation/screen/<nome>.
arquivo() {
  local nome="$1" n="$2" i
  : > "$ARV/$BASE_REL/screen/$nome"
  for ((i = 0; i < n; i++)); do echo "// linha $i" >> "$ARV/$BASE_REL/screen/$nome"; done
}

rodar() {
  (cd "$ARV" && bash tools/check_tamanho_arquivos.sh "$@") > "$TMP_RAIZ/saida.txt" 2>&1
  RC=$?
}

# Confere o código de saída e, opcionalmente, um trecho da saída.
esperar() {
  local nome="$1" rc_esperado="$2" trecho="${3:-}"
  total=$((total + 1))
  if [ "$RC" -ne "$rc_esperado" ]; then
    echo "FALHOU: $nome (rc=$RC, esperado $rc_esperado)"; sed 's/^/    /' "$TMP_RAIZ/saida.txt"
    falhas=$((falhas + 1)); return
  fi
  if [ -n "$trecho" ] && ! grep -qF -- "$trecho" "$TMP_RAIZ/saida.txt"; then
    echo "FALHOU: $nome (saída sem '$trecho')"; sed 's/^/    /' "$TMP_RAIZ/saida.txt"
    falhas=$((falhas + 1)); return
  fi
  echo "ok: $nome"
}

nova_arvore; arquivo Grande.kt 8; arquivo Pequeno.kt 2; : > "$ARV/tools/tamanho_allowlist.txt"
rodar; esperar "arquivo novo acima do limite fora da allowlist" 1 "não está na allowlist"

nova_arvore; arquivo Grande.kt 8; rodar --gerar; arquivo Grande.kt 9; rodar
esperar "arquivo da allowlist que cresceu" 1 "cresceu"

nova_arvore; arquivo Grande.kt 8; rodar --gerar; arquivo Grande.kt 7; rodar
esperar "arquivo da allowlist que encolheu" 1 "--gerar"

nova_arvore; arquivo Grande.kt 8; rodar --gerar; arquivo Grande.kt 3; rodar
esperar "arquivo da allowlist que voltou ao limite" 1 "--gerar"

nova_arvore; arquivo Grande.kt 8; rodar --gerar; rm "$ARV/$BASE_REL/screen/Grande.kt"; rodar
esperar "arquivo da allowlist apagado" 1 "--gerar"

nova_arvore; arquivo Grande.kt 8; rodar
esperar "allowlist ausente" 2 "--gerar"

nova_arvore; arquivo Grande.kt 8; echo "Grande.kt:abc" > "$ARV/tools/tamanho_allowlist.txt"; rodar
esperar "allowlist com valor não numérico" 2 "inválida"

nova_arvore; arquivo Grande.kt 8; echo "sem-dois-pontos" > "$ARV/tools/tamanho_allowlist.txt"; rodar
esperar "allowlist malformada" 2 "inválida"

nova_arvore; arquivo Grande.kt 8; rodar --gerar; LIMITE_LINHAS=abc rodar
esperar "LIMITE_LINHAS não numérico" 2 "LIMITE_LINHAS"

nova_arvore; arquivo Grande.kt 8; arquivo Outro.kt 6
rodar --gerar; esperar "--gerar ecoa o limite usado" 0 "limite usado: 5"
cp "$ARV/tools/tamanho_allowlist.txt" "$TMP_RAIZ/primeira.txt"
rodar --gerar
total=$((total + 1))
if cmp -s "$TMP_RAIZ/primeira.txt" "$ARV/tools/tamanho_allowlist.txt"; then
  echo "ok: --gerar idempotente"
else
  echo "FALHOU: --gerar idempotente (allowlists diferem)"; falhas=$((falhas + 1))
fi
esperar "--gerar idempotente (rc)" 0

nova_arvore; arquivo Grande.kt 8; rodar --gerar; arquivo Grande.kt 9; rodar --gerar
esperar "--gerar avisa o que aumentou" 0 "AUMENTOU"

nova_arvore; arquivo Grande.kt 8; arquivo Pequeno.kt 2; rodar --gerar; rodar
esperar "tudo certo" 0 "OK:"

echo
if [ "$falhas" -ne 0 ]; then
  echo "$falhas de $total verificações falharam."
  exit 1
fi
echo "Todas as $total verificações passaram."
