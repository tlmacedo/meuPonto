package br.com.tlmacedo.meuponto.core.texto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guarda de fonte do funil de erro (C-88, PR 2). Uma `FalhaDominio` tem como `message` a chave técnica
 * (`TextoAjuste.X[10]`); quem transforma exceção em texto precisa passar pelo `ResolvedorTextos`
 * (`mensagem`/`deFalha`). Este teste lê `presentation/` e `worker/` e barra `.message`/`.localizedMessage`
 * fora de chamada do `Timber`, salvo a lista fixa abaixo.
 */
class MensagemCruaTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")

    private fun caminho(arquivo: File): String = arquivo.relativeTo(raiz).invariantSeparatorsPath

    @Test
    fun `nenhuma mensagem crua de excecao fora do Timber em presentation e worker`() {
        val fontes = raiz.walkTopDown()
            .filter { it.extension == "kt" }
            .filter { caminho(it).startsWith("presentation/") || caminho(it).startsWith("worker/") }
            // Anúncios: erro do SDK de anúncios, fora do plano (seção 7.1, PR 2).
            .filterNot { caminho(it).startsWith("presentation/components/ads/") }
            .toList()
        assertTrue("fontes não encontradas: o caminho do teste mudou?", fontes.size > 100)

        val encontrados = fontes
            .flatMap { f -> mensagensCruas(f.readText()).map { caminho(f) to it } }
            .groupingBy { it }.eachCount()
        val permitidos = PERMITIDOS.associate { (it.arquivo to it.trecho) to it.vezes }

        assertEquals(
            "Exceção virando texto sem passar por textos.mensagem/deFalha (seção 4, item 11 do plano C-88)",
            emptyMap<Pair<String, String>, Int>(),
            encontrados.filter { (chave, vezes) -> vezes > (permitidos[chave] ?: 0) }
        )
        assertEquals(
            "Entrada da lista fixa que não existe mais na fonte: apague-a",
            emptyMap<Pair<String, String>, Int>(),
            permitidos.filter { (chave, vezes) -> vezes > (encontrados[chave] ?: 0) }
        )
    }

    @Test
    fun `o leitor pega a mensagem crua em cada forma e ignora log e comentario`() {
        val pega = """
            fun a() {
                x.copy(erro = e.message)
                val m = erro.message ?: context.getString(R.string.y)
                emitir(context.getString(
                    R.string.z,
                    e.message,
                ))
                val s = "Erro ao iniciar: ${'$'}{e.message}"
                val r = resultado.exceptionOrNull()?.message
                item.copy(ultimoErro = e.message?.take(255))
                val l = e.localizedMessage
                Timber.e(e, "depois do log")
                mostrar(e.message)
            }
        """.trimIndent()
        assertEquals(
            listOf(
                "x.copy(erro = e.message)",
                "val m = erro.message ?: context.getString(R.string.y)",
                "e.message,",
                "val s = \"Erro ao iniciar: \${e.message}\"",
                "val r = resultado.exceptionOrNull()?.message",
                "item.copy(ultimoErro = e.message?.take(255))",
                "val l = e.localizedMessage",
                "mostrar(e.message)",
            ),
            mensagensCruas(pega)
        )

        val ignora = """
            fun b() {
                // Erro sem texto (e.message nulo no ViewModel) deixava a lista vazia.
                /* bloco: e.message
                   continua: e.message */
                Timber.w(e, "falha motivo=%s", e.message)
                Timber.e(
                    e,
                    "evento=x (com parêntese no texto motivo=%s",
                    e.message
                )
                Timber.tag(TAG)
                    .e(e, "ui_exportar_backup_falha motivo=%s", e.message)
                Timber.d("texto ${'$'}{e.message}")
                val url = "https://exemplo/e.messagem"
                val outro = e.messageId
                val t = textos.deFalha(e)
            }
        """.trimIndent()
        assertEquals(emptyList<String>(), mensagensCruas(ignora))
    }

    private data class Permitido(val arquivo: String, val trecho: String, val vezes: Int = 1)

    private companion object {
        /** Lista fixa: arquivo, linha (sem espaços nas pontas) e o motivo de cada exceção à regra. */
        val PERMITIDOS = listOf(
            // Detecção de cancelamento de corrotina pelo texto da exceção: é comparação, não frase (plano 7.1).
            Permitido(
                "presentation/screen/home/HomeSaldoBancoHoras.kt", "throwable.message?.contains(", vezes = 2
            ),
            Permitido(
                "presentation/screen/home/HomeSaldoBancoHoras.kt",
                "throwable.message?.contains(\"was cancelled\", ignoreCase = true) == true"
            ),
            // Classificação técnica (erro 401 não repete o envio): comparação sobre o texto da exceção, não frase
            // mostrada. A frase da notificação vem de textos.mensagem logo abaixo.
            Permitido("worker/GoogleDriveBackupWorker.kt", "val tecnico = e.message.orEmpty()"),
            Permitido("worker/DropboxBackupWorker.kt", "val tecnico = e.message.orEmpty()"),
            Permitido("worker/OneDriveBackupWorker.kt", "val tecnico = e.message.orEmpty()"),
            // Não é exceção: `message` é campo String do estado/evento da tela.
            Permitido("presentation/screen/chamado/detail/ChamadoDetailScreen.kt", "text = uiState.message,"),
            Permitido("presentation/screen/chamado/list/ChamadoListScreen.kt", "message = uiState.message,", vezes = 2),
            Permitido(
                "presentation/screen/settings/comprovantes/ComprovantesScreen.kt",
                "Toast.makeText(context, evento.message, Toast.LENGTH_LONG).show()"
            ),
            // Ramo das exceções que não são FalhaDominio (a FalhaDominio é resolvida na mesma expressão);
            // `localizedMessage` pode diferir de `message`, então fica como era.
            Permitido(
                "presentation/screen/chamado/detail/ChamadoDetailViewModel.kt",
                "val causa = (e as? FalhaDominio)?.let(textos::deFalha) ?: e.localizedMessage"
            ),
            Permitido(
                "presentation/screen/chamado/list/ChamadoListViewModel.kt",
                "val causa = (e as? FalhaDominio)?.let(textos::deFalha) ?: e.localizedMessage"
            ),
            // O catch é só de IllegalArgumentException (require do modelo DecisaoConciliacao): FalhaDominio não
            // entra aqui. O PR da conciliação (PR 4) troca este ponto quando o require virar chave.
            Permitido(
                "presentation/screen/conciliacao/ConciliacaoConversores.kt",
                "val motivo = e.message ?: recursos.getString(R.string.conc_dados_invalidos)"
            ),
            // Só chega aqui RestauracaoNuvemException (tipo próprio de util/, conferido pelo `as?` da linha
            // de cima); o texto dela é do PR dono de util/.
            Permitido(
                "presentation/screen/settings/backup/BackupRestauracaoSemTela.kt",
                "Toast.makeText(context, erro.message, Toast.LENGTH_LONG).show()"
            ),
            // Leitura local do zip dentro da própria tela (require/ZipFile): nenhum caso de uso é chamado no
            // bloco, e o composable não tem ResolvedorTextos.
            Permitido(
                "presentation/screen/settings/backup/BackupDetalhes.kt",
                "BackupArquivoDetalhes.erro(error.message ?: error::class.java.simpleName)"
            ),
            // Compartilhar a foto: E/S de arquivo e startActivity dentro do composable, sem caso de uso; o
            // arquivo está no teto da catraca de tamanho e o composable não tem ResolvedorTextos.
            Permitido(
                "presentation/components/FotoPontoModal.kt",
                "Toast.makeText(context, context.getString(R.string.comp_erro_ao_compartilhar, e.message), " +
                    "Toast.LENGTH_SHORT).show()"
            ),
        )

        val MENSAGEM = Regex("""\.(?:message|localizedMessage)\b""")
        val TIMBER = Regex("""\bTimber\b""")
        val ELO = Regex("""\s*\.\s*\w+\s*\(""")

        /**
         * Linhas (sem espaços nas pontas) em que `.message`/`.localizedMessage` aparece fora de comentário e
         * fora de uma chamada do Timber, inclusive encadeada (`Timber.tag(…).e(…)`) e em várias linhas.
         */
        fun mensagensCruas(fonte: String): List<String> {
            val semComentario = apagarComentarios(fonte)
            val log = faixasDoTimber(semComentario)
            val linhas = fonte.lines()
            return MENSAGEM.findAll(semComentario)
                .map { it.range.first }
                .filter { pos -> log.none { pos in it } }
                .map { pos -> linhas[semComentario.substring(0, pos).count { it == '\n' }].trim() }
                .toList()
        }

        /** Fim (exclusivo) do literal que começa em [i], ou [i] se ali não começa um literal. */
        fun fimDoLiteral(s: String, i: Int): Int {
            if (s.startsWith("\"\"\"", i)) return s.indexOf("\"\"\"", i + 3).let { if (it < 0) s.length else it + 3 }
            val aspa = s[i]
            if (aspa != '"' && aspa != '\'') return i
            var j = i + 1
            while (j < s.length && s[j] != aspa) j += if (s[j] == '\\') 2 else 1
            return minOf(j + 1, s.length)
        }

        /** Troca comentários por espaços, preservando posições e quebras de linha; literais ficam como estão. */
        fun apagarComentarios(s: String): String {
            val saida = StringBuilder(s)
            var i = 0
            while (i < s.length) {
                val fimLiteral = fimDoLiteral(s, i)
                val fim = when {
                    fimLiteral > i -> fimLiteral
                    s.startsWith("//", i) -> s.indexOf('\n', i).let { if (it < 0) s.length else it }
                        .also { for (k in i until it) saida[k] = ' ' }
                    s.startsWith("/*", i) -> s.indexOf("*/", i + 2).let { if (it < 0) s.length else it + 2 }
                        .also { for (k in i until it) if (saida[k] != '\n') saida[k] = ' ' }
                    else -> i + 1
                }
                i = fim
            }
            return saida.toString()
        }

        /** Posição logo depois do `)` que fecha o `(` em [abre], pulando literais. */
        fun fimDosParenteses(s: String, abre: Int): Int {
            var nivel = 0
            var i = abre
            while (i < s.length) {
                val fimLiteral = fimDoLiteral(s, i)
                if (fimLiteral > i) {
                    i = fimLiteral
                    continue
                }
                if (s[i] == '(') nivel++
                if (s[i] == ')' && --nivel == 0) return i + 1
                i++
            }
            return s.length
        }

        /** Faixas de `Timber` até o fim da cadeia de chamadas (`.tag(…).e(…)`). */
        fun faixasDoTimber(s: String): List<IntRange> =
            TIMBER.findAll(s).map { inicio ->
                var fim = inicio.range.last + 1
                while (true) {
                    val elo = ELO.matchAt(s, fim) ?: break
                    fim = fimDosParenteses(s, elo.range.last)
                }
                inicio.range.first until fim
            }.toList()
    }
}
