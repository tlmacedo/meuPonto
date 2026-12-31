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
 * fixas abaixo (uma para a tela e os workers, outra para o resto; PR 32). Cada entrada tem o [Destino] final do
 * valor; as [Destino.CHEGA_A_PESSOA] são dívida (C-131) e a contagem delas só pode descer.
 *
 * Limite da guarda: ela só vê o acesso direto. `ResolvedorTextos.deFalha`/`mensagem` (em `core/texto/`) também
 * devolvem `erro.message` quando a exceção não é `FalhaDominio`, e as chamadas a eles não são conferidas aqui
 * (PLANEJAMENTO 0.4.4).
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

    @Test
    fun `a divida de mensagem crua que chega a pessoa so pode diminuir`() {
        val divida = (PERMITIDOS + PERMITIDOS_FORA_DA_TELA)
            .filter { it.destino == Destino.CHEGA_A_PESSOA }
            .sumOf { it.vezes }
        assertEquals(
            "Dívida de mensagem crua (C-131): se caiu, baixe o teto; ela não pode subir",
            TETO_DIVIDA,
            divida
        )
    }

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

    /**
     * Para onde o valor vai no fim (seguindo argumentos e relançamentos). Só [CHEGA_A_PESSOA] é dívida: texto
     * que o app não escreveu aparece em tela, Toast, notificação ou texto compartilhado.
     */
    private enum class Destino {
        CHEGA_A_PESSOA,
        /** Só log ou diagnóstico. */
        SO_LOG,
        /** Comparação ou controle de fluxo; o texto não é exibido. */
        CONTROLE,
        /** Gravado em banco ou arquivo e não exibido pelo app. */
        GRAVADO,
        /** Campo String que não é mensagem de exceção, ou mensagem que já é frase de recurso. */
        NAO_E_CRUA,
        /** Nenhum caminho de produção lê o valor hoje. */
        SEM_LEITOR,
    }

    private data class Permitido(val destino: Destino, val arquivo: String, val trecho: String, val vezes: Int = 1)

    private companion object {
        /** Usos (soma de `vezes`) com destino [Destino.CHEGA_A_PESSOA]; só desce. */
        const val TETO_DIVIDA = 9

        /** Lista fixa de `presentation/` e `worker/`: arquivo, linha (sem espaços nas pontas) e destino. */
        val PERMITIDOS = listOf(
            // Cancelamento de corrotina reconhecido pelo texto da exceção: só comparação, nunca exibido.
            Permitido(
                Destino.CONTROLE,
                "presentation/screen/home/HomeSaldoBancoHoras.kt", "throwable.message?.contains(", vezes = 2
            ),
            Permitido(
                Destino.CONTROLE,
                "presentation/screen/home/HomeSaldoBancoHoras.kt",
                "throwable.message?.contains(\"was cancelled\", ignoreCase = true) == true"
            ),
            // 401 não repete o envio: só comparação. A notificação usa textos.mensagem logo acima, que devolve a
            // mensagem crua pelo fallback do resolvedor (fora desta guarda).
            Permitido(Destino.CONTROLE, "worker/GoogleDriveBackupWorker.kt", "val tecnico = e.message.orEmpty()"),
            Permitido(Destino.CONTROLE, "worker/DropboxBackupWorker.kt", "val tecnico = e.message.orEmpty()"),
            Permitido(Destino.CONTROLE, "worker/OneDriveBackupWorker.kt", "val tecnico = e.message.orEmpty()"),
            // `message` é campo String do estado/evento. O que há de cru dentro dele vem do ViewModel (entradas
            // `localizedMessage` abaixo) ou do fallback do resolvedor.
            Permitido(
                Destino.NAO_E_CRUA,
                "presentation/screen/chamado/detail/ChamadoDetailScreen.kt", "text = uiState.message,"
            ),
            Permitido(
                Destino.NAO_E_CRUA,
                "presentation/screen/chamado/list/ChamadoListScreen.kt", "message = uiState.message,", vezes = 2
            ),
            Permitido(
                Destino.NAO_E_CRUA,
                "presentation/screen/settings/comprovantes/ComprovantesScreen.kt",
                "Toast.makeText(context, evento.message, Toast.LENGTH_LONG).show()"
            ),
            // Detalhe do chamado: erro ao carregar mostra a mensagem crua de exceção que não é FalhaDominio.
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "presentation/screen/chamado/detail/ChamadoDetailViewModel.kt",
                "val causa = (e as? FalhaDominio)?.let(textos::deFalha) ?: e.localizedMessage"
            ),
            // Lista de chamados: idem.
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "presentation/screen/chamado/list/ChamadoListViewModel.kt",
                "val causa = (e as? FalhaDominio)?.let(textos::deFalha) ?: e.localizedMessage"
            ),
            // Toast só com o banco fechado (`bancoFechado`), e todo caminho que o fecha monta a mensagem com frase
            // de recurso (`SubstituicaoSeguraBanco`), às vezes dentro de "Erro: …".
            Permitido(
                Destino.NAO_E_CRUA,
                "presentation/screen/settings/backup/BackupRestauracaoSemTela.kt",
                "Toast.makeText(context, erro.message, Toast.LENGTH_LONG).show()"
            ),
            // Backup e dados, detalhes do arquivo: o diálogo mostra a mensagem (ou o nome da classe) do
            // require/ZipFile.
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "presentation/screen/settings/backup/BackupDetalhes.kt",
                "BackupArquivoDetalhes.erro(error.message ?: error::class.java.simpleName)"
            ),
            // Foto do ponto (Home, Ausências e documentos de férias): Toast ao falhar o compartilhamento.
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "presentation/components/FotoPontoModal.kt",
                "Toast.makeText(context, context.getString(R.string.comp_erro_ao_compartilhar, e.message), " +
                    "Toast.LENGTH_SHORT).show()"
            ),
        )

        /** Lista fixa de `domain/`, `data/` e `util/` (PR 32), no mesmo formato. */
        val PERMITIDOS_FORA_DA_TELA = listOf(
            // O caso de uso é injetado no HomeViewModel e nunca chamado. Se for ligado à tela, vira dívida.
            Permitido(
                Destino.SEM_LEITOR,
                "domain/usecase/banco/ReverterFechamentoIncorretoUseCase.kt",
                "else -> e.message?.let { TextoBancoHoras.ERRO_COM_MENSAGEM.texto(it) }"
            ),
            // Backup e dados: "Erro na restauração: …" (restauração local e da nuvem).
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt",
                "else -> erro?.message?.let { TextoBackupLocal.ERRO_COM_MENSAGEM.texto(it) } ?: reserva.texto()"
            ),
            // Argumento da frase de falha de férias: Ciclo de férias, Ajustes de férias e Formulário de
            // ausência mostram o texto.
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "domain/usecase/ferias/ResolverCicloAtual.kt",
                "val causa: Any = (e as? FalhaDominio)?.texto ?: e.message ?: TextoFerias.ERRO_INESPERADO.texto()"
            ),
            // Argumento de "erro ao ler o arquivo": diálogo ao abrir um retorno de chamado e Detalhe do chamado.
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "data/service/chamado/ChamadoRespostaParser.kt",
                "val causa: Any = (e as? FalhaDominio)?.texto ?: (e.message ?: e::class.java.simpleName)"
            ),
            // Cancelamento de corrotina reconhecido pelo texto da exceção: só comparação, nunca exibido.
            Permitido(
                Destino.CONTROLE,
                "domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt", "throwable.message?.contains(", vezes = 2
            ),
            Permitido(
                Destino.CONTROLE,
                "domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt",
                "throwable.message?.contains(\"was cancelled\", ignoreCase = true) == true"
            ),
            // Relançado: ObterResumoDiaCompletoUseCase faz IllegalStateException(mensagem), e Explicação do
            // saldo e a exportação de Relatórios mostram pelo fallback do resolvedor.
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "domain/usecase/jornada/ObterContextoJornadaDiaUseCase.kt",
                "mensagem = e.message ?: textoTecnico(\"Erro ao obter contexto da jornada do dia.\")"
            ),
            // Recálculo de tolerâncias: o texto só é lido por log (MigracaoManager e o próprio caso de uso).
            Permitido(
                Destino.SO_LOG,
                "domain/usecase/ponto/RecalcularPontosDiaUseCase.kt",
                "mensagem = e.message ?: textoTecnico(\"Erro ao recalcular hora considerada.\")"
            ),
            Permitido(
                Destino.SO_LOG,
                "domain/usecase/ponto/RecalcularToleranciasPontosUseCase.kt",
                "val erro = textoTecnico(\"Erro no emprego \${emprego.id} (\${emprego.nome}): \${e.message}\")"
            ),
            Permitido(
                Destino.SO_LOG,
                "domain/usecase/ponto/RecalcularToleranciasPontosUseCase.kt",
                "val erro = textoTecnico(\"Erro geral no recálculo de tolerâncias: \${e.message}\")"
            ),
            // Não é exceção do app: frase de status HTTP. A tela do Histórico mostra frase fixa.
            Permitido(
                Destino.SO_LOG,
                "domain/usecase/feriado/ImportarFeriadosNacionaisUseCase.kt",
                "throw Exception(textoTecnico(\"Erro na API: \${response.code()} - \${response.message()}\"))"
            ),
            // Gravado no log de importação e também escrito no relatório que a pessoa compartilha ao fim da
            // importação (ImportarRelatorioTexto).
            Permitido(
                Destino.CHEGA_A_PESSOA,
                "domain/usecase/importacao/ImportacaoAssistidaPontoFacilUseCases.kt",
                "erros += ErroImportacao(dia.data, \"Erro ao aplicar dia \${dia.data}: \${t.message}\")"
            ),
            // Coluna `ultimoErro` da fila do chamado: nada a lê. O painel da lista de chamados usa o homônimo das
            // preferências, que só recebe a frase fixa do /health.
            Permitido(Destino.GRAVADO, "data/repository/ChamadoSyncRepositoryImpl.kt", "ultimoErro = e.message"),
            // falhas.txt dentro do pacote do chamado: arquivo de diagnóstico para o suporte, não exibido no app.
            Permitido(
                Destino.GRAVADO,
                "data/service/chamado/ChamadoPackageService.kt",
                "falhasAnexos += \"Anexo \${index + 1} (\${anexo.sourceDescription}): " +
                    "\${erro.message ?: erro::class.java.simpleName}\""
            ),
            // RestauracaoNuvemException (tipo próprio): a mensagem já é frase de recurso.
            Permitido(
                Destino.NAO_E_CRUA,
                "data/repository/SubstituicaoSeguraBanco.kt",
                "throw if (bancoFechado) RestauracaoNuvemException(falha.message.orEmpty(), falha.cause ?: e, true) else falha"
            ),
            // Atualização: a mensagem por fonte serve de sinal de erro e de log; a tela recebe frase de recurso.
            Permitido(
                Destino.SO_LOG,
                "data/update/AppUpdateChecker.kt",
                "val message = textoTecnico(\"Falha ao consultar a Play Store: " +
                    "\${erro.localizedMessage ?: \"erro desconhecido\"}\")"
            ),
            Permitido(
                Destino.SO_LOG,
                "data/update/AppUpdateChecker.kt",
                "\"Falha ao verificar atualização no Remote Config: \${erro.localizedMessage ?: \"erro desconhecido\"}\""
            ),
            // Catálogo remoto de notificações: motivo da falha e item descartado só vão para o log.
            Permitido(
                Destino.SO_LOG,
                "data/notificacao/CatalogoMensagensRemoto.kt",
                "RespostaCatalogo.Falha(e.message ?: e::class.java.simpleName)"
            ),
            Permitido(
                Destino.SO_LOG,
                "data/notificacao/CatalogoMensagensParser.kt",
                "descartadas += textoTecnico(\"item \$indice: \${e.message}\")"
            ),
            // Checkpoint do WAL: o `error` só é comparado com null.
            Permitido(
                Destino.CONTROLE,
                "data/local/database/util/DatabaseCheckpointManager.kt",
                "CheckpointResult(success = false, error = e.message)"
            ),
            // Foto: o `PhotoCaptureManager` É usado em produção (formulário de ausência e documentos de férias),
            // mas só para capturar: `prepareForCameraCapture`, `onCameraCaptureSuccess`, `getCapturedPhotoUri`.
            // O que estas entradas marcam não é alcançado: `processAndSavePhoto` não tem chamador, o fluxo
            // `captureState` não tem coletor fora da classe, `errorMessageOrNull()` não tem chamador e
            // `SaveComprovanteImageUseCase` não tem uso. Ligar qualquer um deles à tela (coletar `captureState`
            // já basta) transforma estas entradas em dívida.
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/ImageProcessor.kt", "fun errorMessageOrNull(): String? = (this as? Error)?.message"
            ),
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/FotoStorageManager.kt", "fun errorMessageOrNull(): String? = (this as? Error)?.message"
            ),
            Permitido(Destino.SEM_LEITOR, "util/foto/FotoStorageManager.kt", "SavePhotoResult.Error(result.message)"),
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/PhotoCaptureManager.kt", "_captureState.value = CaptureState.Error(result.message)"
            ),
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/PhotoCaptureManager.kt", "_captureState.value = CaptureState.Error(error.message)"
            ),
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/ImageProcessor.kt",
                "ImageProcessingResult.Error(context.getString(R.string.foto_erro_processamento, e.message))", vezes = 2
            ),
            // TrashResult.Error: quem chama (ExcluirPontoUseCase) registra frase fixa e não lê a mensagem.
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/ImageTrashManager.kt",
                "TrashResult.Error(context.getString(R.string.foto_erro_mover_lixeira, e.message))"
            ),
            // RestoreResult.Error: RestaurarPontoUseCase registra no log e devolve falha com frase própria.
            Permitido(
                Destino.SO_LOG,
                "util/foto/ImageTrashManager.kt",
                "RestoreResult.Error(context.getString(R.string.foto_erro_restaurar, e.message))", vezes = 2
            ),
            // Mesma cadeia de foto sem chamador.
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/FotoStorageManager.kt",
                "SavePhotoResult.Error(context.getString(R.string.foto_erro_salvar_detalhe, e.message))", vezes = 2
            ),
            Permitido(
                Destino.SEM_LEITOR,
                "util/foto/PhotoCaptureManager.kt",
                "_captureState.value = CaptureState.Error(" +
                    "context.getString(R.string.foto_erro_preparar_camera, e.message))"
            ),
            Permitido(
                Destino.SEM_LEITOR,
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
