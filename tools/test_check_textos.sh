#!/usr/bin/env bash

# -------------------------------------------------
# test_check_textos.sh - Testa a catraca check_textos.sh sem framework.
# Copia o script e o contador para um diretório temporário com árvore sintética de arquivos .kt.
# Uso: tools/test_check_textos.sh   (sai com 0 se todos passarem)
# -------------------------------------------------
set -uo pipefail

ORIGEM="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE_REL="app/src/main/java/br/com/tlmacedo/meuponto"
TMP_RAIZ="$(mktemp -d)"
trap 'rm -rf "${TMP_RAIZ:?}"' EXIT

falhas=0
total=0

# Cria uma árvore nova em $TMP_RAIZ/arv com o script copiado.
nova_arvore() {
  ARV="${TMP_RAIZ:?}/arv"
  rm -rf "${TMP_RAIZ:?}/arv"
  mkdir -p "$ARV/tools" "$ARV/$BASE_REL/presentation"
  cp "$ORIGEM/check_textos.sh" "$ORIGEM/contar_textos.py" "$ARV/tools/"
}

# Escreve um .kt com N textos de tela em presentation/<nome>.
arquivo() {
  local nome="$1" n="$2" i
  : > "$ARV/$BASE_REL/presentation/$nome"
  for ((i = 0; i < n; i++)); do echo "val a$i = Text(\"Salvar\")" >> "$ARV/$BASE_REL/presentation/$nome"; done
}

rodar() {
  (cd "$ARV" && bash tools/check_textos.sh "$@") > "$TMP_RAIZ/saida.txt" 2>&1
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

# Confere quantos textos o contador acha no código recebido pela entrada padrão.
conta() {
  local nome="$1" esperado="$2" caminho="${3:-presentation/Caso.kt}" n
  nova_arvore
  mkdir -p "$(dirname "$ARV/$BASE_REL/$caminho")"
  cat > "$ARV/$BASE_REL/$caminho"
  n="$(python3 -I "$ARV/tools/contar_textos.py" "$ARV/$BASE_REL" | awk -F: '{s+=$2} END {print s+0}')"
  total=$((total + 1))
  if [ "$n" = "$esperado" ]; then
    echo "ok: $nome"
  else
    echo "FALHOU: $nome (contou $n, esperado $esperado)"; falhas=$((falhas + 1))
  fi
}

# ---------- O que conta ----------
conta "preview de uma linha não esconde a função seguinte" 1 <<'K'
@Preview @Composable private fun P() = Tela()
fun Real() { Text("Texto real") }
K
conta "Text com palavra única" 1 <<'K'
fun f() { Text("ok") }
K
conta "interpolação" 1 <<'K'
fun f(n: Int) { Text("${n} dias restantes") }
K
conta "concatenação em várias linhas" 3 <<'K'
val m = Text(
    "Primeira parte " +
        "segunda parte " +
        "terceira"
)
K
conta "argumentos de tela" 3 <<'K'
fun f() { Item(titulo = "backup", contentDescription = "voltar", message = "pronto") }
K
conta "snackbar e notificação" 2 <<'K'
fun f() { host.showSnackbar("salvo"); builder.setContentTitle("ponto") }
K
conta "string fora de destino que parece linguagem" 4 <<'K'
enum class T(val nome: String) { A("Entrada"), B("Saída") }
fun f(e: Boolean) = if (e) "tudo certo" else Result.failure(Exception("Não foi possível"))
K
conta "ramo de when conta só o lado direito" 1 <<'K'
fun f(s: String) = when (s) { "chave um" -> "Valor exibido"; else -> null }
K
conta "literal dentro de interpolação" 2 <<'K'
fun f(x: Boolean) { Text("Total: ${if (x) "sim" else ""} itens") }
K
conta "string crua" 1 <<'K'
val t = """Linha um
Linha dois"""
K
conta "texto depois de caractere de aspas" 1 <<'K'
val c = '"'
fun f() { Text("Salvar") }
K

conta "rótulo de return não vira preview" 2 <<'K'
fun f() { x { return@TelaPreview }; Text("Um"); Carregando("Aplicando agora") }
K
conta "frase montada e plural" 4 <<'K'
val a = "$n conectado"
val b = "Abono: $x"
val c = pluralizar(n, "dia", "dias")
K

# ---------- O que não conta ----------
conta "comentários, inclusive de bloco aninhado" 0 <<'K'
// Text("Comentado")
/* Text("Bloco") /* aninhado */ Text("Ainda comentado") */
K
conta "logs" 0 <<'K'
fun f(e: Exception) { Timber.d("Falha ao salvar ${e.message}"); Timber.tag("A B").e("Erro grave"); Log.w("Tag", "Outra coisa") }
K
conta "preview" 0 <<'K'
@Preview(name = "Tela clara")
@Composable
private fun TelaPreview(x: String = "Valor de exemplo") {
    Tema { Text("Exemplo") }
}
K
conta "depois do preview volta a contar" 1 <<'K'
@Preview
@Composable
private fun P() { Text("Exemplo") }
@Composable
fun Tela() { Text("Real") }
K
conta "chaves, rotas, regex e formatos" 0 <<'K'
val k = stringPreferencesKey("Chave Grande")
val r = Regex("Total de horas")
val d = DateTimeFormatter.ofPattern("dd 'de' MMMM")
val o = "Meu texto".toRegex()
fun f(t: String) = t.contains("REGISTRO DE PONTO") || t == "Outro valor"
val x = Item(route = "Tela inicial", key = "Uma chave")
K
conta "SQL, anotações e identificadores" 0 <<'K'
@Query("SELECT * FROM pontos")
val s = "UPDATE pontos SET a = 1"
val a = listOf("backup_auto", "image/jpeg", "br.com.exemplo", "https://exemplo.com/a", "$base/pasta/$nome", "ENTRADA", "userId")
K
conta "só símbolos ou só valores" 0 <<'K'
fun f(a: Int) { Text("$a"); Text("—"); Text("${a} / ${a}"); val s = "%02d:%02d".format(a, a) }
K
# Emoji não é texto (C-88, PR 31): o "ℹ" de "ℹ️" é letra para o Unicode, mas não conta.
conta "literal só com emoji fica fora" 0 <<'K'
enum class T(val emoji: String) { A("ℹ️"), B("✅"), C("🅰️") }
fun f() { Text("ℹ️") }
K
conta "emoji junto de frase continua contando" 2 <<'K'
enum class T(val rotulo: String) { A("ℹ️ Informativo") }
fun f() { Text("ℹ️ ok") }
K
conta "label de animação" 0 <<'K'
val a = animateFloatAsState(1f, label = "Escala do botão")
K
conta "banco fica fora" 0 data/local/database/migration/M.kt <<'K'
val s = "Texto gravado"
K
conta "ícones gerados ficam fora" 0 presentation/theme/icones/IconesApp.kt <<'K'
val s = icone("Nome do ícone")
K
# O PDF segue o idioma do app (C-88): o nome do arquivo não tira mais o gerador da conta.
conta "gerador de PDF entra na conta" 1 domain/usecase/GerarEspelhoPdfUseCase.kt <<'K'
val s = "Espelho de ponto"
K
conta "exportador de PDF entra na conta" 1 data/service/ExportadorRelatorioPdf.kt <<'K'
val s = "Espelho de ponto"
K
conta "texto técnico marcado fica fora" 0 <<'K'
fun f(l: List<Int>) { require(l.isNotEmpty()) { textoTecnico("Lista não pode ser vazia") } }
val pasta = textoTecnico("Meu Ponto")
K
conta "o mesmo literal sem a marca conta" 2 <<'K'
fun f(l: List<Int>) { require(l.isNotEmpty()) { "Lista não pode ser vazia" } }
val pasta = "Meu Ponto"
K
conta "literal em outra chamada dentro da interpolação de texto técnico continua contando" 1 <<'K'
val m = textoTecnico("Falha interna: ${rotulo("Texto mostrado")} em $x")
K

# ---------- Regras da catraca ----------
nova_arvore; arquivo Tela.kt 3; : > "$ARV/tools/textos_allowlist.txt"
rodar; esperar "arquivo novo fora da allowlist" 1 "não está na allowlist"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 4; rodar
esperar "arquivo da allowlist que cresceu" 1 "cresceu"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 2; rodar
esperar "arquivo da allowlist que diminuiu" 1 "--gerar"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 0; rodar
esperar "arquivo da allowlist que zerou" 1 "--gerar"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; rm "${ARV:?}/${BASE_REL:?}/presentation/Tela.kt"; rodar
esperar "arquivo da allowlist apagado" 1 "--gerar"

nova_arvore; arquivo Tela.kt 3; rodar
esperar "allowlist ausente" 2 "--gerar"

nova_arvore; arquivo Tela.kt 3; echo "Tela.kt:abc" > "$ARV/tools/textos_allowlist.txt"; rodar
esperar "allowlist com valor não numérico" 2 "inválida"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; rm "${ARV:?}/tools/contar_textos.py"; rodar
esperar "contador ausente não passa em silêncio" 2 "falhou"

nova_arvore; arquivo Tela.kt 3; rodar --gerar; arquivo Tela.kt 4; rodar --gerar
esperar "--gerar avisa o que aumentou" 0 "AUMENTOU"

nova_arvore; arquivo Tela.kt 2; rodar --listar presentation/Tela.kt
esperar "--listar mostra os textos" 0 'Salvar'

nova_arvore; arquivo Tela.kt 3; arquivo Outra.kt 2; rodar --gerar; rodar
esperar "tudo certo" 0 "OK:"

echo
if [ "$falhas" -ne 0 ]; then
  echo "$falhas de $total verificações falharam."
  exit 1
fi
echo "Todas as $total verificações passaram."
