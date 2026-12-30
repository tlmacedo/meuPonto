#!/usr/bin/env python3
"""Conta os textos fixos visíveis ao usuário em arquivos .kt (usado por check_textos.sh).

Unidade: UM literal de string = 1 (um template com ${...} conta uma vez; cada pedaço de uma
concatenação conta separado; literais dentro de ${...} são avaliados à parte).

É um leitor léxico, não um compilador: ignora comentários, entende strings cruas e interpolação
e acompanha em que chamada/argumento cada literal está. Critério, nesta ordem:
  1. contexto que não chega à tela (anotação, log, @Preview, regex, SQL, chave, comparação...) -> fora;
  2. destino de tela (Text, title =, contentDescription =, snackbar, notificação...) -> conta se tiver letra;
  3. demais lugares (when, enum, erros, estado...) -> conta se parecer linguagem.
Texto técnico (require/check, exceção interna, diagnóstico, nome próprio) fica em português, marcado com
textoTecnico("…"): o literal direto dessa chamada não conta.

Uso: contar_textos.py BASE            -> "arquivo.kt:quantidade" dos arquivos com textos
     contar_textos.py BASE --listar A -> "linha: literal" de cada texto contado no arquivo A
"""
import os
import re
import sys

# Fora da contagem: ícones gerados (nomes de vetores), banco (SQL e textos gravados) e padrões de
# OCR. Gerador de PDF entra na conta: o documento segue o idioma do app (C-88).
IGNORADOS = re.compile(r"(^|/)presentation/theme/icones/|(^|/)data/local/database/|(^|/)data/service/OcrService\.kt$")

# Chamadas de tela: qualquer literal com letra conta.
CHAMADAS_TELA = {
    "Text", "BasicText", "AnnotatedString", "showSnackbar", "setContentTitle", "setContentText",
    "setSubText", "setTicker", "setBigContentTitle", "setSummaryText", "bigText", "addAction", "pluralizar",
    "makeText", "setTextViewText", "setContentDescription",
}
ARGUMENTOS_TELA = {
    "text", "texto", "title", "titulo", "subtitle", "subtitulo", "label", "rotulo", "contentDescription",
    "stateDescription", "descricao", "description", "message", "mensagem", "placeholder", "dica",
    "ajuda", "legenda", "onClickLabel", "errorMessage", "mensagemErro", "erro",
}
# Chamadas cujos literais nunca são mostrados (vale só para a chamada imediatamente em volta).
CHAMADAS_FORA = {
    "Regex", "execSQL", "query", "rawQuery", "SimpleSQLiteQuery", "compileStatement", "ofPattern",
    "SimpleDateFormat", "DecimalFormat", "forLanguageTag", "Locale", "replace", "split", "startsWith",
    "endsWith", "contains", "indexOf", "removePrefix", "removeSuffix", "substringAfter",
    "substringBefore", "substringAfterLast", "substringBeforeLast", "trimEnd", "trimStart",
    "optString", "optInt", "optLong", "optBoolean", "optJSONArray", "optJSONObject", "getString",
    "getInt", "getLong", "getBoolean", "getJSONArray", "getJSONObject", "has", "addProperty",
    "getStringExtra", "getIntExtra", "getLongExtra", "getBooleanExtra", "header",
    "addHeader", "url", "appendQueryParameter", "addQueryParameter", "parseColor", "getInstance",
    "testTag", "setAction", "Intent", "IntentFilter", "toMediaType", "toMediaTypeOrNull", "forName",
    "getColumnIndex", "getColumnIndexOrThrow", "getSystemProperty", "loadLibrary", "PragmaTableInfo",
    "textoTecnico",
}
# Em animações, "label =" é só nome para o inspetor.
ANIMACAO = re.compile(r"^(animate|rememberInfiniteTransition|updateTransition|Crossfade|Animated)")
ARGUMENTOS_FORA = {"key", "route", "rota", "tag", "id", "chave", "pattern", "fontFeatureSettings", "mimeType"}
LOGS = re.compile(r"^(Timber|Log|android\.util\.Log)(\.|$)|^(println|print)$")

SQL = re.compile(r"^\s*(SELECT|INSERT|UPDATE|DELETE|CREATE|ALTER|DROP|PRAGMA|WITH|BEGIN|COMMIT)\b"
                 r"|^\s*(FROM|WHERE|ORDER BY|GROUP BY|LEFT JOIN|INNER JOIN|AND \w+ *=|SET \w+ *=)\b")
IDENTIFICADOR = re.compile(r"^[\w\-]*([._/:][\w\-.*/?=&{}:]*)+$|^\w+://\S*$|^https?://\S*$", re.ASCII)
FORMATO = re.compile(r"%(\d+\$)?[-#+ 0,(]*\d*(\.\d+)?[a-zA-Z%]")
TOKEN = re.compile(r"//|/\*|\"\"\"|\"|'|`[^`\n]*`|@[A-Za-z_][\w:.]*|[A-Za-z_]\w*|->|==|!=|<=|>=|\S")


class Quadro:
    def __init__(self, abre, nome=""):
        self.abre, self.nome, self.arg = abre, nome, None


class Leitor:
    def __init__(self, fonte):
        self.s, self.achados = fonte, []
        self.pilha = [Quadro("{")]
        # profundidade do corpo de uma @Preview em andamento (None = fora de preview)
        self.preview_pendente, self.preview_nivel = False, None
        self.preview_expr = None  # profundidade de um preview escrito como "fun P() = …"

    def ler(self):
        self.codigo(0, False)
        return self.achados

    def codigo(self, i, em_template):
        """Lê código a partir de i; em template, volta na chave que fecha o ${."""
        s, base = self.s, len(self.pilha)
        antes, ultimo_fechado = [], ""  # tokens recentes
        while True:
            m = TOKEN.search(s, i)
            if not m:
                return len(s)
            t, i = m.group(), m.end()
            if t == "//":
                fim = s.find("\n", i)
                i = len(s) if fim < 0 else fim
                continue
            if t == "/*":
                i = self.pular_bloco(i)
                continue
            if t == "'":
                fim = re.compile(r"(\\u[0-9a-fA-F]{4}|\\.|[^\\'\n])'").match(s, i)
                i = fim.end() if fim else i
                antes.append("char")
                continue
            if t in ('"', '"""'):
                i = self.string(m.start(), t, antes)
                antes.append("str")
                continue
            # Preview de corpo de expressão acaba na próxima declaração do mesmo nível; sem isto, os textos da
            # função seguinte escapariam da contagem.
            if self.preview_expr == len(self.pilha) and (t in ("fun", "val", "var", "class", "object") or t.startswith("@")):
                self.preview_pendente, self.preview_expr = False, None
            if t.startswith("@"):
                if i - len(t) > 0 and (s[i - len(t) - 1].isalnum()):
                    antes.append(t)  # rótulo (return@TelaPreview), não é anotação
                    continue
                if "Preview" in t:
                    self.preview_pendente = True
                if i < len(s) and s[i] == "(":
                    self.pilha.append(Quadro("(", t))
                    i += 1
                    antes.append("(")
                    continue
            elif t in "([{":
                nome = ""
                if t == "(":
                    nome = self.nome_chamada(antes, ultimo_fechado)
                if t == "{" and self.preview_pendente and self.pilha[-1].abre == "{" and self.preview_nivel is None:
                    self.preview_nivel, self.preview_pendente, self.preview_expr = len(self.pilha), False, None
                self.pilha.append(Quadro(t, nome))
            elif t in ")]}":
                if em_template and t == "}" and len(self.pilha) == base:
                    return i
                if len(self.pilha) > 1:
                    ultimo_fechado = self.pilha.pop().nome
                if self.preview_nivel is not None and len(self.pilha) <= self.preview_nivel:
                    self.preview_nivel = None
            elif t == ",":
                self.pilha[-1].arg = None
            elif t == "=" and antes:
                if self.preview_pendente and self.pilha[-1].abre == "{" and self.preview_nivel is None:
                    self.preview_expr = len(self.pilha)
                # "nome =", "val nome =" ou "val nome: Tipo ="
                alvo = antes[-1]
                for k in range(len(antes) - 1, max(-1, len(antes) - 8), -1):
                    if antes[k] == ":" and k > 0:
                        alvo = antes[k - 1]
                        break
                self.pilha[-1].arg = alvo
            elif t in ("val", "var", "fun", "return"):
                self.pilha[-1].arg = None
            antes.append(t)
            del antes[:-12]

    @staticmethod
    def nome_chamada(antes, ultimo_fechado):
        """Nome pontuado antes do '(' (ex.: Timber.tag, canvas.drawText)."""
        partes, k = [], len(antes) - 1
        if k >= 0 and antes[k] == ">":  # chamada com tipo genérico: nome<T>(
            while k >= 0 and antes[k] != "<":
                k -= 1
            k -= 1
        while k >= 0 and re.match(r"[A-Za-z_]", antes[k]):
            partes.insert(0, antes[k])
            if k >= 1 and antes[k - 1] == ".":
                k -= 2
                if k >= 0 and antes[k] in (")", "?"):  # encadeada: Timber.tag("x").d(
                    if LOGS.search(ultimo_fechado):
                        partes.insert(0, "Timber")
                    break
            else:
                break
        return ".".join(partes)

    def pular_bloco(self, i):
        nivel = 1
        for m in re.compile(r"/\*|\*/").finditer(self.s, i):
            nivel += 1 if m.group() == "/*" else -1
            if nivel == 0:
                return m.end()
        return len(self.s)

    def string(self, inicio, aspas, antes):
        s, i, partes = self.s, inicio + len(aspas), []
        crua = aspas == '"""'
        anteriores = list(antes[-3:])
        while i < len(s):
            if s.startswith(aspas, i):
                i += len(aspas)
                while crua and i < len(s) and s[i] == '"':
                    i += 1
                break
            c = s[i]
            if c == "\\" and not crua:
                u = s[i + 1:i + 2]
                if u == "u":
                    partes.append(chr(int(s[i + 2:i + 6], 16)))
                    i += 6
                else:
                    partes.append({"n": "\n", "t": "\n", "r": "\n"}.get(u, u))
                    i += 2
                continue
            if c == "$" and s.startswith("{", i + 1):
                i = self.codigo(i + 2, True)
                partes.append("\x00")
                continue
            v = re.compile(r"\$[A-Za-z_]\w*").match(s, i)
            if v:
                partes.append("\x00")
                i = v.end()
                continue
            partes.append(c)
            i += 1
        depois = TOKEN.search(s, i)
        depois = depois.group() if depois else ""
        if depois == ".":
            seguinte = re.compile(r"\s*\.\s*(\w+)").match(s, i)
            depois = "." + (seguinte.group(1) if seguinte else "")
        if self.visivel("".join(partes), anteriores, depois):
            self.achados.append((s.count("\n", 0, inicio) + 1, s[inicio:i]))
        return i

    def visivel(self, texto, antes, depois):
        estatico = FORMATO.sub(" ", texto.replace("\x00", " ")).strip()
        if not any(letra(c) for c in estatico):
            return False
        if self.preview_nivel is not None or self.preview_pendente:
            return False
        if any(q.nome.startswith("@") or LOGS.search(q.nome) for q in self.pilha):
            return False
        quadro = self.pilha[-1]
        chamada = quadro.nome.split(".")[-1]
        if chamada in CHAMADAS_FORA or chamada.endswith("PreferencesKey"):
            return False
        # comparação, ramo de "when" sobre texto ou padrão: não é exibido
        if (antes and antes[-1] in ("==", "!=", "in")) or depois in ("->", "==", "!=", ".toRegex"):
            return False
        if quadro.arg in ARGUMENTOS_FORA:
            return False
        if quadro.arg == "label" and ANIMACAO.search(chamada):
            return False
        if SQL.search(texto):
            return False
        if chamada in CHAMADAS_TELA or quadro.arg in ARGUMENTOS_TELA:
            return True
        # URL ou caminho montado por interpolação: sem espaço quando o ${...} vira letra
        montado = texto.replace("\x00", "x")
        if IDENTIFICADOR.match(montado) and not montado.endswith((":", ".", "?")):
            return False
        # frase montada ("$n conectado", "$de a $ate"): basta ter espaço e letra
        if "\x00" in texto and re.search(r"\s", texto.strip()):
            return True
        return parece_linguagem(estatico)


def letra(c):
    """Letra de verdade. O bloco Unicode "Letterlike Symbols" (U+2100 a U+214F) fica fora: o "ℹ" do emoji
    "ℹ️" é classificado como letra pelo Unicode, mas emoji não é texto (C-88, PR 31)."""
    return c.isalpha() and not 0x2100 <= ord(c) <= 0x214F


def parece_linguagem(t):
    if any(letra(c) and ord(c) > 127 for c in t):
        return True
    if re.search(r"\s", t):
        return bool(re.search(r"[A-Za-z]{2}", t))
    # palavra única: "Salvar" conta; "ENTRADA", "userId" e "MainActivity" não
    return bool(re.fullmatch(r"\W*[A-Z][a-z]{2,}(-[a-z]+)?\W*", t))


def textos(caminho):
    with open(caminho, encoding="utf-8") as f:
        return Leitor(f.read()).ler()


def main():
    base = sys.argv[1]
    if len(sys.argv) > 3 and sys.argv[2] == "--listar":
        for linha, literal in sorted(textos(os.path.join(base, sys.argv[3]))):
            print(f"{linha}: {literal}")
        return
    contagem = []
    for pasta, _, nomes in os.walk(base):
        for nome in nomes:
            caminho = os.path.join(pasta, nome)
            relativo = os.path.relpath(caminho, base).replace(os.sep, "/")
            if not nome.endswith(".kt") or IGNORADOS.search(relativo):
                continue
            n = len(textos(caminho))
            if n:
                contagem.append((relativo, n))
    for relativo, n in sorted(contagem):
        print(f"{relativo}:{n}")


if __name__ == "__main__":
    main()
