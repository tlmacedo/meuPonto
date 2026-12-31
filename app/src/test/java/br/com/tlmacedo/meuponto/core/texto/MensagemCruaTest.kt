package br.com.tlmacedo.meuponto.core.texto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guarda de fonte do funil de erro (C-88, PR 2). Uma `FalhaDominio` tem como `message` a chave técnica
 * (`TextoAjuste.X[10]`); quem transforma exceção em texto precisa passar pelo `ResolvedorTextos`
 * (`mensagem`/`deFalha`) ou, dentro do domínio, por `comoArgumento()`. Este teste lê `presentation/`, `worker/`,
 * `domain/`, `data/` e `util/` e barra `.message`/`.localizedMessage` fora de chamada do `Timber`, salvo as listas
 * fixas abaixo (uma para a tela e os workers, outra para o resto; PR 32).
 */
class MensagemCruaTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")

    private fun caminho(arquivo: File): String = arquivo.relativeTo(raiz).invariantSeparatorsPath

    @Test
    fun `nenhuma mensagem crua de excecao fora do Timber em presentation e worker`() = conferir(
        pastas = listOf("presentation/", "worker/"),
        // Anúncios: erro do SDK de anúncios, fora do plano (seção 7.1, PR 2).
        ignorar = "presentation/components/ads/",
        permitidos = PERMITIDOS
    )

    @Test
    fun `nenhuma mensagem crua de excecao fora do Timber em domain, data e util`() = conferir(
        pastas = listOf("domain/", "data/", "util/"),
        permitidos = PERMITIDOS_FORA_DA_TELA
    )

    private fun conferir(pastas: List<String>, permitidos: List<Permitido>, ignorar: String? = null) {
        val fontes = raiz.walkTopDown()
            .filter { it.extension == "kt" }
            .filter { f -> pastas.any { caminho(f).startsWith(it) } }
            .filterNot { ignorar != null && caminho(it).startsWith(ignorar) }
            .toList()
        pastas.forEach { pasta ->
            assertTrue("$pasta sem fontes: o caminho do teste mudou?", fontes.any { caminho(it).startsWith(pasta) })
        }
        assertTrue("fontes não encontradas: o caminho do teste mudou?", fontes.size > 100)

        val encontrados = fontes
            .flatMap { f -> mensagensCruas(f.readText()).map { caminho(f) to it } }
            .groupingBy { it }.eachCount()
        val teto = permitidos.associate { (it.arquivo to it.trecho) to it.vezes }

        assertEquals(
            "Exceção virando texto fora do funil: na tela, textos.mensagem/deFalha; no domínio, comoArgumento() " +
                "(FalhaDominio.message é só a chave técnica)",
            emptyMap<Pair<String, String>, Int>(),
            encontrados.filter { (chave, vezes) -> vezes > (teto[chave] ?: 0) }
        )
        assertEquals(
            "Entrada da lista fixa que não existe mais na fonte: apague-a",
            emptyMap<Pair<String, String>, Int>(),
            teto.filter { (chave, vezes) -> vezes > (encontrados[chave] ?: 0) }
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

        /**
         * Lista fixa de `domain/`, `data/` e `util/` (PR 32). Cada ponto foi conferido: ou a FalhaDominio já é
         * tratada na mesma expressão, ou nenhuma chega ao `catch`, ou o texto só vai para log ou registro gravado.
         */
        val PERMITIDOS_FORA_DA_TELA = listOf(
            // A FalhaDominio leva a própria frase no ramo ao lado; aqui só passa outra exceção, com a mensagem crua
            // de hoje e reserva própria quando ela é nula (`comoArgumento()` escreveria "null").
            Permitido(
                "domain/usecase/banco/ReverterFechamentoIncorretoUseCase.kt",
                "else -> e.message?.let { TextoBancoHoras.ERRO_COM_MENSAGEM.texto(it) }"
            ),
            Permitido(
                "domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt",
                "else -> erro?.message?.let { TextoBackupLocal.ERRO_COM_MENSAGEM.texto(it) } ?: reserva.texto()"
            ),
            Permitido(
                "domain/usecase/ferias/ResolverCicloAtual.kt",
                "val causa: Any = (e as? FalhaDominio)?.texto ?: e.message ?: TextoFerias.ERRO_INESPERADO.texto()"
            ),
            Permitido(
                "data/service/chamado/ChamadoRespostaParser.kt",
                "val causa: Any = (e as? FalhaDominio)?.texto ?: (e.message ?: e::class.java.simpleName)"
            ),
            // Detecção de cancelamento de corrotina pelo texto da exceção: é comparação, não frase.
            Permitido(
                "domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt", "throwable.message?.contains(", vezes = 2
            ),
            Permitido(
                "domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt",
                "throwable.message?.contains(\"was cancelled\", ignoreCase = true) == true"
            ),
            // Consultas do contexto do dia: nenhum dos quatro repositórios chamados lança FalhaDominio. O texto é
            // técnico e também serve à detecção de cancelamento acima.
            Permitido(
                "domain/usecase/jornada/ObterContextoJornadaDiaUseCase.kt",
                "mensagem = e.message ?: textoTecnico(\"Erro ao obter contexto da jornada do dia.\")"
            ),
            // Recálculo de tolerâncias: os textos só são lidos pelo log (MigracaoManager e o próprio caso de uso).
            Permitido(
                "domain/usecase/ponto/RecalcularPontosDiaUseCase.kt",
                "mensagem = e.message ?: textoTecnico(\"Erro ao recalcular hora considerada.\")"
            ),
            Permitido(
                "domain/usecase/ponto/RecalcularToleranciasPontosUseCase.kt",
                "val erro = textoTecnico(\"Erro no emprego \${emprego.id} (\${emprego.nome}): \${e.message}\")"
            ),
            Permitido(
                "domain/usecase/ponto/RecalcularToleranciasPontosUseCase.kt",
                "val erro = textoTecnico(\"Erro geral no recálculo de tolerâncias: \${e.message}\")"
            ),
            // Não é exceção: frase de status da resposta HTTP.
            Permitido(
                "domain/usecase/feriado/ImportarFeriadosNacionaisUseCase.kt",
                "throw Exception(textoTecnico(\"Erro na API: \${response.code()} - \${response.message()}\"))"
            ),
            // Texto GRAVADO (log de importação, fila do chamado, falhas.txt do pacote): fica em português fixo até o
            // plano dos gravados (PLANEJAMENTO 0.4). Hoje só chegam falhas de banco, rede e arquivo, sem FalhaDominio.
            Permitido(
                "domain/usecase/importacao/ImportacaoAssistidaPontoFacilUseCases.kt",
                "erros += ErroImportacao(dia.data, \"Erro ao aplicar dia \${dia.data}: \${t.message}\")"
            ),
            Permitido("data/repository/ChamadoSyncRepositoryImpl.kt", "ultimoErro = e.message"),
            Permitido(
                "data/service/chamado/ChamadoPackageService.kt",
                "falhasAnexos += \"Anexo \${index + 1} (\${anexo.sourceDescription}): " +
                    "\${erro.message ?: erro::class.java.simpleName}\""
            ),
            // RestauracaoNuvemException (tipo próprio): a mensagem já é a frase resolvida do recurso.
            Permitido(
                "data/repository/SubstituicaoSeguraBanco.kt",
                "throw if (bancoFechado) RestauracaoNuvemException(falha.message.orEmpty(), falha.cause ?: e, true) else falha"
            ),
            // Diagnóstico interno: erro do SDK, da rede ou do SQLite que só vai para log ou controla o fluxo.
            Permitido(
                "data/update/AppUpdateChecker.kt",
                "val message = textoTecnico(\"Falha ao consultar a Play Store: " +
                    "\${erro.localizedMessage ?: \"erro desconhecido\"}\")"
            ),
            Permitido(
                "data/update/AppUpdateChecker.kt",
                "\"Falha ao verificar atualização no Remote Config: \${erro.localizedMessage ?: \"erro desconhecido\"}\""
            ),
            Permitido(
                "data/notificacao/CatalogoMensagensRemoto.kt",
                "RespostaCatalogo.Falha(e.message ?: e::class.java.simpleName)"
            ),
            Permitido(
                "data/notificacao/CatalogoMensagensParser.kt",
                "descartadas += textoTecnico(\"item \$indice: \${e.message}\")"
            ),
            Permitido(
                "data/local/database/util/DatabaseCheckpointManager.kt",
                "CheckpointResult(success = false, error = e.message)"
            ),
            // Não é exceção: `message` é campo String dos resultados de foto, já resolvido do recurso.
            Permitido("util/foto/ImageProcessor.kt", "fun errorMessageOrNull(): String? = (this as? Error)?.message"),
            Permitido("util/foto/FotoStorageManager.kt", "fun errorMessageOrNull(): String? = (this as? Error)?.message"),
            Permitido("util/foto/FotoStorageManager.kt", "SavePhotoResult.Error(result.message)"),
            Permitido("util/foto/PhotoCaptureManager.kt", "_captureState.value = CaptureState.Error(result.message)"),
            Permitido("util/foto/PhotoCaptureManager.kt", "_captureState.value = CaptureState.Error(error.message)"),
            // Frase em recurso com a causa crua no fim: E/S de arquivo, Bitmap e câmera, sem caso de uso no bloco.
            // Nenhuma FalhaDominio chega aqui; a troca por frase amigável é da frente de erros com código.
            Permitido(
                "util/foto/ImageProcessor.kt",
                "ImageProcessingResult.Error(context.getString(R.string.foto_erro_processamento, e.message))", vezes = 2
            ),
            Permitido(
                "util/foto/ImageTrashManager.kt",
                "TrashResult.Error(context.getString(R.string.foto_erro_mover_lixeira, e.message))"
            ),
            Permitido(
                "util/foto/ImageTrashManager.kt",
                "RestoreResult.Error(context.getString(R.string.foto_erro_restaurar, e.message))", vezes = 2
            ),
            Permitido(
                "util/foto/FotoStorageManager.kt",
                "SavePhotoResult.Error(context.getString(R.string.foto_erro_salvar_detalhe, e.message))", vezes = 2
            ),
            Permitido(
                "util/foto/PhotoCaptureManager.kt",
                "_captureState.value = CaptureState.Error(" +
                    "context.getString(R.string.foto_erro_preparar_camera, e.message))"
            ),
            Permitido(
                "util/foto/PhotoCaptureManager.kt",
                "val error = SavePhotoResult.Error(context.getString(R.string.foto_erro_processar_detalhe, e.message))"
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
