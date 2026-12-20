#!/usr/bin/env bash

# -------------------------------------------------
# test_check_icones.sh - Testa a catraca check_icones.sh sem framework.
# Copia o script para um diretório temporário com árvore sintética de arquivos .kt.
# Uso: tools/test_check_icones.sh   (sai com 0 se todos passarem)
# -------------------------------------------------
set -uo pipefail

ORIGEM="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/check_icones.sh"
BASE_REL="app/src/main/java/br/com/tlmacedo/meuponto/presentation"
TMP_RAIZ="$(mktemp -d)"
trap 'rm -rf "$TMP_RAIZ"' EXIT

falhas=0
total=0

# Cria uma árvore nova em $TMP_RAIZ/arv com o script copiado.
nova_arvore() {
  rm -rf "$TMP_RAIZ/arv"
  mkdir -p "$TMP_RAIZ/arv/tools" "$TMP_RAIZ/arv/$BASE_REL/screen"
  cp "$ORIGEM" "$TMP_RAIZ/arv/tools/check_icones.sh"
  ARV="$TMP_RAIZ/arv"
}

# Escreve um .kt com N linhas usando Icons.Default.X (do Material) em presentation/screen/<nome>.
arquivo() {
  local nome="$1" n="$2" i
  : > "$ARV/$BASE_REL/screen/$nome"
  for ((i = 0; i < n; i++)); do echo "val a$i = Icons.Default.Info" >> "$ARV/$BASE_REL/screen/$nome"; done
}

rodar() {
  (cd "$ARV" && bash tools/check_icones.sh "$@") > "$TMP_RAIZ/saida.txt" 2>&1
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

nova_arvore; arquivo Tela.kt 3; : > "$ARV/tools/icones_allowlist.txt"
rodar; esperar "arquivo novo com Icons.* fora da allowlist" 1 "não está na allowlist"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 4; rodar
esperar "arquivo da allowlist que cresceu" 1 "cresceu"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 2; rodar
esperar "arquivo da allowlist que diminuiu" 1 "--gerar"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 0; rodar
esperar "arquivo da allowlist que zerou" 1 "--gerar"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; rm "$ARV/$BASE_REL/screen/Tela.kt"; rodar
esperar "arquivo da allowlist apagado" 1 "--gerar"

nova_arvore; arquivo Tela.kt 3; rodar
esperar "allowlist ausente" 2 "--gerar"

nova_arvore; arquivo Tela.kt 3; echo "Tela.kt:abc" > "$ARV/tools/icones_allowlist.txt"; rodar
esperar "allowlist com valor não numérico" 2 "inválida"

nova_arvore; arquivo Tela.kt 3; echo "sem-dois-pontos" > "$ARV/tools/icones_allowlist.txt"; rodar
esperar "allowlist malformada" 2 "inválida"

# Import do Material também conta, mesmo sem Icons.* no corpo
nova_arvore; echo "import androidx.compose.material.icons.filled.Add" > "$ARV/$BASE_REL/screen/Import.kt"; : > "$ARV/tools/icones_allowlist.txt"
rodar; esperar "import do Material conta" 1 "Import.kt"

# O pacote theme/ de topo (IconesApp.kt gerado) é ignorado
nova_arvore; mkdir -p "$ARV/$BASE_REL/theme/icones"; echo "val x = Icons.Default.Info" > "$ARV/$BASE_REL/theme/icones/IconesApp.kt"
: > "$ARV/tools/icones_allowlist.txt"; rodar; esperar "theme/ é ignorado" 0 "OK:"

# IconesApp em tela não conta
nova_arvore; echo "val a = IconesApp.Ferias" > "$ARV/$BASE_REL/screen/Limpa.kt"; : > "$ARV/tools/icones_allowlist.txt"
rodar; esperar "IconesApp não conta" 0 "OK:"

nova_arvore; arquivo Tela.kt 3; arquivo Outra.kt 2
rodar --gerar
cp "$ARV/tools/icones_allowlist.txt" "$TMP_RAIZ/primeira.txt"
rodar --gerar
total=$((total + 1))
if cmp -s "$TMP_RAIZ/primeira.txt" "$ARV/tools/icones_allowlist.txt"; then
  echo "ok: --gerar idempotente"
else
  echo "FALHOU: --gerar idempotente (allowlists diferem)"; falhas=$((falhas + 1))
fi

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 4; rodar --gerar
esperar "--gerar avisa o que aumentou" 0 "AUMENTOU"

nova_arvore; arquivo Tela.kt 3; arquivo Outra.kt 2; rodar --gerar; rodar
esperar "tudo certo" 0 "OK:"

echo
if [ "$falhas" -ne 0 ]; then
  echo "$falhas de $total verificações falharam."
  exit 1
fi
echo "Todas as $total verificações passaram."
